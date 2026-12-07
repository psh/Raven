/**
 * Raven - widgets/map.c
 * Map: Mapbox Vector Tiles drawn as a MapLibre style says (map/), dragged to
 * pan and scrolled to zoom. The application hands it the style and the
 * tiles' bytes; the map decodes, filters and triangulates each tile once, on
 * a worker thread, then draws every tile's layer in two calls, its fills and
 * its lines.
 *
 * Where it looks is Web Mercator's unit square (0 to 1 across, from the
 * antimeridian and the north edge) and a fractional zoom: at zoom z the
 * world is 512 * 2^z units across, the tile size MapLibre's styles are
 * written for. The world repeats east and west: past the antimeridian the
 * same tiles are drawn again, a world over, and the centre is kept within 0
 * to 1 across as the map pans.
 *
 * The tile store: each frame asks for the tiles it needs and their ancestors
 * down to the nearest ready one, then cancels those asked for that it no
 * longer needs; past the capacity, the tiles used least recently go, except
 * those of the last two frames; a tile that failed is asked for again after
 * a while.
 *
 * A tile's bytes go through two tasks: from any thread, Rvector_map_set_tile_data
 * posts them to the thread of the interface, which starts their preparation
 * on a worker with the style of the moment (held by a reference); the
 * worker posts the prepared tile back. Either task finds the map by its
 * handle, so a map destroyed in between only frees what arrives.
 */

#include "common.h"

#ifdef RAVEN_WITH_VECTOR_MAP

#include "../map/map.h"
#include "../xml/xml.h"
#include "../core/thread.h"

#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <stdint.h>
#include <string.h>

#define RVN_MAP_TILE_SIZE 512.0
/* the dashes a line-dasharray may hold */
#define RVN_MAP_MAX_DASHES 16
/* how long a tile that failed waits before it is asked for again */
#define RVN_MAP_RETRY_SECONDS 10.0
/* how long the camera rests before the labels are placed again where it stopped */
#define RVN_MAP_SETTLE_SECONDS 0.2
/* the latitudes Web Mercator reaches */
#define RVN_MAP_MAX_LATITUDE 85.0511287798
#define RVN_MAP_PI 3.14159265358979323846

enum {
	RVN_MAP_TILE_PENDING,
	RVN_MAP_TILE_READY,
	RVN_MAP_TILE_FAILED
};

typedef struct rvn_map_entry_t {
	int z, x, y;
	int state;
	/** Asked for by the map, so cancelled when no longer wanted (a tile handed in unasked never is). */
	int requested;
	/** The frame that last wanted it, for eviction. */
	uint64_t last_used;
	double failed_at;
	rvn_map_prepared_t tile;
} rvn_map_entry_t;

/** A pin at a place (Rvector_map_add_marker), drawn over the map as upstream's MapView draws its own. */
typedef struct rvn_map_marker_t {
	int id;
	double latitude, longitude;
	char* label;
	rvn_color_t color;
	int has_color;
} rvn_map_marker_t;

/** A request or a cancellation waiting to be told to the application, outside painting. */
typedef struct rvn_map_message_t {
	int z, x, y;
	int cancel;
	/** Asked of the files (Rvector_map_set_tile_path), not of the application. */
	int file;
} rvn_map_message_t;

typedef struct rvn_map_t {
	rvn_widget_t base;
	rvn_map_style_t* style;
	/** Changes with the style: a tile prepared for another is dropped when it lands. */
	int style_version;
	rvn_map_entry_t* entries;
	uint32_t entry_count, entry_cap;
	int tile_min, tile_max;
	int capacity;
	uint64_t clock;
	RVectorMapTileRequestCallback request;
	RVectorMapTileCancelCallback cancel;
	void* source_user;
	rvn_map_message_t* messages;
	uint32_t message_count, message_cap;
	int dispatch_posted;
	int failures, requests;
	/** The camera. */
	double center_x, center_y, zoom;
	double min_zoom, max_zoom;
	int dragging;
	float drag_x, drag_y;
	/** A press is a click until it moves past a few units; on a marker, the marker it pressed (-1: none). */
	int moved, pressed_marker;
	float press_x, press_y;
	rvn_map_marker_t* markers;
	int marker_count, next_marker;
	uint32_t marker_cap;
	RVectorMapMarkerCallback marker_callback;
	void* marker_user;
	/** A flight (Rvector_map_animate_to): where to, stepped as the map paints. */
	int flying;
	double fly_x, fly_y, fly_zoom;
	/** A zoom by whole steps (keys, a double click), around a place kept under a point of the widget. */
	int zooming;
	double zoom_target, anchor_wx, anchor_wy;
	float anchor_x, anchor_y;
	/** The glide after a fling: the speed of the hand (units a second), measured over the frames of the drag. */
	int coasting;
	float vx, vy, drag_dx, drag_dy;
	double last_move;
	/** A flight's end, a zoom's or a glide's step, found as it painted: told at the next frame. */
	int changed_posted;
	char* attribution;
	/** Where the tiles are read from ({z}, {x}, {y}, {-y}), or NULL: the tile source. */
	char* tile_path;
	/** From XML: the style's JSON as Style read it, kept so that Source can choose again, and Source. */
	char* xml_style;
	char* xml_source;
	RVectorMapStats stats;
	RVectorMapCameraCallback camera_callback;
	void* camera_user;
	/** The tiles of a frame, reused: indices into entries, the copy of the world each is drawn in, then the tiles themselves for the labels. */
	uint32_t* drawn;
	uint32_t drawn_cap;
	int* drawn_copies;
	uint32_t drawn_copies_cap;
	const rvn_map_prepared_t** drawn_tiles;
	uint32_t drawn_tiles_cap;
	/** The labels, their icons, and what they were placed for: bumped as tiles land and the style or sprite changes. */
	rvn_map_labels_t* labels;
	rvn_map_sprite_t* sprite;
	int label_version;
	/** When the camera last moved, and the timer that draws again once it has rested. */
	double moved_at;
	Rid settle_timer;
} rvn_map_t;

/** Tile bytes on their way: posted to the interface, prepared on a worker, posted back. */
typedef struct rvn_map_arrival_t {
	Rid map;
	int z, x, y;
	int failed;
	/** A file to read on the worker first, or NULL: the bytes are here. */
	char* path;
	uint8_t* bytes;
	size_t length;
	rvn_map_style_t* style;
	int style_version;
	int deepest;
	int ok;
	rvn_map_prepared_t tile;
} rvn_map_arrival_t;

static double rvn_map_clampd(double value, double low, double high) {
	return value < low ? low : value > high ? high : value;
}

/* a / b rounded down, and what is left, from 0 to b - 1, for b above 0: tile columns west of the antimeridian */
static int rvn_map_floor_div(int a, int b) {
	int q = a / b;
	return a % b < 0 ? q - 1 : q;
}

static int rvn_map_mod(int a, int b) {
	return a - rvn_map_floor_div(a, b) * b;
}

/* x across Web Mercator's unit square, brought within 0 to 1: the same meridian, round the world */
static double rvn_map_wrap(double x) {
	return x - floor(x);
}

/* A latitude and a longitude to Web Mercator's unit square, and back. */
static double rvn_map_lon_to_x(double longitude) {
	return (longitude + 180.0) / 360.0;
}

static double rvn_map_lat_to_y(double latitude) {
	latitude = latitude < -RVN_MAP_MAX_LATITUDE ? -RVN_MAP_MAX_LATITUDE : latitude > RVN_MAP_MAX_LATITUDE ? RVN_MAP_MAX_LATITUDE : latitude;
	return (1.0 - asinh(tan(latitude * RVN_MAP_PI / 180.0)) / RVN_MAP_PI) / 2.0;
}

static double rvn_map_x_to_lon(double x) {
	return x * 360.0 - 180.0;
}

static double rvn_map_y_to_lat(double y) {
	return atan(sinh(RVN_MAP_PI * (1.0 - 2.0 * y))) * 180.0 / RVN_MAP_PI;
}

static int rvn_map_finite(double value) {
	return value == value && value - value == 0.0;
}

static double rvn_map_world(const rvn_map_t* map) {
	return RVN_MAP_TILE_SIZE * pow(2.0, map->zoom);
}

/* A point of the widget in Web Mercator's unit square (not wrapped), and a point of the square in the
   widget: of the copies of the world side by side, the one nearest the middle. */
static void rvn_map_point_to_world(const rvn_map_t* map, float x, float y, double* wx, double* wy) {
	double world = rvn_map_world(map);
	*wx = map->center_x + ((double)x - map->base.rect.w * 0.5) / world;
	*wy = map->center_y + ((double)y - map->base.rect.h * 0.5) / world;
}

static void rvn_map_world_to_point(const rvn_map_t* map, double wx, double wy, float* x, float* y) {
	double world = rvn_map_world(map), dx = wx - map->center_x;
	dx -= floor(dx + 0.5);
	*x = (float)(map->base.rect.w * 0.5 + dx * world);
	*y = (float)(map->base.rect.h * 0.5 + (wy - map->center_y) * world);
}

/** The map behind a handle, or NULL if it is gone (tasks hold handles, never pointers). */
static rvn_map_t* rvn_map_from(Rid id) {
	rvn_widget_t* widget = rvn_widget_get(id);
	return widget && widget->cls && widget->cls->type == R_WIDGET_VECTOR_MAP ? (rvn_map_t*)widget : NULL;
}

/* ---------------------------------------------------------------------------
 *  The tile store
 * ------------------------------------------------------------------------- */

static int rvn_map_entry_index(const rvn_map_t* map, int z, int x, int y) {
	uint32_t i;
	for (i = 0; i < map->entry_count; i++) {
		const rvn_map_entry_t* e = &map->entries[i];
		if (e->z == z && e->x == x && e->y == y) return (int)i;
	}
	return -1;
}

static rvn_map_entry_t* rvn_map_entry_add(rvn_map_t* map, int z, int x, int y) {
	rvn_map_entry_t* e;
	RVN_ARRAY_RESERVE(map->entries, map->entry_cap, map->entry_count + 1);
	e = &map->entries[map->entry_count++];
	memset(e, 0, sizeof(*e));
	e->z = z;
	e->x = x;
	e->y = y;
	e->state = RVN_MAP_TILE_PENDING;
	e->last_used = map->clock;
	return e;
}

static void rvn_map_entry_remove(rvn_map_t* map, uint32_t index) {
	if (map->entries[index].state == RVN_MAP_TILE_READY) rvn_map_prepared_free(&map->entries[index].tile);
	map->entries[index] = map->entries[--map->entry_count];
}

static void rvn_map_dispatch(void* user_data);

/* Queues a request or a cancellation, told to the application by a task: never from inside painting. */
static void rvn_map_queue(rvn_map_t* map, int z, int x, int y, int cancel) {
	rvn_map_message_t* m;
	if (cancel && (!map->cancel || map->tile_path)) return;
	RVN_ARRAY_RESERVE(map->messages, map->message_cap, map->message_count + 1);
	m = &map->messages[map->message_count++];
	m->z = z;
	m->x = x;
	m->y = y;
	m->cancel = cancel;
	m->file = map->tile_path != NULL;
	if (!map->dispatch_posted) {
		map->dispatch_posted = R_TRUE;
		Rtask_post(rvn_map_dispatch, (void*)(uintptr_t)map->base.id);
	}
}

