/**
 * Raven - widgets/scroll_box.c
 * ScrollBox (Slate SScrollBox): children stacked along one axis inside a
 * clipped, scrollable area.
 *
 * Scrolling only moves the children: their own layout is untouched, so the
 * cost of a scroll step does not depend on what the children contain.
 */

#include "common.h"

#define RVN_SCROLL_WHEEL_STEP 48.0f

typedef struct rvn_scroll_box_t {
	rvn_widget_t base;
	float spacing;
	ROrientation orientation;
	int scroll_both;
	/** Along the stacking direction / across it. */
	rvn_scrollbar_t main_bar;
	rvn_scrollbar_t cross_bar;
	/** Takes part in the user's scrolling (Rscroll_box_set_scroll_hook). */
	RScrollHook hook;
	void* hook_user;
	/** Rscroll_box_set_content_padding: left, top, right, bottom. */
	float content_padding[4];
	/** Rpanel_set_justify, less R_JUSTIFY_START: where the room goes while the content is shorter than the view. */
	int justify;
} rvn_scroll_box_t;

static void rvn_scroll_box_init(rvn_widget_t* widget) {
	((rvn_scroll_box_t*)widget)->orientation = R_VERTICAL;
}

static int rvn_scroll_box_vertical(const rvn_widget_t* widget) {
	return ((const rvn_scroll_box_t*)widget)->orientation == R_VERTICAL;
}

/* The content padding along the axis (before, after) and across it (before, after). */
static void rvn_scroll_box_padding(const rvn_widget_t* widget, float* main_before, float* main_after, float* cross_before, float* cross_after) {
	const rvn_scroll_box_t* box = (const rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	*main_before = box->content_padding[vertical ? 1 : 0];
	*main_after = box->content_padding[vertical ? 3 : 2];
	*cross_before = box->content_padding[vertical ? 0 : 1];
	*cross_after = box->content_padding[vertical ? 2 : 3];
}

/* A child's length along the axis, slot padding included: a fraction of the viewport's, or its own. */
static float rvn_scroll_box_child_length(const rvn_widget_t* widget, rvn_widget_t* child, float view_main) {
	int vertical = rvn_scroll_box_vertical(widget);
	rvn_vec2_t size = rvn_widget_measure_slot(child);
	float fraction = child->slot.fraction[vertical ? 1 : 0];
	if (fraction > 0.0f) {
		return fraction * view_main + (vertical ? child->slot.padding.t + child->slot.padding.b : child->slot.padding.l + child->slot.padding.r);
	}
	return vertical ? size.y : size.x;
}

/* Size of the stacked children and the content padding: x = along the axis, y = across. */
static rvn_vec2_t rvn_scroll_box_content(rvn_widget_t* widget, float view_main) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	float main = 0.0f, cross = 0.0f, main_before, main_after, cross_before, cross_after;
	uint32_t i, visible = 0;
	for (i = 0; i < widget->child_count; i++) {
		rvn_widget_t* child = widget->children[i];
		rvn_vec2_t size;
		if (rvn_widget_collapsed(child)) continue;
		size = rvn_widget_measure_slot(child);
		main += rvn_scroll_box_child_length(widget, child, view_main);
		cross = rvn_maxf(cross, vertical ? size.x : size.y);
		visible++;
	}
	if (visible > 1) main += box->spacing * (float)(visible - 1);
	rvn_scroll_box_padding(widget, &main_before, &main_after, &cross_before, &cross_after);
	return rvn_vec2(main + main_before + main_after, cross + cross_before + cross_after);
}

rvn_vec2_t rvn_scroll_box_viewport(const rvn_widget_t* widget) {
	const rvn_scroll_box_t* box = (const rvn_scroll_box_t*)widget;
	return rvn_scroll_box_vertical(widget) ? rvn_vec2(box->cross_bar.viewport, box->main_bar.viewport)
		: rvn_vec2(box->main_bar.viewport, box->cross_bar.viewport);
}

static rvn_vec2_t rvn_scroll_box_measure(rvn_widget_t* widget) {
	/* asks for the whole content; it scrolls when the parent gives less */
	rvn_vec2_t content = rvn_scroll_box_content(widget, rvn_scroll_box_vertical(widget) ? widget->rect.h : widget->rect.w);
	return rvn_scroll_box_vertical(widget) ? rvn_vec2(content.y, content.x) : rvn_vec2(content.x, content.y);
}