/* The template with {z}, {x}, {y} and {-y} (the row counted from the south) replaced. */
static char* rvn_map_tile_file(const char* pattern, int z, int x, int y) {
	size_t cap = strlen(pattern) + 64, length = 0;
	char* out = (char*)rvn_alloc(cap);
	const char* p = pattern;
	while (*p) {
		int value = 0, token = 0;
		if (strncmp(p, "{z}", 3) == 0) { value = z; token = 3; }
		else if (strncmp(p, "{x}", 3) == 0) { value = x; token = 3; }
		else if (strncmp(p, "{y}", 3) == 0) { value = y; token = 3; }
		else if (strncmp(p, "{-y}", 4) == 0) { value = (1 << z) - 1 - y; token = 4; }
		if (length + 16 >= cap) {
			cap *= 2;
			out = (char*)rvn_realloc(out, cap);
		}
		if (token) {
			length += (size_t)snprintf(out + length, cap - length, "%d", value);
			p += token;
		} else {
			out[length++] = *p++;
		}
	}
	out[length] = '\0';
	return out;
}

static void rvn_map_prepare_job(void* user_data);

/* Tiles in Raven's own hands, from every map: being read, handed in and not landed, or being prepared. */
static rvn_atomic_t g_map_in_flight;

int rvn_vector_map_busy(void) {
	return rvn_atomic_load(&g_map_in_flight) > 0;
}

/* A tile on its way: counted until rvn_map_arrival_free. */
static rvn_map_arrival_t* rvn_map_arrival_new(void) {
	rvn_atomic_add(&g_map_in_flight, 1);
	return (rvn_map_arrival_t*)rvn_calloc(sizeof(rvn_map_arrival_t));
}

/* On the interface: a tile asked of the files is read and prepared on a worker, with the style of the moment. */
static void rvn_map_read_tile(rvn_map_t* map, int z, int x, int y) {
	rvn_map_arrival_t* a;
	int index = rvn_map_entry_index(map, z, x, y);
	if (!map->tile_path || !map->style || index < 0 || map->entries[index].state != RVN_MAP_TILE_PENDING) return;
	a = rvn_map_arrival_new();
	a->map = map->base.id;
	a->z = z;
	a->x = x;
	a->y = y;
	a->path = rvn_map_tile_file(map->tile_path, z, x, y);
	a->style = map->style;
	rvn_map_style_retain(a->style);
	a->style_version = map->style_version;
	a->deepest = z >= map->tile_max;
	Rtask_run_async(rvn_map_prepare_job, a);
}

static void rvn_map_dispatch(void* user_data) {
	Rid id = (Rid)(uintptr_t)user_data;
	rvn_map_t* map = rvn_map_from(id);
	rvn_map_message_t* messages;
	RVectorMapTileRequestCallback request;
	RVectorMapTileCancelCallback cancel;
	void* user;
	uint32_t count, i;
	if (!map) return;
	/* the callbacks may ask for more, or hand tiles in: they queue anew */
	messages = map->messages;
	count = map->message_count;
	map->messages = NULL;
	map->message_count = map->message_cap = 0;
	map->dispatch_posted = R_FALSE;
	request = map->request;
	cancel = map->cancel;
	user = map->source_user;
	for (i = 0; i < count; i++) {
		if (messages[i].file) {
			/* (a file not read yet isn't stopped: what it gives is dropped if no longer wanted) */
			if (!messages[i].cancel) rvn_map_read_tile(map, messages[i].z, messages[i].x, messages[i].y);
			continue;
		}
		if (messages[i].cancel && cancel) cancel(id, messages[i].z, messages[i].x, messages[i].y, user);
		else if (!messages[i].cancel && request) request(id, messages[i].z, messages[i].x, messages[i].y, user);
		/* a callback may have destroyed the map */
		if (rvn_map_from(id) != map) break;
	}
	rvn_free(messages);
}

/* Forgets every tile, cancelling those asked for and not answered. */
static void rvn_map_forget_tiles(rvn_map_t* map) {
	uint32_t i;
	for (i = 0; i < map->entry_count; i++) {
		rvn_map_entry_t* e = &map->entries[i];
		if (e->state == RVN_MAP_TILE_PENDING && e->requested) rvn_map_queue(map, e->z, e->x, e->y, R_TRUE);
		if (e->state == RVN_MAP_TILE_READY) rvn_map_prepared_free(&e->tile);
	}
	map->entry_count = 0;
}

/* Past the capacity, the ready tiles used least recently go, but never those of the last two frames. */
static void rvn_map_evict(rvn_map_t* map) {
	int ready = 0;
	uint32_t i;
	for (i = 0; i < map->entry_count; i++) ready += map->entries[i].state == RVN_MAP_TILE_READY;
	while (ready > map->capacity) {
		int oldest = -1;
		for (i = 0; i < map->entry_count; i++) {
			const rvn_map_entry_t* e = &map->entries[i];
			if (e->state != RVN_MAP_TILE_READY || e->last_used + 1 >= map->clock) continue;
			if (oldest < 0 || e->last_used < map->entries[oldest].last_used) oldest = (int)i;
		}
		if (oldest < 0) break;
		rvn_map_entry_remove(map, (uint32_t)oldest);
		ready--;
	}
}

/* The tile if it is ready; otherwise asks for it (once, and again a while after it failed) and returns -1. */
static int rvn_map_ready(rvn_map_t* map, int z, int x, int y) {
	int index = rvn_map_entry_index(map, z, x, y);
	rvn_map_entry_t* e = index >= 0 ? &map->entries[index] : NULL;
	if (e) {
		e->last_used = map->clock;
		if (e->state == RVN_MAP_TILE_READY) return index;
		if (e->state == RVN_MAP_TILE_PENDING) return -1;
		if (rvn_clock_seconds() - e->failed_at < RVN_MAP_RETRY_SECONDS) return -1;
	}
	if ((!map->request && !map->tile_path) || z < map->tile_min || z > map->tile_max) return -1;
	if (!e) e = rvn_map_entry_add(map, z, x, y);
	e->state = RVN_MAP_TILE_PENDING;
	e->requested = R_TRUE;
	map->requests++;
	rvn_map_queue(map, z, x, y, R_FALSE);
	return -1;
}

/* The tile if it is ready, else the nearest ancestor that is, down to the source's minimum zoom. */
static int rvn_map_best(rvn_map_t* map, int z, int x, int y) {
	while (z >= map->tile_min) {
		int index = rvn_map_ready(map, z, x, y);
		if (index >= 0) return index;
		if (z == 0) break;
		z--;
		x /= 2;
		y /= 2;
	}
	return -1;
}

/* Whether a tile is one of the wanted ones (tiles of tile_zoom from x0, y0 to x1, y1, the columns
   counted round the world: x0 and x1 may be past its edges) or an ancestor of one. */
static int rvn_map_kept(int z, int x, int y, int tile_zoom, int x0, int y0, int x1, int y1) {
	int shift, lo, hi, across;
	if (z > tile_zoom) return R_FALSE;
	shift = tile_zoom - z;
	if (y < (y0 >> shift) || y > (y1 >> shift)) return R_FALSE;
	lo = rvn_map_floor_div(x0, 1 << shift);
	hi = rvn_map_floor_div(x1, 1 << shift);
	across = 1 << z;
	return hi - lo + 1 >= across || rvn_map_mod(x - lo, across) <= hi - lo;
}

/* Cancels the tiles asked for and not answered that the frame no longer wants. */
static void rvn_map_retain(rvn_map_t* map, int tile_zoom, int x0, int y0, int x1, int y1) {
	uint32_t i = 0;
	while (i < map->entry_count) {
		rvn_map_entry_t* e = &map->entries[i];
		if (e->state == RVN_MAP_TILE_PENDING && e->requested && !rvn_map_kept(e->z, e->x, e->y, tile_zoom, x0, y0, x1, y1)) {
			rvn_map_queue(map, e->z, e->x, e->y, R_TRUE);
			rvn_map_entry_remove(map, i);
			continue;
		}
		i++;
	}
}

static void rvn_map_prepared_task(void* user_data);

/* On a worker: decodes and prepares the tile, then posts it back. */
static void rvn_map_prepare_job(void* user_data) {
	rvn_map_arrival_t* a = (rvn_map_arrival_t*)user_data;
	if (a->path) {
		/* a file missing or that can't be read: there is no tile there */
		size_t size = 0;
		char* data = rvn_read_file(a->path, &size);
		a->bytes = (uint8_t*)data;
		a->length = data ? size : 0;
		if (!a->length) {
			rvn_free(a->bytes);
			a->bytes = NULL;
		}
	}
	a->ok = rvn_map_prepare(&a->tile, a->style, a->z, a->x, a->y, a->bytes, a->length, a->deepest);
	rvn_free(a->bytes);
	a->bytes = NULL;
	Rtask_post(rvn_map_prepared_task, a);
}

static void rvn_map_arrival_free(rvn_map_arrival_t* a) {
	if (a->ok) rvn_map_prepared_free(&a->tile);
	rvn_map_style_release(a->style);
	rvn_free(a->bytes);
	rvn_free(a->path);
	rvn_free(a);
	rvn_atomic_add(&g_map_in_flight, -1);
}

/* On the interface: a prepared tile lands, if its map, its style and its entry are still there. */
static void rvn_map_prepared_task(void* user_data) {
	rvn_map_arrival_t* a = (rvn_map_arrival_t*)user_data;
	rvn_map_t* map = rvn_map_from(a->map);
	int index;
	rvn_map_entry_t* e;
	if (!map || a->style_version != map->style_version || (index = rvn_map_entry_index(map, a->z, a->x, a->y)) < 0) {
		/* the map is gone, its style changed, or the tile was cancelled meanwhile */
		rvn_map_arrival_free(a);
		return;
	}
	e = &map->entries[index];
	if (!a->ok) {
		e->state = RVN_MAP_TILE_FAILED;
		e->failed_at = rvn_clock_seconds();
		map->failures++;
	} else {
		if (e->state == RVN_MAP_TILE_READY) rvn_map_prepared_free(&e->tile);
		e->tile = a->tile;
		e->state = RVN_MAP_TILE_READY;
		e->last_used = map->clock;
		a->ok = R_FALSE;
		map->label_version++;
		rvn_map_evict(map);
	}
	rvn_map_arrival_free(a);
	rvn_widget_invalidate_paint(&map->base);
}

/* On the interface: bytes handed in (or a failure) start their preparation with the style of the moment. */
static void rvn_map_arrival_task(void* user_data) {
	rvn_map_arrival_t* a = (rvn_map_arrival_t*)user_data;
	rvn_map_t* map = rvn_map_from(a->map);
	int index;
	rvn_map_entry_t* e;
	if (!map || !map->style) {
		rvn_map_arrival_free(a);
		return;
	}
	index = rvn_map_entry_index(map, a->z, a->x, a->y);
	if (a->failed) {
		if (index >= 0 && map->entries[index].state == RVN_MAP_TILE_PENDING) {
			map->entries[index].state = RVN_MAP_TILE_FAILED;
			map->entries[index].failed_at = rvn_clock_seconds();
			map->failures++;
		}
		rvn_map_arrival_free(a);
		return;
	}
	/* handed in unasked: kept as it lands (a ready tile handed in again is replaced when it does) */
	e = index >= 0 ? &map->entries[index] : rvn_map_entry_add(map, a->z, a->x, a->y);
	if (e->state == RVN_MAP_TILE_FAILED) e->state = RVN_MAP_TILE_PENDING;
	a->style = map->style;
	rvn_map_style_retain(a->style);
	a->style_version = map->style_version;
	a->deepest = a->z >= map->tile_max;
	Rtask_run_async(rvn_map_prepare_job, a);
}

/* ---------------------------------------------------------------------------
 *  The widget
 * ------------------------------------------------------------------------- */

static void rvn_map_init(rvn_widget_t* widget) {
	rvn_map_t* map = (rvn_map_t*)widget;
	map->tile_min = 0;
	map->tile_max = 14;
	map->capacity = 160;
	map->center_x = 0.5;
	map->center_y = 0.5;
	map->zoom = 2.0;
	map->min_zoom = 2.0;
	map->max_zoom = 18.0;
	map->moved_at = -1.0;
	map->labels = rvn_map_labels_create();
	map->next_marker = 1;
	map->pressed_marker = -1;
}

static void rvn_map_free_markers(rvn_map_t* map) {
	int i;
	for (i = 0; i < map->marker_count; i++) rvn_free(map->markers[i].label);
	map->marker_count = 0;
}

static void rvn_map_destroy(rvn_widget_t* widget) {
	rvn_map_t* map = (rvn_map_t*)widget;
	uint32_t i;
	for (i = 0; i < map->entry_count; i++) {
		if (map->entries[i].state == RVN_MAP_TILE_READY) rvn_map_prepared_free(&map->entries[i].tile);
	}
	rvn_free(map->entries);
	rvn_free(map->messages);
	rvn_free(map->drawn);
	rvn_free(map->drawn_copies);
	rvn_free(map->drawn_tiles);
	rvn_map_labels_free(map->labels);
	rvn_map_sprite_free(map->sprite);
	if (map->settle_timer && Rtimer_is_valid(map->settle_timer)) Rtimer_destroy(map->settle_timer);
	rvn_map_style_release(map->style);
	rvn_free(map->attribution);
	rvn_map_free_markers(map);
	rvn_free(map->markers);
	rvn_free(map->tile_path);
	rvn_free(map->xml_style);
	rvn_free(map->xml_source);
}

static rvn_vec2_t rvn_map_measure(rvn_widget_t* widget) {
	RVN_UNUSED(widget);
	return rvn_vec2(256.0f, 256.0f);
}

/* The tile's lines dashed and offset for a width, kept while the width holds within a hundredth. */
static const float* rvn_map_shape(rvn_map_prepared_t* tile, uint32_t layer, int slot, const float* pattern, int pattern_count,
	float offset_widths, float width, float scale, uint32_t* count) {
	rvn_map_bucket_t* bucket = &tile->buckets[layer];
	rvn_map_shape_t* shape;
	float unit;
	if (!pattern_count && offset_widths == 0.0f) {
		*count = bucket->line_point_count;
		return bucket->lines;
	}
	/* a line width in tile units: the shapes' scale */
	unit = rvn_maxf(width, 1.0f) / scale;
	shape = &tile->shapes[layer * RVN_MAP_SHAPES + slot];
	if (shape->xy && shape->offset == offset_widths && fabsf(shape->unit - unit) <= shape->unit * 0.01f) {
		*count = shape->point_count;
		return shape->xy;
	}
	rvn_free(shape->xy);
	{
		const float* xy = bucket->lines;
		uint32_t n = bucket->line_point_count;
		float* offset = NULL;
		if (offset_widths != 0.0f) {
			offset = rvn_map_offset(xy, n, offset_widths * unit, &n);
			xy = offset;
		}
		if (pattern_count) {
			float scaled[RVN_MAP_MAX_DASHES];
			int i;
			for (i = 0; i < pattern_count; i++) scaled[i] = pattern[i] * unit;
			shape->xy = rvn_map_dash(xy, n, scaled, pattern_count, &shape->point_count);
			rvn_free(offset);
		} else {
			shape->xy = offset;
			shape->point_count = n;
		}
	}
	shape->unit = unit;
	shape->offset = offset_widths;
	*count = shape->point_count;
	return shape->xy;
}

/* ---------------------------------------------------------------------------
 *  The markers: upstream's MapView's pins, the same size and look
 * ------------------------------------------------------------------------- */

static int rvn_map_marker_index(const rvn_map_t* map, int id) {
	int i;
	for (i = 0; i < map->marker_count; i++) if (map->markers[i].id == id) return i;
	return -1;
}

static float rvn_map_marker_label_size(const rvn_widget_t* widget) {
	return rvn_widget_font_size(widget, 0.0f) * 0.92f;
}

/* The pin and the label of a marker whose tip is at (x, y). */
static void rvn_map_marker_rects(const rvn_map_t* map, const rvn_map_marker_t* marker, float x, float y, rvn_rect_t* pin, rvn_rect_t* label) {
	const rvn_widget_t* widget = &map->base;
	*pin = rvn_rect(x - 10.0f, y - 30.0f, 20.0f, 30.0f);
	if (marker->label && marker->label[0]) {
		float size = rvn_map_marker_label_size(widget);
		float width = rvn_widget_text_width(widget, R_INVALID_ID, size, marker->label);
		float height = rvn_widget_line_height(widget, R_INVALID_ID, size);
		*label = rvn_rect(x + 12.0f, y - 20.0f - height * 0.5f - 2.0f, width + 12.0f, height + 4.0f);
	} else {
		*label = rvn_rect(x, y, 0.0f, 0.0f);
	}
}

/* The copies of the world side by side that may show a point: offsets (in worlds) from the nearest one. */
static int rvn_map_copies(const rvn_map_t* map) {
	double world = rvn_map_world(map);
	return world >= map->base.rect.w ? 0 : (int)ceil(map->base.rect.w / world * 0.5) + 1;
}

static int rvn_map_inside(rvn_rect_t rect, float x, float y) {
	return x >= rect.x && y >= rect.y && x < rect.x + rect.w && y < rect.y + rect.h;
}

static void rvn_map_marker_point(const rvn_map_t* map, const rvn_map_marker_t* marker, float* x, float* y) {
	rvn_map_world_to_point(map, rvn_map_lon_to_x(marker->longitude), rvn_map_lat_to_y(marker->latitude), x, y);
}

/* The marker under a point of the widget (the last drawn first), or -1. */
static int rvn_map_marker_at(const rvn_map_t* map, float x, float y) {
	double world = rvn_map_world(map);
	int copies = rvn_map_copies(map), i, k;
	for (i = map->marker_count - 1; i >= 0; i--) {
		float mx, my;
		rvn_map_marker_point(map, &map->markers[i], &mx, &my);
		for (k = -copies; k <= copies; k++) {
			rvn_rect_t pin, label;
			rvn_map_marker_rects(map, &map->markers[i], mx + (float)(k * world), my, &pin, &label);
			if (rvn_map_inside(pin, x, y) || rvn_map_inside(label, x, y)) return i;
		}
	}
	return -1;
}

int rvn_vector_map_marker_info(const rvn_widget_t* widget, int index, const char** label, rvn_rect_t* rect) {
	const rvn_map_t* map = (const rvn_map_t*)widget;
	rvn_rect_t text;
	float x, y;
	if (widget->cls->type != R_WIDGET_VECTOR_MAP || index < 0 || index >= map->marker_count) return R_FALSE;
	rvn_map_marker_point(map, &map->markers[index], &x, &y);
	rvn_map_marker_rects(map, &map->markers[index], x, y, rect, &text);
	*label = map->markers[index].label ? map->markers[index].label : "";
	return R_TRUE;
}

void rvn_vector_map_press_marker(rvn_widget_t* widget, int index) {
	rvn_map_t* map = (rvn_map_t*)widget;
	if (widget->cls->type != R_WIDGET_VECTOR_MAP || index < 0 || index >= map->marker_count) return;
	if (map->marker_callback) map->marker_callback(widget->id, map->markers[index].id, map->marker_user);
}

static void rvn_map_paint_marker(const rvn_map_t* map, RPainter* painter, const rvn_map_marker_t* marker, float x, float y) {
	const rvn_widget_t* widget = &map->base;
	rvn_color_t color = marker->has_color ? marker->color : rvn_widget_color(widget, R_COLOR_ACCENT);
	rvn_color_t edge = rvn_color_mix(color, 0xFF000000u, 0.35f);
	rvn_rect_t pin, label;
	float head_y = y - 20.0f;

	rvn_map_marker_rects(map, marker, x, y, &pin, &label);
	/* the shadow on the ground, the point, the head, the hole */
	rvn_paint_box(painter, rvn_rect(x - 6.0f, y - 2.5f, 12.0f, 5.0f), 2.5f, rvn_rgba8(0, 0, 0, 70), 0.0f, 0);
	rvn_paint_triangle(painter, x - 7.4f, head_y + 4.6f, x + 7.4f, head_y + 4.6f, x, y, edge);
	rvn_paint_triangle(painter, x - 6.2f, head_y + 4.0f, x + 6.2f, head_y + 4.0f, x, y - 1.6f, color);
	rvn_paint_box(painter, rvn_rect(x - 9.0f, head_y - 9.0f, 18.0f, 18.0f), 9.0f, color, 1.0f, edge);
	rvn_paint_box(painter, rvn_rect(x - 3.5f, head_y - 3.5f, 7.0f, 7.0f), 3.5f, 0xFFFFFFFFu, 0.0f, 0);

	if (label.w > 0.0f) {
		float size = rvn_map_marker_label_size(widget);
		rvn_color_t back = rvn_color_fade(rvn_widget_color(widget, R_COLOR_PANEL), 0.88f);
		rvn_paint_shadow(painter, label, label.h * 0.5f, 6.0f, rvn_rgba8(0, 0, 0, 50));
		rvn_paint_box(painter, label, label.h * 0.5f, back, 1.0f, rvn_color_fade(rvn_widget_color(widget, R_COLOR_BORDER), 0.6f));
		rvn_paint_text(painter, R_INVALID_ID, size, label.x + 6.0f, label.y + 2.0f, marker->label, -1, rvn_widget_color(widget, R_COLOR_TEXT));
	}
}

/* The markers, on every copy of the world that is seen; over the style's labels, which don't make way for them. */
static void rvn_map_paint_markers(rvn_map_t* map, RPainter* painter) {
	const float w = map->base.rect.w, h = map->base.rect.h;
	double world = rvn_map_world(map);
	int copies = rvn_map_copies(map), i, k;
	for (i = 0; i < map->marker_count; i++) {
		float mx, my;
		rvn_map_marker_point(map, &map->markers[i], &mx, &my);
		if (my < -4.0f || my > h + 40.0f) continue;
		for (k = -copies; k <= copies; k++) {
			float px = mx + (float)(k * world);
			if (px < -300.0f || px > w + 40.0f) continue;
			rvn_map_paint_marker(map, painter, &map->markers[i], px, my);
		}
	}
}