static void rvn_scroll_box_arrange(rvn_widget_t* widget) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	float bar_size = rvn_widget_metric(widget, R_METRIC_SCROLLBAR_SIZE);
	float view_main = vertical ? widget->rect.h : widget->rect.w;
	float view_cross = vertical ? widget->rect.w : widget->rect.h;
	rvn_vec2_t content = rvn_scroll_box_content(widget, view_main);
	float cross_size, position, gap, main_before, main_after, cross_before, cross_after;
	uint32_t i;

	/* a visible scrollbar takes its thickness from the other axis */
	if (content.x > view_main + 0.5f) view_cross -= bar_size;
	if (box->scroll_both && content.y > view_cross + 0.5f) {
		view_main -= bar_size;
		if (content.x > view_main + 0.5f && view_cross == (vertical ? widget->rect.w : widget->rect.h)) view_cross -= bar_size;
	}
	view_main = rvn_maxf(view_main, 0.0f);
	view_cross = rvn_maxf(view_cross, 0.0f);

	box->main_bar.content = content.x;
	box->main_bar.viewport = view_main;
	{
		float before = box->main_bar.offset;
		rvn_scrollbar_clamp(&box->main_bar);
		/* the content got shorter under a view at its end, and the offset came
		 * back with it: what is drawn comes back at once too. The smooth scroll
		 * would draw past the end of the content (a blank band) for a few frames. */
		if (box->main_bar.offset < before && box->main_bar.shown.started && box->main_bar.shown.value > box->main_bar.offset) {
			rvn_spring_set(&box->main_bar.shown, box->main_bar.offset);
		}
	}
	/* without cross scrolling the children are simply as wide as the view */
	cross_size = box->scroll_both ? rvn_maxf(content.y, view_cross) : view_cross;
	box->cross_bar.content = cross_size;
	box->cross_bar.viewport = view_cross;
	rvn_scrollbar_clamp(&box->cross_bar);

	/* the content padding scrolls with the children: room before the first, after the last and beside them */
	rvn_scroll_box_padding(widget, &main_before, &main_after, &cross_before, &cross_after);
	cross_size = rvn_maxf(0.0f, cross_size - cross_before - cross_after);
	position = main_before - box->main_bar.offset;
	gap = 0.0f;
	/* content shorter than the view: the room left goes where the justify says */
	if (box->justify != 0 && content.x < view_main) {
		float start;
		uint32_t count = 0;
		for (i = 0; i < widget->child_count; i++) if (!rvn_widget_collapsed(widget->children[i])) count++;
		rvn_justify(box->justify, view_main - content.x, count, &start, &gap);
		position += start;
	}
	for (i = 0; i < widget->child_count; i++) {
		rvn_widget_t* child = widget->children[i];
		float length, across = cross_before - box->cross_bar.offset;
		if (rvn_widget_collapsed(child)) continue;
		length = rvn_scroll_box_child_length(widget, child, view_main);
		if (vertical) rvn_widget_arrange_slot(child, rvn_rect(across, position, cross_size, length));
		else rvn_widget_arrange_slot(child, rvn_rect(position, across, length, cross_size));
		position += length + box->spacing + gap;
	}
}

/* Applies new scroll offsets at once: only the positions of the children change. */
static void rvn_scroll_box_apply(rvn_widget_t* widget) {
	rvn_scroll_box_arrange(widget);
	rvn_widget_invalidate_paint(widget);
}

static void rvn_scroll_box_tracks(const rvn_widget_t* widget, rvn_rect_t* main_track, rvn_rect_t* cross_track) {
	const rvn_scroll_box_t* box = (const rvn_scroll_box_t*)widget;
	float bar_size = rvn_widget_metric(widget, R_METRIC_SCROLLBAR_SIZE);
	int cross_needed = rvn_scrollbar_needed(&box->cross_bar);
	int main_needed = rvn_scrollbar_needed(&box->main_bar);
	if (rvn_scroll_box_vertical(widget)) {
		*main_track = rvn_rect(widget->rect.w - bar_size, 0.0f, bar_size, widget->rect.h - (cross_needed ? bar_size : 0.0f));
		*cross_track = rvn_rect(0.0f, widget->rect.h - bar_size, widget->rect.w - (main_needed ? bar_size : 0.0f), bar_size);
	} else {
		*main_track = rvn_rect(0.0f, widget->rect.h - bar_size, widget->rect.w - (cross_needed ? bar_size : 0.0f), bar_size);
		*cross_track = rvn_rect(widget->rect.w - bar_size, 0.0f, bar_size, widget->rect.h - (main_needed ? bar_size : 0.0f));
	}
}