/* What is drawn over the map: the markers, then the attribution. */
static void rvn_map_paint_attribution(rvn_map_t* map, RPainter* painter) {
	const float size = 11.0f, pad_x = 6.0f, pad_y = 2.0f, margin = 6.0f;
	rvn_widget_t* widget = &map->base;
	float w, h, x, y;
	rvn_map_paint_markers(map, painter);
	if (!map->attribution || !map->attribution[0]) return;
	w = rvn_widget_text_width(widget, R_INVALID_ID, size, map->attribution) + pad_x * 2.0f;
	h = rvn_widget_line_height(widget, R_INVALID_ID, size) + pad_y * 2.0f;
	x = widget->rect.w - margin - w;
	y = widget->rect.h - margin - h;
	rvn_paint_box(painter, rvn_rect(x, y, w, h), 4.0f, rvn_rgba(1.0f, 1.0f, 1.0f, 0.8f), 0.0f, 0);
	rvn_paint_text(painter, R_INVALID_ID, size, x + pad_x, y + pad_y, map->attribution, -1, rvn_rgba(0.2f, 0.2f, 0.2f, 1.0f));
}

static void rvn_map_camera_changed(rvn_widget_t* widget);

/* UI thread, at the next frame: a flight that ended as the map painted is told outside the paint, if the map is still there. */
static void rvn_map_changed_task(void* user_data) {
	rvn_map_t* map = rvn_map_from((Rid)(uintptr_t)user_data);
	if (!map) return;
	map->changed_posted = R_FALSE;
	rvn_map_camera_changed(&map->base);
}

/* What moves the camera by itself stops: a flight, a zoom, a glide. */
static void rvn_map_stop(rvn_map_t* map) {
	map->flying = map->zooming = map->coasting = R_FALSE;
	map->vx = map->vy = 0.0f;
}

static void rvn_map_pan_by(rvn_map_t* map, float dx, float dy);

/* The place of a zoom back under its point of the widget. */
static void rvn_map_place_anchor(rvn_map_t* map) {
	double world = rvn_map_world(map);
	map->center_x = rvn_map_wrap(map->anchor_wx - ((double)map->anchor_x - map->base.rect.w * 0.5) / world);
	map->center_y = map->anchor_wy - ((double)map->anchor_y - map->base.rect.h * 0.5) / world;
}

/*
 * Advances a flight, a zoom and a glide; while painting. The camera eases to its end, a flight
 * the shorter way round the world; the labels move with it (it counts as moving) and are
 * placed again where it stops. The application is told at the next frame (of an end, and of
 * each step of a glide): its callback may change the tree, which must not change while it is
 * painted.
 */
static void rvn_map_step(rvn_map_t* map, RPainter* painter) {
	double dt = rvn_clampf(painter->dt, 0.0f, 0.1f), k = 1.0 - exp(-dt * 12.0), dx, dy, world;
	int told = R_FALSE;
	if (map->flying) {
		dx = map->fly_x - map->center_x;
		dx -= floor(dx + 0.5);
		map->center_x = rvn_map_wrap(map->center_x + dx * k);
		map->center_y += (map->fly_y - map->center_y) * k;
		map->zoom += (map->fly_zoom - map->zoom) * k;
		map->moved_at = rvn_clock_seconds();
		world = rvn_map_world(map);
		dx = map->fly_x - map->center_x;
		dx -= floor(dx + 0.5);
		dy = map->fly_y - map->center_y;
		if (fabs(dx) * world < 0.25 && fabs(dy) * world < 0.25 && fabs(map->fly_zoom - map->zoom) < 0.002) {
			map->center_x = map->fly_x;
			map->center_y = map->fly_y;
			map->zoom = map->fly_zoom;
			map->flying = R_FALSE;
			told = R_TRUE;
		}
	} else if (map->zooming) {
		map->zoom += (map->zoom_target - map->zoom) * k;
		if (fabs(map->zoom_target - map->zoom) < 0.002) {
			map->zoom = map->zoom_target;
			map->zooming = R_FALSE;
			told = R_TRUE;
		}
		rvn_map_place_anchor(map);
		map->moved_at = rvn_clock_seconds();
	}
	if (map->dragging && map->moved && dt > 0.0) {
		/* the speed of the hand: the newest frames weigh most */
		map->vx = map->vx * 0.4f + map->drag_dx / (float)dt * 0.6f;
		map->vy = map->vy * 0.4f + map->drag_dy / (float)dt * 0.6f;
		map->drag_dx = map->drag_dy = 0.0f;
	}
	if (map->coasting) {
		float decay = (float)exp(-dt * 4.0);
		rvn_map_pan_by(map, map->vx * (float)dt, map->vy * (float)dt);
		map->vx *= decay;
		map->vy *= decay;
		map->moved_at = rvn_clock_seconds();
		if (fabsf(map->vx) + fabsf(map->vy) < 12.0f) map->coasting = R_FALSE;
		told = R_TRUE;
	}
	if (told && !map->changed_posted) {
		map->changed_posted = R_TRUE;
		Rtask_post(rvn_map_changed_task, (void*)(uintptr_t)map->base.id);
	}
	if (map->flying || map->zooming || map->coasting) rvn_paint_keep_animating(painter);
}

static void rvn_map_paint_map(rvn_widget_t* widget, RPainter* painter) {
	rvn_map_t* map = (rvn_map_t*)widget;
	const rvn_map_style_t* style = map->style;
	const float width = widget->rect.w, height = widget->rect.h;
	double zoom, world;
	double start = rvn_clock_seconds(), fill_time = 0.0, line_time = 0.0;
	double left, right, top, bottom;
	uint32_t drawn = 0, l, i;
	int tile_zoom, n, tx, ty, tx0, tx1, ty0, ty1, triangles = 0, segments = 0;

	rvn_map_step(map, painter);
	zoom = map->zoom;
	world = rvn_map_world(map);
	rvn_paint_push_clip(painter, rvn_rect(0.0f, 0.0f, width, height));
	if (!style) {
		Rdraw_rect(painter, 0.0f, 0.0f, width, height, 0.0f, 1.0f, 1.0f, 1.0f, 1.0f);
		rvn_map_paint_attribution(map, painter);
		rvn_paint_pop_clip(painter);
		return;
	}
	Rdraw_rect(painter, 0.0f, 0.0f, width, height, 0.0f, style->background[0], style->background[1], style->background[2], style->background[3]);

	/* the tiles at the zoom drawn from that cover the view; below the source's lowest zoom, none (as
	   MapLibre has it: its tiles would be a crowd of specks, millions of them far out) */
	tile_zoom = (int)floor(zoom);
	if (tile_zoom < map->tile_min) {
		rvn_map_paint_attribution(map, painter);
		rvn_paint_pop_clip(painter);
		map->clock++;
		rvn_map_retain(map, map->tile_min, 1, 1, 0, 0);
		memset(&map->stats, 0, sizeof(map->stats));
		return;
	}
	if (tile_zoom > map->tile_max) tile_zoom = map->tile_max;
	n = 1 << tile_zoom;
	left = map->center_x - width / 2.0 / world;
	right = map->center_x + width / 2.0 / world;
	top = map->center_y - height / 2.0 / world;
	bottom = map->center_y + height / 2.0 / world;
	tx0 = (int)floor(left * n);
	tx1 = (int)floor(right * n);
	ty0 = (int)floor(top * n);
	ty1 = (int)floor(bottom * n);
	/* columns past the antimeridian are the world's next copy, east or west: they stay */
	if (ty0 < 0) ty0 = 0;
	if (ty1 >= n) ty1 = n - 1;

	/* a new frame of use: tiles asked for that it no longer wants stop, then each wanted tile, or the
	   nearest ancestor ready (the tiles missing on the way are asked for) */
	map->clock++;
	rvn_map_retain(map, tile_zoom, tx0, ty0, tx1, ty1);
	for (tx = tx0; tx <= tx1; tx++) {
		for (ty = ty0; ty <= ty1; ty++) {
			int copy = rvn_map_floor_div(tx, n);
			int index = rvn_map_best(map, tile_zoom, tx - copy * n, ty);
			uint32_t k;
			if (index < 0) continue;
			for (k = 0; k < drawn && (map->drawn[k] != (uint32_t)index || map->drawn_copies[k] != copy); k++) {}
			if (k < drawn) continue;
			RVN_ARRAY_RESERVE(map->drawn, map->drawn_cap, drawn + 1);
			RVN_ARRAY_RESERVE(map->drawn_copies, map->drawn_copies_cap, drawn + 1);
			map->drawn_copies[drawn] = copy;
			map->drawn[drawn++] = (uint32_t)index;
		}
	}

	for (l = 0; l < style->layer_count; l++) {
		const rvn_map_style_layer_t* layer = &style->layers[l];
		float color[4], outline[4], line_width = 0.0f, pattern[RVN_MAP_MAX_DASHES], gap = 0.0f;
		int fill = layer->is_fill, has_outline = R_FALSE, pattern_count = 0, cap = R_LINE_CAP_BUTT;
		if (zoom < layer->min_zoom || zoom >= layer->max_zoom) continue;
		if (!rvn_map_layer_color(layer, zoom, color) || color[3] <= 0.0f) continue;
		if (fill) {
			has_outline = layer->antialias && rvn_map_layer_outline_color(layer, zoom, outline);
		} else {
			line_width = (float)rvn_map_layer_number(layer, "line-width", zoom, 1.0);
			if (!rvn_map_layer_dashes(layer, zoom, pattern, &pattern_count, RVN_MAP_MAX_DASHES)) pattern_count = 0;
			gap = (float)rvn_map_layer_number(layer, "line-gap-width", zoom, 0.0);
			cap = rvn_map_layer_line_cap(layer, zoom);
		}
		for (i = 0; i < drawn; i++) {
			rvn_map_prepared_t* tile = &map->entries[map->drawn[i]].tile;
			const rvn_map_bucket_t* bucket;
			double tiles_across = (double)(1 << tile->z);
			float scale, ox, oy;
			double part;
			if (l >= tile->bucket_count) continue;
			bucket = &tile->buckets[l];
			if (!bucket->triangle_count && !bucket->line_point_count) continue;
			scale = (float)(world / tiles_across);
			ox = (float)((tile->x / tiles_across + map->drawn_copies[i] - map->center_x) * world + width / 2.0);
			oy = (float)((tile->y / tiles_across - map->center_y) * world + height / 2.0);
			/* tiles carry a buffer past their edges: clipped to the tile, a translucent fill isn't drawn twice there */
			Rdraw_push_clip_rect(painter, ox, oy, scale, scale);
			part = rvn_clock_seconds();
			if (fill) {
				Rdraw_triangles(painter, bucket->fills, (int)bucket->triangle_count, ox, oy, scale, color[0], color[1], color[2], color[3]);
				/* one device pixel (Raven's thinnest line) over the mesh's aliased edges */
				if (has_outline && bucket->line_point_count) {
					Rdraw_polyline(painter, bucket->lines, (int)bucket->line_point_count, ox, oy, scale, 0.0f, R_LINE_CAP_ROUND,
						outline[0], outline[1], outline[2], outline[3]);
				}
				triangles += (int)bucket->triangle_count;
				fill_time += rvn_clock_seconds() - part;
			} else if (bucket->line_point_count) {
				const float* xy;
				uint32_t count;
				if (gap > 0.0f) {
					/* each side's middle is half the gap and half its own width from the line's */
					float side = gap / 2.0f / rvn_maxf(line_width, 1.0f) + 0.5f;
					xy = rvn_map_shape(tile, l, 1, pattern, pattern_count, side, line_width, scale, &count);
					Rdraw_polyline(painter, xy, (int)count, ox, oy, scale, line_width, (RLineCap)cap, color[0], color[1], color[2], color[3]);
					xy = rvn_map_shape(tile, l, 2, pattern, pattern_count, -side, line_width, scale, &count);
					Rdraw_polyline(painter, xy, (int)count, ox, oy, scale, line_width, (RLineCap)cap, color[0], color[1], color[2], color[3]);
				} else {
					xy = rvn_map_shape(tile, l, 0, pattern, pattern_count, 0.0f, line_width, scale, &count);
					Rdraw_polyline(painter, xy, (int)count, ox, oy, scale, line_width, (RLineCap)cap, color[0], color[1], color[2], color[3]);
				}
				segments += (int)bucket->segment_count;
				line_time += rvn_clock_seconds() - part;
			}
			Rdraw_pop_clip_rect(painter);
		}
	}
	if (style->symbol_count) {
		/* the labels over everything, placed again once the camera has rested somewhere new */
		rvn_map_view_t view;
		rvn_map_label_stats_t label_stats;
		int settled = map->moved_at < 0.0 || rvn_clock_seconds() - map->moved_at >= RVN_MAP_SETTLE_SECONDS;
		RVN_ARRAY_RESERVE(map->drawn_tiles, map->drawn_tiles_cap, drawn + 1);
		for (i = 0; i < drawn; i++) map->drawn_tiles[i] = &map->entries[map->drawn[i]].tile;
		view.center_x = map->center_x;
		view.center_y = map->center_y;
		view.zoom = zoom;
		view.width = width;
		view.height = height;
		memset(&label_stats, 0, sizeof(label_stats));
		label_stats.placed = map->stats.labels_placed;
		label_stats.candidates = map->stats.label_candidates;
		label_stats.icons = map->stats.icons;
		label_stats.place_ms = map->stats.place_ms;
		rvn_map_labels_draw(map->labels, painter, style, map->drawn_tiles, map->drawn_copies, drawn, &view, map->label_version, settled, map->sprite, &label_stats);
		map->stats.labels_placed = label_stats.placed;
		map->stats.label_candidates = label_stats.candidates;
		map->stats.icons = label_stats.icons;
		map->stats.labels_ms = label_stats.ms;
		map->stats.place_ms = label_stats.place_ms;
		map->stats.labels_reused = label_stats.reused;
	}
	rvn_map_paint_attribution(map, painter);
	rvn_paint_pop_clip(painter);

	map->stats.tiles = (int)drawn;
	map->stats.triangles = triangles;
	map->stats.segments = segments;
	map->stats.draw_ms = (rvn_clock_seconds() - start) * 1000.0;
	map->stats.fill_ms = fill_time * 1000.0;
	map->stats.line_ms = line_time * 1000.0;
}

static void rvn_map_paint(rvn_widget_t* widget, RPainter* painter) {
	rvn_map_paint_map(widget, painter);
	rvn_paint_focus(widget, painter, 0.0f);
}

/* ---------------------------------------------------------------------------
 *  Moving the camera
 * ------------------------------------------------------------------------- */

static void rvn_map_settled(Rid timer, void* user_data) {
	rvn_map_t* map = rvn_map_from((Rid)(uintptr_t)user_data);
	if (!map || map->settle_timer != timer) return;
	map->settle_timer = 0;
	rvn_widget_invalidate_paint(&map->base);
}

/* The camera moved: the labels move with it, and are placed again once it has rested a moment. */
static void rvn_map_moved(rvn_map_t* map) {
	map->moved_at = rvn_clock_seconds();
	if (map->settle_timer && Rtimer_is_valid(map->settle_timer)) Rtimer_destroy(map->settle_timer);
	map->settle_timer = Rtimer_create(RVN_MAP_SETTLE_SECONDS, R_FALSE, rvn_map_settled, (void*)(uintptr_t)map->base.id);
	rvn_widget_invalidate_paint(&map->base);
}

static void rvn_map_camera_changed(rvn_widget_t* widget) {
	rvn_map_t* map = (rvn_map_t*)widget;
	rvn_map_moved(map);
	if (map->camera_callback) map->camera_callback(widget->id, map->camera_user);
	/* the XML's OnChanged */
	if (rvn_widget_alive(widget)) rvn_widget_fire_action(widget);
}

static void rvn_map_pan_by(rvn_map_t* map, float dx, float dy) {
	double world = rvn_map_world(map);
	map->center_x = rvn_map_wrap(map->center_x - dx / world);
	map->center_y -= dy / world;
}

/* Zooms by delta keeping the point under (x, y) where it is. */
static int rvn_map_zoom_at(rvn_map_t* map, double delta, float x, float y) {
	const float width = map->base.rect.w, height = map->base.rect.h;
	double before = rvn_map_world(map), wx, wy, zoom;
	zoom = rvn_map_clampd(map->zoom + delta, map->min_zoom, map->max_zoom);
	if (zoom == map->zoom) return R_FALSE;
	wx = map->center_x + (x - width / 2.0) / before;
	wy = map->center_y + (y - height / 2.0) / before;
	map->zoom = zoom;
	map->center_x = rvn_map_wrap(wx - (x - width / 2.0) / rvn_map_world(map));
	map->center_y = wy - (y - height / 2.0) / rvn_map_world(map);
	return R_TRUE;
}

/* One step of the zoom (a key, a double click) to the next whole zoom around (x, y): animated when animations are on. */
static void rvn_map_zoom_step(rvn_map_t* map, int direction, float x, float y) {
	double from = map->zooming ? map->zoom_target : map->zoom;
	double to = direction > 0 ? floor(from + 1e-6) + 1.0 : ceil(from - 1e-6) - 1.0;
	to = rvn_map_clampd(to, map->min_zoom, map->max_zoom);
	map->flying = map->coasting = R_FALSE;
	if (!Rget_animations_enabled()) {
		map->zooming = R_FALSE;
		if (rvn_map_zoom_at(map, to - map->zoom, x, y)) rvn_map_camera_changed(&map->base);
		return;
	}
	if (to == map->zoom) return;
	rvn_map_point_to_world(map, x, y, &map->anchor_wx, &map->anchor_wy);
	map->anchor_x = x;
	map->anchor_y = y;
	map->zoom_target = to;
	map->zooming = R_TRUE;
	rvn_widget_invalidate_paint(&map->base);
}

static int rvn_map_event(rvn_widget_t* widget, const REvent* event) {
	rvn_map_t* map = (rvn_map_t*)widget;
	float x = event->local_x, y = event->local_y;
	switch (event->type) {
		case R_EVENT_MOUSE_DOWN:
			if (event->button != R_MOUSE_LEFT || map->dragging) return R_FALSE;
			rvn_map_stop(map);
			if (event->clicks == 2 && rvn_map_marker_at(map, x, y) < 0) {
				/* a double click zooms in (out with Shift) around the pointer; on a marker, it is two clicks */
				rvn_map_zoom_step(map, (event->modifiers & R_MOD_SHIFT) ? -1 : 1, x, y);
				return R_TRUE;
			}
			map->drag_dx = map->drag_dy = 0.0f;
			map->last_move = Rget_time();
			map->dragging = R_TRUE;
			map->moved = R_FALSE;
			map->press_x = map->drag_x = x;
			map->press_y = map->drag_y = y;
			map->pressed_marker = rvn_map_marker_at(map, x, y);
			rvn_widget_capture_mouse(widget);
			return R_TRUE;
		case R_EVENT_MOUSE_MOVE:
			if (!map->dragging) return R_FALSE;
			/* a press is a click until it moves a few units; then the hand takes the map where it was pressed */
			if (!map->moved && fabsf(x - map->press_x) + fabsf(y - map->press_y) < 4.0f) return R_TRUE;
			if (!map->moved) {
				map->moved = R_TRUE;
				widget->cursor = R_CURSOR_MOVE;
			}
			rvn_map_pan_by(map, x - map->drag_x, y - map->drag_y);
			map->drag_dx += x - map->drag_x;
			map->drag_dy += y - map->drag_y;
			map->last_move = Rget_time();
			map->drag_x = x;
			map->drag_y = y;
			rvn_map_camera_changed(widget);
			return R_TRUE;
		case R_EVENT_MOUSE_UP: {
			int marker = map->pressed_marker;
			if (!map->dragging || event->button != R_MOUSE_LEFT) return R_FALSE;
			map->dragging = R_FALSE;
			map->pressed_marker = -1;
			widget->cursor = (RCursor)0;
			rvn_widget_release_mouse(widget);
			if (!map->moved) {
				if (marker >= 0 && rvn_map_marker_at(map, x, y) == marker) rvn_vector_map_press_marker(widget, marker);
				return R_TRUE;
			}
			/* flung (still moving when let go): it glides on */
			if (Rget_animations_enabled() && Rget_time() - map->last_move < 0.08 && fabsf(map->vx) + fabsf(map->vy) > 80.0f) {
				float speed = sqrtf(map->vx * map->vx + map->vy * map->vy);
				if (speed > 4000.0f) {
					map->vx *= 4000.0f / speed;
					map->vy *= 4000.0f / speed;
				}
				map->coasting = R_TRUE;
				rvn_widget_invalidate_paint(widget);
			}
			return R_TRUE;
		}
		case R_EVENT_MOUSE_WHEEL:
			if (map->dragging) return R_TRUE;
			rvn_map_stop(map);
			if (event->wheel_precise && !(event->modifiers & R_MOD_CTRL)) {
				/* a trackpad: two fingers move the map (pinch zooms) */
				rvn_map_pan_by(map, event->wheel_x * 48.0f, event->wheel_y * 48.0f);
			} else if (!rvn_map_zoom_at(map, (event->wheel_y != 0.0f ? event->wheel_y : event->wheel_x) * 0.25, x, y)) {
				return R_TRUE;
			}
			rvn_map_camera_changed(widget);
			return R_TRUE;
		case R_EVENT_FOCUS_GAINED:
		case R_EVENT_FOCUS_LOST:
			rvn_widget_invalidate_paint(widget);
			return R_FALSE;
		case R_EVENT_KEY_DOWN: {
			/* with the focus: + and - zoom by whole steps around the middle, the arrows move the map */
			float cx = widget->rect.w * 0.5f, cy = widget->rect.h * 0.5f, dx = 0.0f, dy = 0.0f;
			if (event->modifiers & (R_MOD_CTRL | R_MOD_SUPER | R_MOD_ALT)) return R_FALSE;
			switch (event->key) {
				case R_KEY_EQUAL:
				case R_KEY_KP_ADD:
					rvn_map_zoom_step(map, 1, cx, cy);
					return R_TRUE;
				case R_KEY_MINUS:
				case R_KEY_KP_SUBTRACT:
					rvn_map_zoom_step(map, -1, cx, cy);
					return R_TRUE;
				case R_KEY_LEFT: dx = 80.0f; break;
				case R_KEY_RIGHT: dx = -80.0f; break;
				case R_KEY_UP: dy = 80.0f; break;
				case R_KEY_DOWN: dy = -80.0f; break;
				default: return R_FALSE;
			}
			rvn_map_stop(map);
			rvn_map_pan_by(map, dx, dy);
			rvn_map_camera_changed(widget);
			return R_TRUE;
		}
		default:
			return R_FALSE;
	}
}