/* Nothing of its own to draw: only moves the children from where the layout
 * put them (the offset) to where the scrolling is drawn this frame. */
static void rvn_scroll_box_paint(rvn_widget_t* widget, RPainter* painter) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	float main = box->main_bar.offset - rvn_scrollbar_shown(&box->main_bar, painter);
	float cross = box->cross_bar.offset - rvn_scrollbar_shown(&box->cross_bar, painter);
	/* whole pixels: scrolled text stays sharp */
	main = floorf(main * painter->scale + 0.5f) / painter->scale;
	cross = floorf(cross * painter->scale + 0.5f) / painter->scale;
	if (rvn_scroll_box_vertical(widget)) widget->child_shift = rvn_vec2(cross, main);
	else widget->child_shift = rvn_vec2(main, cross);
}

static void rvn_scroll_box_paint_overlay(rvn_widget_t* widget, RPainter* painter) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	rvn_rect_t main_track, cross_track;
	rvn_vec2_t origin = rvn_widget_origin(widget);
	float mouse_x = widget->window ? widget->window->mouse_x - origin.x : -1.0f;
	float mouse_y = widget->window ? widget->window->mouse_y - origin.y : -1.0f;
	int vertical = rvn_scroll_box_vertical(widget);

	rvn_scroll_box_tracks(widget, &main_track, &cross_track);
	rvn_scrollbar_paint(&box->main_bar, widget, painter, main_track, vertical, mouse_x, mouse_y);
	rvn_scrollbar_paint(&box->cross_bar, widget, painter, cross_track, !vertical, mouse_x, mouse_y);
}

/* What the hook consumed of `available`: kept on its side of 0 and within it. */
static float rvn_scroll_consumed(float available, float consumed) {
	return available >= 0.0f ? rvn_clampf(consumed, 0.0f, available) : rvn_clampf(consumed, available, 0.0f);
}

/* What a bar could not apply of `delta`: all that is past the end of its range once it got there, else nothing. */
static float rvn_scroll_left(const rvn_scrollbar_t* bar, float delta, float applied) {
	int at_end = (delta < 0.0f && bar->offset <= 0.0f) || (delta > 0.0f && bar->offset >= rvn_scrollbar_max(bar));
	return at_end ? delta - applied : 0.0f;
}

/*
 * The user scrolls the box by `main`, `cross` (changes of the offsets, positive towards the end),
 * offered to the hook before and after. Returns R_TRUE when the box moved or the hook took some.
 */
static int rvn_scroll_box_scroll(rvn_widget_t* widget, RScrollSource source, float main, float cross, int wheel, int coasting) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	int moved = R_FALSE, taken = R_FALSE;
	float before_main = box->main_bar.offset, before_cross = box->cross_bar.offset;
	float left_main, left_cross;
	Rid id = widget->id;
	if (box->hook) {
		float cx = 0.0f, cy = 0.0f, consumed_main, consumed_cross;
		box->hook(id, R_SCROLL_HOOK_PRE, source, vertical ? cross : main, vertical ? main : cross, &cx, &cy, box->hook_user);
		if (!rvn_widget_alive(widget)) return R_TRUE;
		consumed_main = rvn_scroll_consumed(main, vertical ? cy : cx);
		consumed_cross = rvn_scroll_consumed(cross, vertical ? cx : cy);
		taken = consumed_main != 0.0f || consumed_cross != 0.0f;
		main -= consumed_main;
		cross -= consumed_cross;
	}
	if (main != 0.0f) moved |= wheel ? rvn_scrollbar_wheel(&box->main_bar, main) : rvn_scrollbar_pan(&box->main_bar, main, coasting);
	if (cross != 0.0f) moved |= wheel ? rvn_scrollbar_wheel(&box->cross_bar, cross) : rvn_scrollbar_pan(&box->cross_bar, cross, coasting);
	if (moved) rvn_scroll_box_apply(widget);
	left_main = rvn_scroll_left(&box->main_bar, main, box->main_bar.offset - before_main);
	left_cross = rvn_scroll_left(&box->cross_bar, cross, box->cross_bar.offset - before_cross);
	if (box->hook) {
		float cx = 0.0f, cy = 0.0f;
		box->hook(id, R_SCROLL_HOOK_POST, source, vertical ? left_cross : left_main, vertical ? left_main : left_cross, &cx, &cy, box->hook_user);
		if (!rvn_widget_alive(widget)) return R_TRUE;
		if (rvn_scroll_consumed(left_main, vertical ? cy : cx) != 0.0f || rvn_scroll_consumed(left_cross, vertical ? cx : cy) != 0.0f) taken = R_TRUE;
	}
	return moved || taken;
}

static int rvn_scroll_box_event(rvn_widget_t* widget, const REvent* event) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	rvn_rect_t main_track, cross_track;
	int vertical = rvn_scroll_box_vertical(widget);
	int changed = R_FALSE, used;

	switch (event->type) {
		case R_EVENT_MOUSE_WHEEL: {
			/* the wheel scrolls vertically; with Shift, or on a horizontal box, horizontally */
			float along = vertical ? event->wheel_y : (event->wheel_y != 0.0f ? event->wheel_y : event->wheel_x);
			float across = vertical ? event->wheel_x : 0.0f;
			if (event->modifiers & R_MOD_SHIFT) {
				across = along;
				along = 0.0f;
			}
			if (along == 0.0f && across == 0.0f) return R_FALSE;
			changed = rvn_scroll_box_scroll(widget, R_SCROLL_SOURCE_WHEEL, -along * RVN_SCROLL_WHEEL_STEP, -across * RVN_SCROLL_WHEEL_STEP, R_TRUE, R_FALSE);
			if (!changed && rvn_widget_alive(widget)) rvn_widget_invalidate_paint(widget);
			/* at the end of its range, the wheel goes to the scroll box above */
			return changed;
		}
		case R_EVENT_MOUSE_DOWN:
		case R_EVENT_MOUSE_MOVE:
		case R_EVENT_MOUSE_UP:
			rvn_scroll_box_tracks(widget, &main_track, &cross_track);
			used = rvn_scrollbar_event(&box->main_bar, widget, event, main_track, vertical, &changed);
			if (!used) used = rvn_scrollbar_event(&box->cross_bar, widget, event, cross_track, !vertical, &changed);
			if (changed) rvn_scroll_box_apply(widget);
			else if (used || event->type == R_EVENT_MOUSE_MOVE) rvn_widget_invalidate_paint(widget);
			return used;
		default:
			return R_FALSE;
	}
}

static int rvn_scroll_box_set_attribute(rvn_widget_t* widget, const char* name, const char* value) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	if (RVN_ATTR("Orientation")) {
		if (!rvn_parse_orientation(value, &box->orientation)) return R_FALSE;
	} else if (RVN_ATTR("ScrollBoth")) {
		if (!rvn_parse_bool(value, &box->scroll_both)) return R_FALSE;
	} else if (RVN_ATTR("Spacing")) {
		if (!rvn_parse_float(value, &box->spacing)) return R_FALSE;
	} else if (RVN_ATTR("Justify")) {
		if (!rvn_parse_justify(value, &box->justify)) return R_FALSE;
	} else if (RVN_ATTR("ContentPadding")) {
		rvn_margin_t padding;
		if (!rvn_parse_margin(value, &padding)) return R_FALSE;
		Rscroll_box_set_content_padding(widget->id, padding.l, padding.t, padding.r, padding.b);
	} else {
		return R_FALSE;
	}
	rvn_widget_invalidate_layout(widget);
	return R_TRUE;
}

/* A finger drags the content; on the scrollbars, it drags the thumb. */
static int rvn_scroll_box_pan(rvn_widget_t* widget, float dx, float dy, int coasting) {
	int vertical = rvn_scroll_box_vertical(widget);
	return rvn_scroll_box_scroll(widget, coasting ? R_SCROLL_SOURCE_GLIDE : R_SCROLL_SOURCE_TOUCH,
		-(vertical ? dy : dx), -(vertical ? dx : dy), R_FALSE, coasting);
}