static int rvn_map_pan(rvn_widget_t* widget, float dx, float dy, int coasting) {
	RVN_UNUSED(coasting);
	rvn_map_stop((rvn_map_t*)widget);
	rvn_map_pan_by((rvn_map_t*)widget, dx, dy);
	rvn_map_camera_changed(widget);
	return R_TRUE;
}

static int rvn_map_zoom(rvn_widget_t* widget, float factor, float x, float y) {
	rvn_map_stop((rvn_map_t*)widget);
	if (factor <= 0.0f || !rvn_map_zoom_at((rvn_map_t*)widget, log2((double)factor), x, y)) return R_FALSE;
	rvn_map_camera_changed(widget);
	return R_TRUE;
}

/* ---------------------------------------------------------------------------
 *  XML: <VectorMap Style Source Sprite ...> with <Marker> children
 * ------------------------------------------------------------------------- */

/* A number of the XML: all of it read, and finite. */
static int rvn_map_xml_double(const char* text, double* value) {
	char* end;
	double number;
	if (!text) return R_FALSE;
	while (*text == ' ' || *text == '\t') text++;
	number = strtod(text, &end);
	if (end == text) return R_FALSE;
	while (*end == ' ' || *end == '\t') end++;
	if (*end || !rvn_map_finite(number)) return R_FALSE;
	*value = number;
	return R_TRUE;
}

/* The file a document names, read whole; NULL after reporting it. *resolved is freed by the caller. */
static char* rvn_map_xml_read(const char* what, const char* path, char** resolved, size_t* size) {
	char* data;
	*resolved = rvn_xml_resolve_path(path);
	data = rvn_read_file(*resolved ? *resolved : path, size);
	if (!data) rvn_error(R_ERROR_FILE_NOT_FOUND, R_SEVERITY_WARNING, "<VectorMap>: can't read the %s %s (%s)", what, path, *resolved ? *resolved : path);
	return data;
}

/* Style read from its file, with the Source given: the style the map had stays if it can't be read. */
static int rvn_map_xml_apply_style(rvn_map_t* map) {
	return !map->xml_style || Rvector_map_set_style_json(map->base.id, map->xml_style, -1, map->xml_source);
}

/* Sprite="base": base@2x.json and .png, else base.json and .png. */
static int rvn_map_xml_sprite(rvn_widget_t* widget, const char* base) {
	static const char* const scales[] = { "@2x", "" };
	size_t i;
	char path[1024];
	if (!base || !base[0]) return Rvector_map_set_sprite(widget->id, NULL, 0, NULL, 0);
	for (i = 0; i < RVN_COUNT_OF(scales); i++) {
		char *index_path, *png_path, *index, *png;
		size_t index_size = 0, png_size = 0;
		int ok;
		snprintf(path, sizeof(path), "%s%s.json", base, scales[i]);
		index_path = rvn_xml_resolve_path(path);
		index = rvn_read_file(index_path ? index_path : path, &index_size);
		snprintf(path, sizeof(path), "%s%s.png", base, scales[i]);
		png_path = rvn_xml_resolve_path(path);
		png = index ? rvn_read_file(png_path ? png_path : path, &png_size) : NULL;
		rvn_free(index_path);
		rvn_free(png_path);
		if (!index || !png) {
			rvn_free(index);
			rvn_free(png);
			continue;
		}
		ok = Rvector_map_set_sprite(widget->id, index, (int)index_size, png, png_size);
		rvn_free(index);
		rvn_free(png);
		return ok;
	}
	rvn_error(R_ERROR_FILE_NOT_FOUND, R_SEVERITY_WARNING, "<VectorMap>: can't read the sprite %s (%s@2x.json and .png, or %s.json and .png)", base, base, base);
	return R_FALSE;
}

static int rvn_map_set_attribute(rvn_widget_t* widget, const char* name, const char* value) {
	rvn_map_t* map = (rvn_map_t*)widget;
	double number, latitude, longitude;
	int whole;
	if (RVN_ATTR("Style")) {
		char* resolved = NULL;
		char* json = NULL;
		char* previous;
		int ok;
		if (value && value[0] && !(json = rvn_map_xml_read("style", value, &resolved, NULL))) {
			rvn_free(resolved);
			return R_FALSE;
		}
		rvn_free(resolved);
		previous = map->xml_style;
		map->xml_style = json;
		ok = rvn_map_xml_apply_style(map);
		if (!ok) {
			/* (Rvector_map_set_style_json said why, and the map keeps its style) */
			map->xml_style = previous;
			rvn_free(json);
			return R_FALSE;
		}
		rvn_free(previous);
	} else if (RVN_ATTR("Source")) {
		rvn_free(map->xml_source);
		map->xml_source = value && value[0] ? rvn_strdup(value) : NULL;
		return rvn_map_xml_apply_style(map);
	} else if (RVN_ATTR("Sprite")) {
		return rvn_map_xml_sprite(widget, value);
	} else if (RVN_ATTR("Latitude") || RVN_ATTR("Lat")) {
		if (!rvn_map_xml_double(value, &number)) return R_FALSE;
		Rvector_map_get_center(widget->id, &latitude, &longitude);
		Rvector_map_set_center(widget->id, number, longitude);
	} else if (RVN_ATTR("Longitude") || RVN_ATTR("Lon") || RVN_ATTR("Lng")) {
		if (!rvn_map_xml_double(value, &number)) return R_FALSE;
		Rvector_map_get_center(widget->id, &latitude, &longitude);
		Rvector_map_set_center(widget->id, latitude, number);
	} else if (RVN_ATTR("Zoom")) {
		if (!rvn_map_xml_double(value, &number)) return R_FALSE;
		Rvector_map_set_zoom(widget->id, number);
	} else if (RVN_ATTR("MinZoom")) {
		if (!rvn_map_xml_double(value, &number) || number < 0.0 || number > map->max_zoom) return R_FALSE;
		Rvector_map_set_zoom_range(widget->id, number, map->max_zoom);
	} else if (RVN_ATTR("MaxZoom")) {
		if (!rvn_map_xml_double(value, &number) || number < map->min_zoom || number > 30.0) return R_FALSE;
		Rvector_map_set_zoom_range(widget->id, map->min_zoom, number);
	} else if (RVN_ATTR("MinTileZoom")) {
		if (!rvn_parse_int(value, &whole) || whole < 0 || whole > map->tile_max) return R_FALSE;
		Rvector_map_set_tile_zoom_range(widget->id, whole, map->tile_max);
	} else if (RVN_ATTR("MaxTileZoom")) {
		if (!rvn_parse_int(value, &whole) || whole < map->tile_min || whole > 30) return R_FALSE;
		Rvector_map_set_tile_zoom_range(widget->id, map->tile_min, whole);
	} else if (RVN_ATTR("TilePath")) {
		char* path = value && value[0] ? rvn_xml_resolve_path(value) : NULL;
		Rvector_map_set_tile_path(widget->id, path ? path : (value && value[0] ? value : NULL));
		rvn_free(path);
	} else if (RVN_ATTR("Attribution")) {
		Rvector_map_set_attribution(widget->id, value);
	} else {
		return R_FALSE;
	}
	return R_TRUE;
}

static int rvn_map_xml_child(rvn_widget_t* widget, const rvn_xml_node_t* node) {
	rvn_map_t* map = (rvn_map_t*)widget;
	const char* value;
	double latitude, longitude;
	int id, index;
	if (rvn_stricmp(node->name, "Marker") != 0) return R_FALSE;
	if (!(value = rvn_xml_attribute(node, "Latitude")) || !rvn_map_xml_double(value, &latitude)) return R_FALSE;
	if (!(value = rvn_xml_attribute(node, "Longitude")) || !rvn_map_xml_double(value, &longitude)) return R_FALSE;
	id = Rvector_map_add_marker(widget->id, latitude, longitude, rvn_xml_attribute(node, "Label"));
	index = rvn_map_marker_index(map, id);
	if (index < 0) return R_FALSE;
	if ((value = rvn_xml_attribute(node, "Color"))) {
		if (!rvn_parse_color(value, &map->markers[index].color)) return R_FALSE;
		map->markers[index].has_color = R_TRUE;
	}
	return R_TRUE;
}

static int rvn_map_touch_drags(rvn_widget_t* widget, float x, float y) {
	/* a finger on a marker clicks it */
	return rvn_map_marker_at((rvn_map_t*)widget, x, y) >= 0;
}

const rvn_widget_class_t rvn_class_map = {
	.type = R_WIDGET_VECTOR_MAP,
	.name = "VectorMap",
	.size = sizeof(rvn_map_t),
	/* (the paint asks for tiles and cuts lines: on the thread of the interface) */
	.flags = RVN_CF_NO_CHILDREN | RVN_CF_FOCUSABLE | RVN_CF_UI_PAINT,
	.init = rvn_map_init,
	.destroy = rvn_map_destroy,
	.measure = rvn_map_measure,
	.paint = rvn_map_paint,
	.event = rvn_map_event,
	.pan = rvn_map_pan,
	.zoom = rvn_map_zoom,
	.touch_drags = rvn_map_touch_drags,
	.set_attribute = rvn_map_set_attribute,
	.xml_child = rvn_map_xml_child
};

/* ---------------------------------------------------------------------------
 *  Public API
 * ------------------------------------------------------------------------- */

int Rvector_map_set_style_json(Rid id, const char* json, int length, const char* source) {
	rvn_map_t* map;
	rvn_map_style_t* style;
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, R_FALSE);
	map = (rvn_map_t*)widget;
	if (!json) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_set_style_json: no JSON");
		return R_FALSE;
	}
	style = rvn_map_style_create(json, length < 0 ? strlen(json) : (size_t)length, source);
	if (!style) {
		rvn_error(R_ERROR_INVALID_FILE_FORMAT, R_SEVERITY_ERROR, "Rvector_map_set_style_json: the style is not valid JSON");
		return R_FALSE;
	}
	rvn_map_forget_tiles(map);
	rvn_map_style_release(map->style);
	map->style = style;
	map->style_version++;
	map->label_version++;
	rvn_widget_invalidate_paint(widget);
	return R_TRUE;
}

int Rvector_map_set_sprite(Rid id, const char* index_json, int index_length, const void* png, size_t png_length) {
	rvn_map_t* map;
	rvn_map_sprite_t* sprite = NULL;
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, R_FALSE);
	map = (rvn_map_t*)widget;
	if (index_json) {
		if (!png || !png_length) {
			rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_set_sprite: no PNG");
			return R_FALSE;
		}
		sprite = rvn_map_sprite_create(index_json, index_length < 0 ? strlen(index_json) : (size_t)index_length, png, png_length);
		if (!sprite) {
			rvn_error(R_ERROR_INVALID_FILE_FORMAT, R_SEVERITY_ERROR, "Rvector_map_set_sprite: the index or the image can't be read");
			return R_FALSE;
		}
	}
	rvn_map_sprite_free(map->sprite);
	map->sprite = sprite;
	map->label_version++;
	rvn_widget_invalidate_paint(widget);
	return R_TRUE;
}

static int rvn_map_check_range(const char* function, int min_zoom, int max_zoom) {
	if (min_zoom < 0 || max_zoom < min_zoom || max_zoom > 30) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "%s: invalid range %d to %d", function, min_zoom, max_zoom);
		return R_FALSE;
	}
	return R_TRUE;
}

void Rvector_map_set_tile_zoom_range(Rid id, int min_zoom, int max_zoom) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (!rvn_map_check_range(__func__, min_zoom, max_zoom)) return;
	((rvn_map_t*)widget)->tile_min = min_zoom;
	((rvn_map_t*)widget)->tile_max = max_zoom;
	rvn_widget_invalidate_paint(widget);
}

void Rvector_map_set_tile_source(Rid id, int min_zoom, int max_zoom, RVectorMapTileRequestCallback request, RVectorMapTileCancelCallback cancel, void* user_data) {
	rvn_map_t* map;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (!rvn_map_check_range(__func__, min_zoom, max_zoom)) return;
	map = (rvn_map_t*)widget;
	map->tile_min = min_zoom;
	map->tile_max = max_zoom;
	map->request = request;
	map->cancel = cancel;
	map->source_user = user_data;
	rvn_widget_invalidate_paint(widget);
}

void Rvector_map_set_tile_path(Rid id, const char* path_template) {
	rvn_map_t* map;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	map = (rvn_map_t*)widget;
	if (path_template && strstr(path_template, "://")) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_set_tile_path: local files only (%s)", path_template);
		return;
	}
	/* the tiles of the other source go (those asked of the application are cancelled) */
	rvn_map_forget_tiles(map);
	rvn_str_set(&map->tile_path, path_template && path_template[0] ? path_template : NULL);
	rvn_widget_invalidate_paint(widget);
}

const char* Rvector_map_get_tile_path(Rid id) {
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, "");
	return ((rvn_map_t*)widget)->tile_path ? ((rvn_map_t*)widget)->tile_path : "";
}

/* Any thread: no widget is touched here, only the handle travels. */
static int rvn_map_post_arrival(const char* function, Rid id, int z, int x, int y, const void* bytes, size_t length, int failed) {
	rvn_map_arrival_t* a;
	if (z < 0 || z > 30 || x < 0 || y < 0 || x >= (1 << z) || y >= (1 << z) || (!bytes && length)) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "%s: invalid tile %d/%d/%d", function, z, x, y);
		return R_FALSE;
	}
	a = rvn_map_arrival_new();
	a->map = id;
	a->z = z;
	a->x = x;
	a->y = y;
	a->failed = failed;
	if (length) {
		a->bytes = (uint8_t*)rvn_alloc(length);
		memcpy(a->bytes, bytes, length);
		a->length = length;
	}
	Rtask_post(rvn_map_arrival_task, a);
	return R_TRUE;
}

int Rvector_map_set_tile_data(Rid id, int z, int x, int y, const void* bytes, size_t length) {
	return rvn_map_post_arrival(__func__, id, z, x, y, bytes, length, R_FALSE);
}

void Rvector_map_set_tile_failed(Rid id, int z, int x, int y) {
	rvn_map_post_arrival(__func__, id, z, x, y, NULL, 0, R_TRUE);
}

void Rvector_map_clear_tiles(Rid id) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	rvn_map_forget_tiles((rvn_map_t*)widget);
	((rvn_map_t*)widget)->label_version++;
	rvn_widget_invalidate_paint(widget);
}

RMapTileState Rvector_map_get_tile_state(Rid id, int z, int x, int y) {
	rvn_map_t* map;
	int index;
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, R_MAP_TILE_NONE);
	map = (rvn_map_t*)widget;
	index = rvn_map_entry_index(map, z, x, y);
	if (index < 0) return R_MAP_TILE_NONE;
	switch (map->entries[index].state) {
		case RVN_MAP_TILE_READY: return R_MAP_TILE_LOADED;
		case RVN_MAP_TILE_FAILED: return R_MAP_TILE_FAILED;
		default: return R_MAP_TILE_PENDING;
	}
}

void Rvector_map_set_tile_capacity(Rid id, int capacity) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (capacity < 1) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_set_tile_capacity: %d", capacity);
		return;
	}
	((rvn_map_t*)widget)->capacity = capacity;
	rvn_map_evict((rvn_map_t*)widget);
}

void Rvector_map_set_center(Rid id, double latitude, double longitude) {
	rvn_map_t* map;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	map = (rvn_map_t*)widget;
	rvn_map_stop(map);
	map->center_x = rvn_map_wrap(rvn_map_lon_to_x(longitude));
	map->center_y = rvn_map_lat_to_y(latitude);
	rvn_map_moved(map);
}

void Rvector_map_get_center(Rid id, double* latitude, double* longitude) {
	rvn_map_t* map;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	map = (rvn_map_t*)widget;
	if (longitude) *longitude = rvn_map_x_to_lon(map->center_x);
	if (latitude) *latitude = rvn_map_y_to_lat(map->center_y);
}

void Rvector_map_set_zoom(Rid id, double zoom) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	rvn_map_stop((rvn_map_t*)widget);
	((rvn_map_t*)widget)->zoom = rvn_map_clampd(zoom, 0.0, 30.0);
	rvn_map_moved((rvn_map_t*)widget);
}

void Rvector_map_animate_to(Rid id, double latitude, double longitude, double zoom) {
	rvn_map_t* map;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (!rvn_map_finite(latitude) || !rvn_map_finite(longitude) || !rvn_map_finite(zoom)) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_animate_to: not a number");
		return;
	}
	map = (rvn_map_t*)widget;
	map->fly_x = rvn_map_wrap(rvn_map_lon_to_x(longitude));
	map->fly_y = rvn_map_lat_to_y(latitude);
	map->fly_zoom = rvn_map_clampd(zoom, 0.0, 30.0);
	rvn_map_stop(map);
	if (!Rget_animations_enabled()) {
		map->center_x = map->fly_x;
		map->center_y = map->fly_y;
		map->zoom = map->fly_zoom;
		rvn_map_camera_changed(widget);
		return;
	}
	map->flying = R_TRUE;
	rvn_widget_invalidate_paint(widget);
}

double Rvector_map_get_zoom(Rid id) {
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, 0.0);
	return ((rvn_map_t*)widget)->zoom;
}

void Rvector_map_screen_to_latlon(Rid id, float x, float y, double* latitude, double* longitude) {
	double wx, wy;
	if (latitude) *latitude = 0.0;
	if (longitude) *longitude = 0.0;
	{
		RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
		rvn_map_point_to_world((rvn_map_t*)widget, x, y, &wx, &wy);
		if (latitude) *latitude = rvn_map_y_to_lat(rvn_map_clampd(wy, 0.0, 1.0));
		if (longitude) *longitude = rvn_map_x_to_lon(rvn_map_wrap(wx));
	}
}

void Rvector_map_latlon_to_screen(Rid id, double latitude, double longitude, float* x, float* y) {
	float px, py;
	if (x) *x = 0.0f;
	if (y) *y = 0.0f;
	{
		RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
		if (!rvn_map_finite(latitude) || !rvn_map_finite(longitude)) {
			rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_latlon_to_screen: not a number");
			return;
		}
		rvn_map_world_to_point((rvn_map_t*)widget, rvn_map_lon_to_x(longitude), rvn_map_lat_to_y(latitude), &px, &py);
		if (x) *x = px;
		if (y) *y = py;
	}
}

void Rvector_map_set_zoom_range(Rid id, double min_zoom, double max_zoom) {
	rvn_map_t* map;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (!(min_zoom >= 0.0) || !(max_zoom >= min_zoom) || max_zoom > 30.0) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_set_zoom_range: invalid range");
		return;
	}
	map = (rvn_map_t*)widget;
	map->min_zoom = min_zoom;
	map->max_zoom = max_zoom;
}

void Rvector_map_get_zoom_range(Rid id, double* min_zoom, double* max_zoom) {
	if (min_zoom) *min_zoom = 0.0;
	if (max_zoom) *max_zoom = 0.0;
	{
		RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
		if (min_zoom) *min_zoom = ((rvn_map_t*)widget)->min_zoom;
		if (max_zoom) *max_zoom = ((rvn_map_t*)widget)->max_zoom;
	}
}

void Rvector_map_set_attribution(Rid id, const char* text) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (rvn_str_set(&((rvn_map_t*)widget)->attribution, text && text[0] ? text : NULL)) rvn_widget_invalidate_paint(widget);
}

const char* Rvector_map_get_attribution(Rid id) {
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, "");
	return ((rvn_map_t*)widget)->attribution ? ((rvn_map_t*)widget)->attribution : "";
}

int Rvector_map_add_marker(Rid id, double latitude, double longitude, const char* label) {
	rvn_map_t* map;
	rvn_map_marker_t* marker;
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, -1);
	map = (rvn_map_t*)widget;
	if (!rvn_map_finite(latitude) || !rvn_map_finite(longitude)) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_add_marker: not a number");
		return -1;
	}
	RVN_ARRAY_RESERVE(map->markers, map->marker_cap, map->marker_count + 1);
	marker = &map->markers[map->marker_count++];
	memset(marker, 0, sizeof(*marker));
	marker->id = map->next_marker++;
	marker->latitude = latitude;
	marker->longitude = longitude;
	marker->label = label && label[0] ? rvn_strdup(label) : NULL;
	rvn_a11y_structure_changed();
	rvn_widget_invalidate_paint(widget);
	return marker->id;
}

/* The index of a marker for a public function, or -1 after reporting it. */
static int rvn_map_marker_for(Rid id, int marker, const char* function, rvn_map_t** map) {
	int index;
	rvn_widget_t* widget = rvn_widget_get(id);
	*map = rvn_map_from(id);
	if (!*map) {
		rvn_error(R_ERROR_INVALID_ID, R_SEVERITY_ERROR, "%s: %s", function, widget ? "not a vector map" : "invalid widget handle");
		return -1;
	}
	index = rvn_map_marker_index(*map, marker);
	if (index < 0) rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "%s: no marker %d", function, marker);
	return index;
}

void Rvector_map_remove_marker(Rid id, int marker) {
	rvn_map_t* map;
	int index = rvn_map_marker_for(id, marker, __func__, &map);
	if (index < 0) return;
	rvn_free(map->markers[index].label);
	memmove(&map->markers[index], &map->markers[index + 1], sizeof(rvn_map_marker_t) * (size_t)(map->marker_count - index - 1));
	map->marker_count--;
	map->pressed_marker = -1;
	rvn_a11y_structure_changed();
	rvn_widget_invalidate_paint(&map->base);
}

void Rvector_map_clear_markers(Rid id) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	rvn_map_free_markers((rvn_map_t*)widget);
	((rvn_map_t*)widget)->pressed_marker = -1;
	rvn_a11y_structure_changed();
	rvn_widget_invalidate_paint(widget);
}

int Rvector_map_get_marker_count(Rid id) {
	RVN_WIDGET(widget, id, R_WIDGET_VECTOR_MAP, 0);
	return ((rvn_map_t*)widget)->marker_count;
}