static int rvn_scroll_box_touch_drags(rvn_widget_t* widget, float x, float y) {
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	rvn_rect_t main_track, cross_track;
	rvn_scroll_box_tracks(widget, &main_track, &cross_track);
	return (rvn_scrollbar_needed(&box->main_bar) && rvn_rect_contains(main_track, x, y)) ||
		(rvn_scrollbar_needed(&box->cross_bar) && rvn_rect_contains(cross_track, x, y));
}

const rvn_widget_class_t rvn_class_scroll_box = {
	.type = R_WIDGET_SCROLL_BOX,
	.name = "ScrollBox",
	.size = sizeof(rvn_scroll_box_t),
	.flags = RVN_CF_CLIP | RVN_CF_NO_MIRROR,
	.init = rvn_scroll_box_init,
	.measure = rvn_scroll_box_measure,
	.arrange = rvn_scroll_box_arrange,
	.paint = rvn_scroll_box_paint,
	.paint_overlay = rvn_scroll_box_paint_overlay,
	.event = rvn_scroll_box_event,
	.set_attribute = rvn_scroll_box_set_attribute,
	.pan = rvn_scroll_box_pan,
	.touch_drags = rvn_scroll_box_touch_drags
};

/* ---------------------------------------------------------------------------
 *  Public API
 * ------------------------------------------------------------------------- */

/* Offsets are validated against the current layout. */
static void rvn_scroll_box_sync(rvn_widget_t* widget) {
	if (widget->window && widget->window->needs_layout) rvn_window_layout(widget->window);
}

void Rscroll_box_set_orientation(Rid id, ROrientation orientation) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	if (orientation != R_HORIZONTAL && orientation != R_VERTICAL) {
		rvn_error(R_ERROR_INVALID_ENUM, R_SEVERITY_ERROR, "Rscroll_box_set_orientation: invalid orientation");
		return;
	}
	((rvn_scroll_box_t*)widget)->orientation = orientation;
	rvn_widget_invalidate_layout(widget);
}

void Rscroll_box_set_scroll_both(Rid id, int enabled) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	((rvn_scroll_box_t*)widget)->scroll_both = enabled != 0;
	rvn_widget_invalidate_layout(widget);
}

void Rscroll_box_set_offset(Rid id, float x, float y) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	rvn_scroll_box_sync(widget);
	rvn_scrollbar_set(&box->main_bar, vertical ? y : x);
	rvn_scrollbar_set(&box->cross_bar, vertical ? x : y);
	rvn_scroll_box_apply(widget);
}

void Rscroll_box_jump_to_offset(Rid id, float x, float y) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	rvn_scroll_box_sync(widget);
	rvn_scrollbar_set(&box->main_bar, vertical ? y : x);
	rvn_scrollbar_set(&box->cross_bar, vertical ? x : y);
	/* what is drawn is there at once */
	rvn_spring_set(&box->main_bar.shown, box->main_bar.offset);
	rvn_spring_set(&box->cross_bar.shown, box->cross_bar.offset);
	rvn_scroll_box_apply(widget);
}

void Rscroll_box_animate_offset(Rid id, float x, float y) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	int vertical = rvn_scroll_box_vertical(widget);
	rvn_scroll_box_sync(widget);
	/* the drawn position glides after the target, as it does after the wheel's and Rscroll_box_set_offset's */
	rvn_scrollbar_set(&box->main_bar, vertical ? y : x);
	rvn_scrollbar_set(&box->cross_bar, vertical ? x : y);
	rvn_scroll_box_apply(widget);
}

void Rscroll_box_get_drawn_offset(Rid id, float* x, float* y) {
	rvn_widget_t* widget;
	rvn_scroll_box_t* box;
	float main, cross;
	if (x) *x = 0.0f;
	if (y) *y = 0.0f;
	widget = rvn_widget_check(id, R_WIDGET_SCROLL_BOX, __func__);
	if (!widget) return;
	box = (rvn_scroll_box_t*)widget;
	main = box->main_bar.shown.started ? box->main_bar.shown.value : box->main_bar.offset;
	cross = box->cross_bar.shown.started ? box->cross_bar.shown.value : box->cross_bar.offset;
	if (rvn_scroll_box_vertical(widget)) {
		if (x) *x = cross;
		if (y) *y = main;
	} else {
		if (x) *x = main;
		if (y) *y = cross;
	}
}