void Rvector_map_set_marker_position(Rid id, int marker, double latitude, double longitude) {
	rvn_map_t* map;
	int index = rvn_map_marker_for(id, marker, __func__, &map);
	if (index < 0) return;
	if (!rvn_map_finite(latitude) || !rvn_map_finite(longitude)) {
		rvn_error(R_ERROR_INVALID_VALUE, R_SEVERITY_ERROR, "Rvector_map_set_marker_position: not a number");
		return;
	}
	map->markers[index].latitude = latitude;
	map->markers[index].longitude = longitude;
	rvn_widget_invalidate_paint(&map->base);
}

void Rvector_map_set_marker_label(Rid id, int marker, const char* label) {
	rvn_map_t* map;
	int index = rvn_map_marker_for(id, marker, __func__, &map);
	if (index < 0) return;
	rvn_str_set(&map->markers[index].label, label && label[0] ? label : NULL);
	rvn_widget_invalidate_paint(&map->base);
}

void Rvector_map_set_marker_color(Rid id, int marker, float r, float g, float b, float a) {
	rvn_map_t* map;
	int index = rvn_map_marker_for(id, marker, __func__, &map);
	if (index < 0) return;
	map->markers[index].color = rvn_rgba(r, g, b, a);
	map->markers[index].has_color = R_TRUE;
	rvn_widget_invalidate_paint(&map->base);
}

void Rvector_map_set_marker_clicked_callback(Rid id, RVectorMapMarkerCallback callback, void* user_data) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	((rvn_map_t*)widget)->marker_callback = callback;
	((rvn_map_t*)widget)->marker_user = user_data;
}

void Rvector_map_get_stats(Rid id, RVectorMapStats* stats) {
	rvn_map_t* map;
	uint32_t i;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	if (!stats) return;
	map = (rvn_map_t*)widget;
	*stats = map->stats;
	stats->prepared_tiles = stats->pending_tiles = 0;
	stats->decode_ms = stats->prepare_ms = 0.0;
	stats->memory_bytes = 0;
	for (i = 0; i < map->entry_count; i++) {
		const rvn_map_entry_t* e = &map->entries[i];
		if (e->state == RVN_MAP_TILE_PENDING) stats->pending_tiles++;
		if (e->state != RVN_MAP_TILE_READY) continue;
		stats->prepared_tiles++;
		stats->decode_ms += e->tile.decode_ms;
		stats->prepare_ms += e->tile.prepare_ms;
		stats->memory_bytes += rvn_map_prepared_memory(&e->tile);
	}
	stats->failed_tiles = map->failures;
	stats->requested_tiles = map->requests;
}

void Rvector_map_set_camera_changed_callback(Rid id, RVectorMapCameraCallback callback, void* user_data) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_VECTOR_MAP);
	((rvn_map_t*)widget)->camera_callback = callback;
	((rvn_map_t*)widget)->camera_user = user_data;
}

#else /* RAVEN_WITH_VECTOR_MAP */

int rvn_vector_map_busy(void) {
	return R_FALSE;
}


/* A library built without the map: the functions are there, and say so. */
static void rvn_map_missing(const char* function) {
	rvn_error(R_ERROR_INVALID_OPERATION, R_SEVERITY_ERROR, "%s: Raven was built without RAVEN_WITH_VECTOR_MAP", function);
}

int Rvector_map_set_style_json(Rid id, const char* json, int length, const char* source) {
	RVN_UNUSED(id); RVN_UNUSED(json); RVN_UNUSED(length); RVN_UNUSED(source);
	rvn_map_missing(__func__);
	return R_FALSE;
}
int Rvector_map_set_sprite(Rid id, const char* index_json, int index_length, const void* png, size_t png_length) {
	RVN_UNUSED(id); RVN_UNUSED(index_json); RVN_UNUSED(index_length); RVN_UNUSED(png); RVN_UNUSED(png_length);
	rvn_map_missing(__func__);
	return R_FALSE;
}
void Rvector_map_set_tile_zoom_range(Rid id, int min_zoom, int max_zoom) {
	RVN_UNUSED(id); RVN_UNUSED(min_zoom); RVN_UNUSED(max_zoom);
	rvn_map_missing(__func__);
}
void Rvector_map_set_tile_source(Rid id, int min_zoom, int max_zoom, RVectorMapTileRequestCallback request, RVectorMapTileCancelCallback cancel, void* user_data) {
	RVN_UNUSED(id); RVN_UNUSED(min_zoom); RVN_UNUSED(max_zoom); RVN_UNUSED(request); RVN_UNUSED(cancel); RVN_UNUSED(user_data);
	rvn_map_missing(__func__);
}
int Rvector_map_set_tile_data(Rid id, int z, int x, int y, const void* bytes, size_t length) {
	RVN_UNUSED(id); RVN_UNUSED(z); RVN_UNUSED(x); RVN_UNUSED(y); RVN_UNUSED(bytes); RVN_UNUSED(length);
	rvn_map_missing(__func__);
	return R_FALSE;
}
void Rvector_map_set_tile_failed(Rid id, int z, int x, int y) {
	RVN_UNUSED(id); RVN_UNUSED(z); RVN_UNUSED(x); RVN_UNUSED(y);
	rvn_map_missing(__func__);
}
void Rvector_map_set_tile_capacity(Rid id, int capacity) {
	RVN_UNUSED(id); RVN_UNUSED(capacity);
	rvn_map_missing(__func__);
}
void Rvector_map_set_tile_path(Rid id, const char* path_template) {
	RVN_UNUSED(id); RVN_UNUSED(path_template);
	rvn_map_missing(__func__);
}
void Rvector_map_clear_tiles(Rid id) {
	RVN_UNUSED(id);
	rvn_map_missing(__func__);
}
RMapTileState Rvector_map_get_tile_state(Rid id, int z, int x, int y) {
	RVN_UNUSED(id); RVN_UNUSED(z); RVN_UNUSED(x); RVN_UNUSED(y);
	rvn_map_missing(__func__);
	return R_MAP_TILE_NONE;
}
void Rvector_map_get_zoom_range(Rid id, double* min_zoom, double* max_zoom) {
	RVN_UNUSED(id);
	if (min_zoom) *min_zoom = 0.0;
	if (max_zoom) *max_zoom = 0.0;
	rvn_map_missing(__func__);
}
const char* Rvector_map_get_attribution(Rid id) {
	RVN_UNUSED(id);
	rvn_map_missing(__func__);
	return "";
}
const char* Rvector_map_get_tile_path(Rid id) {
	RVN_UNUSED(id);
	rvn_map_missing(__func__);
	return "";
}
void Rvector_map_set_center(Rid id, double latitude, double longitude) {
	RVN_UNUSED(id); RVN_UNUSED(latitude); RVN_UNUSED(longitude);
	rvn_map_missing(__func__);
}
void Rvector_map_get_center(Rid id, double* latitude, double* longitude) {
	RVN_UNUSED(id); RVN_UNUSED(latitude); RVN_UNUSED(longitude);
	rvn_map_missing(__func__);
}
void Rvector_map_set_zoom(Rid id, double zoom) {
	RVN_UNUSED(id); RVN_UNUSED(zoom);
	rvn_map_missing(__func__);
}
double Rvector_map_get_zoom(Rid id) {
	RVN_UNUSED(id);
	rvn_map_missing(__func__);
	return 0.0;
}
void Rvector_map_animate_to(Rid id, double latitude, double longitude, double zoom) {
	RVN_UNUSED(id); RVN_UNUSED(latitude); RVN_UNUSED(longitude); RVN_UNUSED(zoom);
	rvn_map_missing(__func__);
}
int Rvector_map_add_marker(Rid id, double latitude, double longitude, const char* label) {
	RVN_UNUSED(id); RVN_UNUSED(latitude); RVN_UNUSED(longitude); RVN_UNUSED(label);
	rvn_map_missing(__func__);
	return -1;
}
void Rvector_map_remove_marker(Rid id, int marker) {
	RVN_UNUSED(id); RVN_UNUSED(marker);
	rvn_map_missing(__func__);
}
void Rvector_map_clear_markers(Rid id) {
	RVN_UNUSED(id);
	rvn_map_missing(__func__);
}
int Rvector_map_get_marker_count(Rid id) {
	RVN_UNUSED(id);
	rvn_map_missing(__func__);
	return 0;
}
void Rvector_map_set_marker_position(Rid id, int marker, double latitude, double longitude) {
	RVN_UNUSED(id); RVN_UNUSED(marker); RVN_UNUSED(latitude); RVN_UNUSED(longitude);
	rvn_map_missing(__func__);
}
void Rvector_map_set_marker_label(Rid id, int marker, const char* label) {
	RVN_UNUSED(id); RVN_UNUSED(marker); RVN_UNUSED(label);
	rvn_map_missing(__func__);
}
void Rvector_map_set_marker_color(Rid id, int marker, float r, float g, float b, float a) {
	RVN_UNUSED(id); RVN_UNUSED(marker); RVN_UNUSED(r); RVN_UNUSED(g); RVN_UNUSED(b); RVN_UNUSED(a);
	rvn_map_missing(__func__);
}
void Rvector_map_set_marker_clicked_callback(Rid id, RVectorMapMarkerCallback callback, void* user_data) {
	RVN_UNUSED(id); RVN_UNUSED(callback); RVN_UNUSED(user_data);
	rvn_map_missing(__func__);
}
/* (no vector map is ever made: a screen reader finds none) */
int rvn_vector_map_marker_info(const rvn_widget_t* widget, int index, const char** label, rvn_rect_t* rect) {
	RVN_UNUSED(widget); RVN_UNUSED(index); RVN_UNUSED(label); RVN_UNUSED(rect);
	return R_FALSE;
}
void rvn_vector_map_press_marker(rvn_widget_t* widget, int index) {
	RVN_UNUSED(widget); RVN_UNUSED(index);
}
void Rvector_map_screen_to_latlon(Rid id, float x, float y, double* latitude, double* longitude) {
	RVN_UNUSED(id); RVN_UNUSED(x); RVN_UNUSED(y);
	if (latitude) *latitude = 0.0;
	if (longitude) *longitude = 0.0;
	rvn_map_missing(__func__);
}
void Rvector_map_latlon_to_screen(Rid id, double latitude, double longitude, float* x, float* y) {
	RVN_UNUSED(id); RVN_UNUSED(latitude); RVN_UNUSED(longitude);
	if (x) *x = 0.0f;
	if (y) *y = 0.0f;
	rvn_map_missing(__func__);
}
void Rvector_map_set_zoom_range(Rid id, double min_zoom, double max_zoom) {
	RVN_UNUSED(id); RVN_UNUSED(min_zoom); RVN_UNUSED(max_zoom);
	rvn_map_missing(__func__);
}
void Rvector_map_set_attribution(Rid id, const char* text) {
	RVN_UNUSED(id); RVN_UNUSED(text);
	rvn_map_missing(__func__);
}
void Rvector_map_get_stats(Rid id, RVectorMapStats* stats) {
	RVN_UNUSED(id); RVN_UNUSED(stats);
	rvn_map_missing(__func__);
}
void Rvector_map_set_camera_changed_callback(Rid id, RVectorMapCameraCallback callback, void* user_data) {
	RVN_UNUSED(id); RVN_UNUSED(callback); RVN_UNUSED(user_data);
	rvn_map_missing(__func__);
}

#endif /* RAVEN_WITH_VECTOR_MAP */