void Rscroll_box_get_offset(Rid id, float* x, float* y) {
	rvn_widget_t* widget;
	rvn_scroll_box_t* box;
	int vertical;
	if (x) *x = 0.0f;
	if (y) *y = 0.0f;
	widget = rvn_widget_check(id, R_WIDGET_SCROLL_BOX, __func__);
	if (!widget) return;
	box = (rvn_scroll_box_t*)widget;
	vertical = rvn_scroll_box_vertical(widget);
	if (x) *x = vertical ? box->cross_bar.offset : box->main_bar.offset;
	if (y) *y = vertical ? box->main_bar.offset : box->cross_bar.offset;
}

void Rscroll_box_set_scroll_hook(Rid id, RScrollHook hook, void* user_data) {
	rvn_scroll_box_t* box;
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	box = (rvn_scroll_box_t*)widget;
	box->hook = hook;
	box->hook_user = hook ? user_data : NULL;
}

void Rscroll_box_scroll_to_end(Rid id) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	rvn_scroll_box_sync(widget);
	rvn_scrollbar_set(&box->main_bar, rvn_scrollbar_max(&box->main_bar));
	rvn_scroll_box_apply(widget);
}

/* Moves a scroll bar so that a span of `size`, `position` away from the start of the view, is shown. */
static void rvn_scroll_box_reveal(rvn_scrollbar_t* bar, float position, float size) {
	float start = position + bar->offset;
	float end = start + size;
	if (start < bar->offset) rvn_scrollbar_set(bar, start);
	else if (end > bar->offset + bar->viewport) rvn_scrollbar_set(bar, end - bar->viewport);
}

void rvn_widget_reveal(rvn_widget_t* widget, float margin) {
	rvn_widget_t* ancestor;
	rvn_widget_t* target;
	rvn_scroll_box_sync(widget);
	target = widget;
	/* every scroll box above the widget brings it into its own view */
	for (ancestor = widget->parent; ancestor; ancestor = ancestor->parent) {
		rvn_scroll_box_t* box;
		rvn_vec2_t inner, outer;
		int vertical;
		if (ancestor->cls->type != R_WIDGET_SCROLL_BOX) continue;
		box = (rvn_scroll_box_t*)ancestor;
		vertical = rvn_scroll_box_vertical(ancestor);
		inner = rvn_widget_origin(target);
		outer = rvn_widget_origin(ancestor);
		/* (the margin only around the widget itself: a scroll box inside another one is shown as it is) */
		if (vertical) {
			rvn_scroll_box_reveal(&box->main_bar, inner.y - outer.y - margin, target->rect.h + margin * 2.0f);
			if (box->scroll_both) rvn_scroll_box_reveal(&box->cross_bar, inner.x - outer.x - margin, target->rect.w + margin * 2.0f);
		} else {
			rvn_scroll_box_reveal(&box->main_bar, inner.x - outer.x - margin, target->rect.w + margin * 2.0f);
			if (box->scroll_both) rvn_scroll_box_reveal(&box->cross_bar, inner.y - outer.y - margin, target->rect.h + margin * 2.0f);
		}
		rvn_scroll_box_apply(ancestor);
		target = ancestor;
		margin = 0.0f;
	}
}

void Rwidget_scroll_into_view(Rid id) {
	RVN_WIDGET_VOID(widget, id, 0);
	rvn_widget_reveal(widget, 0.0f);
}

void Rscroll_box_set_content_padding(Rid id, float left, float top, float right, float bottom) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_SCROLL_BOX);
	rvn_scroll_box_t* box = (rvn_scroll_box_t*)widget;
	box->content_padding[0] = rvn_maxf(left, 0.0f);
	box->content_padding[1] = rvn_maxf(top, 0.0f);
	box->content_padding[2] = rvn_maxf(right, 0.0f);
	box->content_padding[3] = rvn_maxf(bottom, 0.0f);
	rvn_widget_invalidate_layout(widget);
}

const float* rvn_scroll_box_content_padding(const rvn_widget_t* widget) {
	return ((const rvn_scroll_box_t*)widget)->content_padding;
}

void rvn_scroll_box_set_justify(rvn_widget_t* widget, int justify) {
	((rvn_scroll_box_t*)widget)->justify = justify;
	rvn_widget_invalidate_layout(widget);
}

int rvn_scroll_box_justify(const rvn_widget_t* widget) {
	return ((const rvn_scroll_box_t*)widget)->justify;
}
