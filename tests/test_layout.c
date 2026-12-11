#include <raven/raven_draw.h>
/**
 * Raven tests - layout: the measure / arrange passes of every panel.
 * Sizes are checked through Rwidget_get_rect, in a 400 x 300 window.
 */

#include "test.h"

static Rid g_window;

/* A fixed-size block standing for any content. */
static Rid block(float width, float height) {
	Rid spacer = Rwidget_create(R_WIDGET_SPACER);
	Rwidget_set_size(spacer, width, height);
	return spacer;
}

static void test_vbox(void) {
	Rid box = Rwidget_create(R_WIDGET_VBOX);
	Rid a = Rwidget_add_child(box, block(50, 20));
	Rid b = Rwidget_add_child(box, block(80, 30));
	Rid c = Rwidget_add_child(box, block(10, 40));
	float w, h;
	Rwindow_set_content(g_window, box);

	/* auto slots stack with their desired height and fill the width */
	CHECK_RECT(a, 0, 0, 400, 20);
	CHECK_RECT(b, 0, 20, 400, 30);
	CHECK_RECT(c, 0, 50, 400, 40);
	Rwidget_get_desired_size(box, &w, &h);
	CHECK_NEAR(w, 80);
	CHECK_NEAR(h, 90);

	/* a fill slot takes what is left */
	Rslot_set_fill(b, 1.0f);
	CHECK_RECT(b, 0, 20, 400, 240);
	CHECK_RECT(c, 0, 260, 400, 40);

	/* two fill slots share in proportion to their coefficients */
	Rslot_set_fill(c, 3.0f);
	CHECK_RECT(b, 0, 20, 400, 70);
	CHECK_RECT(c, 0, 90, 400, 210);

	/* alignment across the axis, padding and spacing */
	Rslot_set_auto(b);
	Rslot_set_auto(c);
	Rslot_set_halign(a, R_HALIGN_CENTER);
	Rslot_set_halign(b, R_HALIGN_RIGHT);
	Rslot_set_padding(c, 5, 6, 7, 8);
	Rpanel_set_spacing(box, 10);
	CHECK_RECT(a, 175, 0, 50, 20);
	CHECK_RECT(b, 320, 30, 80, 30);
	CHECK_RECT(c, 5, 76, 388, 40);

	/* a collapsed child takes no space, a hidden one keeps it */
	Rwidget_set_visibility(a, R_COLLAPSED);
	CHECK_RECT(b, 320, 0, 80, 30);
	Rwidget_set_visibility(a, R_HIDDEN);
	CHECK_RECT(b, 320, 30, 80, 30);

	/* the slot maximum caps a fill slot */
	Rwidget_set_visibility(a, R_VISIBLE);
	Rslot_set_fill(b, 1.0f);
	Rslot_set_max_size(b, 100.0f);
	Rslot_set_halign(b, R_HALIGN_FILL);
	CHECK_RECT(b, 0, 30, 400, 100);
}

static void test_hbox(void) {
	Rid box = Rwidget_create(R_WIDGET_HBOX);
	Rid a = Rwidget_add_child(box, block(50, 20));
	Rid b = Rwidget_add_child(box, block(80, 30));
	Rwindow_set_content(g_window, box);
	Rslot_set_fill(b, 1.0f);
	Rslot_set_valign(a, R_VALIGN_BOTTOM);
	CHECK_RECT(a, 0, 280, 50, 20);
	CHECK_RECT(b, 50, 0, 350, 300);
	Rslot_set_valign(a, R_VALIGN_CENTER);
	CHECK_RECT(a, 0, 140, 50, 20);
}

static void test_overlay_and_border(void) {
	Rid overlay = Rwidget_create(R_WIDGET_OVERLAY);
	Rid back = Rwidget_add_child(overlay, block(10, 10));
	Rid border = Rwidget_add_child(overlay, Rwidget_create(R_WIDGET_BORDER));
	Rid inside = Rwidget_add_child(border, block(60, 40));
	Rid replaced;
	Rwindow_set_content(g_window, overlay);

	Rslot_set_halign(border, R_HALIGN_RIGHT);
	Rslot_set_valign(border, R_VALIGN_BOTTOM);
	Rslot_set_padding(border, 0, 0, 10, 10);
	Rborder_set_padding(border, 4, 4, 4, 4);
	CHECK_RECT(back, 0, 0, 400, 300);
	CHECK_RECT(border, 322, 242, 68, 48);
	CHECK_RECT(inside, 326, 246, 60, 40);

	/* a single-child panel replaces its child */
	replaced = Rwidget_add_child(border, block(20, 20));
	CHECK(!Rwidget_is_valid(inside));
	CHECK(Rwidget_get_child_count(border) == 1);
	CHECK_RECT(replaced, 366, 266, 20, 20);
}

/* A border reads back the outline, corners and shadow it was given. */
static void test_border_getters(void) {
	Rid border = Rwidget_create(R_WIDGET_BORDER);
	Rid label = Rwidget_create(R_WIDGET_LABEL);
	float width, r, g, b, a, tl, tr, br, bl, blur, ox, oy;
	Rwindow_set_content(g_window, border);

	/* nothing given: no outline, square, no shadow */
	Rborder_get_outline(border, &width, &r, &g, &b, &a);
	CHECK_NEAR(width, 0);
	CHECK_NEAR(a, 0);
	Rborder_get_corner_radius(border, &tl, &tr, &br, &bl);
	CHECK_NEAR(tl, 0);
	CHECK_NEAR(bl, 0);
	Rborder_get_shadow(border, &blur, &ox, &oy);
	CHECK_NEAR(blur, 0);

	/* a style's corner radius, until the border is given its own */
	Rwidget_set_metric(border, R_METRIC_CORNER_RADIUS, 6);
	Rborder_get_corner_radius(border, &tl, NULL, NULL, &bl);
	CHECK_NEAR(tl, 6);
	CHECK_NEAR(bl, 6);
	Rborder_set_corner_radius(border, 1, 2, 3, 4);
	Rborder_get_corner_radius(border, &tl, &tr, &br, &bl);
	CHECK_NEAR(tl, 1);
	CHECK_NEAR(tr, 2);
	CHECK_NEAR(br, 3);
	CHECK_NEAR(bl, 4);

	Rborder_set_outline(border, 2, 1, 0, 0, 1);
	Rborder_get_outline(border, &width, &r, &g, &b, &a);
	CHECK_NEAR(width, 2);
	CHECK_NEAR(r, 1);
	CHECK_NEAR(g, 0);
	CHECK_NEAR(a, 1);
	Rborder_get_outline(border, NULL, NULL, NULL, NULL, NULL);

	Rborder_set_shadow(border, 8, 1, 4);
	Rborder_get_shadow(border, &blur, &ox, &oy);
	CHECK_NEAR(blur, 8);
	CHECK_NEAR(ox, 1);
	CHECK_NEAR(oy, 4);

	/* another widget is an error, and reads as nothing */
	EXPECT_ERRORS_BEGIN();
	Rborder_get_shadow(label, &blur, &ox, &oy);
	Rborder_get_outline(label, &width, NULL, NULL, NULL, NULL);
	EXPECT_ERRORS_END(2);
	CHECK_NEAR(blur, 0);
	CHECK_NEAR(width, 0);
	Rwidget_destroy(label);
}

static void test_grid(void) {
	Rid grid = Rwidget_create(R_WIDGET_GRID);
	Rid a = Rwidget_add_child(grid, block(40, 20));
	Rid b = Rwidget_add_child(grid, block(60, 30));
	Rid c = Rwidget_add_child(grid, block(100, 10));
	Rid d = Rwidget_add_child(grid, block(20, 50));
	float w, h;
	Rwindow_set_content(g_window, grid);
	Rslot_set_grid(a, 0, 0);
	Rslot_set_grid(b, 1, 0);
	Rslot_set_grid(c, 0, 1);
	Rslot_set_grid(d, 1, 1);

	/* columns: 100, 60 - rows: 30, 50 */
	Rwidget_get_desired_size(grid, &w, &h);
	CHECK_NEAR(w, 160);
	CHECK_NEAR(h, 80);
	CHECK_RECT(a, 0, 0, 100, 30);
	CHECK_RECT(b, 100, 0, 60, 30);
	CHECK_RECT(d, 100, 30, 60, 50);

	/* a fill column takes the free width, a fill row the free height */
	Rgrid_set_column_fill(grid, 1, 1.0f);
	Rgrid_set_row_fill(grid, 0, 1.0f);
	CHECK_RECT(b, 100, 0, 300, 250);
	CHECK_RECT(c, 0, 250, 100, 50);

	/* a spanning cell covers both columns */
	Rslot_set_grid_span(c, 2, 1);
	Rwidget_set_visibility(d, R_COLLAPSED);
	CHECK_RECT(c, 0, 290, 400, 10);

	/* the first column is now only as wide as `a`; gaps of 8 between tracks */
	Rpanel_set_spacing(grid, 8);
	CHECK_RECT(b, 48, 0, 352, 282);

	/* a rejected Slot.Column / Row / span leaves the slot as it is (issue #127) */
	CHECK(!Rwidget_set_attribute(b, "Slot.Column", "-3"));
	CHECK(!Rwidget_set_attribute(b, "Slot.Row", "-1"));
	CHECK(!Rwidget_set_attribute(c, "Slot.ColumnSpan", "0"));
	CHECK(!Rwidget_set_attribute(b, "Slot.Column", "1e30")); /* not an int */
	CHECK_RECT(b, 48, 0, 352, 282);
	CHECK_RECT(c, 0, 290, 400, 10);
	/* an accepted one is clamped as by Rslot_set_grid_span */
	CHECK(Rwidget_set_attribute(c, "Slot.ColumnSpan", "100000"));
	Rwidget_get_rect(c, NULL, NULL, NULL, NULL);
	CHECK(Rwidget_set_attribute(c, "Slot.ColumnSpan", "2"));
	CHECK_RECT(b, 48, 0, 352, 282);
}

static void test_uniform_grid(void) {
	Rid grid = Rwidget_create(R_WIDGET_UNIFORM_GRID);
	Rid cells[5];
	int i;
	for (i = 0; i < 5; i++) cells[i] = Rwidget_add_child(grid, block(10, 10));
	Rwindow_set_content(g_window, grid);
	Runiform_grid_set_columns(grid, 2);
	/* 2 columns x 3 rows sharing 400 x 300 */
	CHECK_RECT(cells[0], 0, 0, 200, 100);
	CHECK_RECT(cells[1], 200, 0, 200, 100);
	CHECK_RECT(cells[4], 0, 200, 200, 100);
}

static void test_size_box_and_canvas(void) {
	Rid box = Rwidget_create(R_WIDGET_SIZE_BOX);
	Rid content = Rwidget_add_child(box, block(10, 10));
	Rid canvas, pinned, stretched;
	Rwindow_set_content(g_window, box);

	/* 2:1 inside 400 x 300 is 400 x 200, centered */
	Rsize_box_set_aspect_ratio(box, 2.0f);
	CHECK_RECT(content, 0, 50, 400, 200);
	Rsize_box_set_aspect_ratio(box, 0.5f);
	CHECK_RECT(content, 125, 0, 150, 300);

	canvas = Rwidget_create(R_WIDGET_CANVAS);
	pinned = Rwidget_add_child(canvas, block(40, 20));
	stretched = Rwidget_add_child(canvas, block(1, 1));
	Rwindow_set_content(g_window, canvas);

	/* pinned to the bottom-right corner, pivot on its own bottom-right corner */
	Rslot_set_anchors(pinned, 1, 1, 1, 1);
	Rslot_set_alignment(pinned, 1, 1);
	Rslot_set_position(pinned, -10, -10);
	CHECK_RECT(pinned, 350, 270, 40, 20);

	/* stretched over the whole canvas with a 20 unit margin */
	Rslot_set_anchors(stretched, 0, 0, 1, 1);
	Rslot_set_position(stretched, 20, 20);
	Rslot_set_size(stretched, 20, 20);
	CHECK_RECT(stretched, 20, 20, 360, 260);
}

static void test_switcher_and_constraints(void) {
	Rid switcher = Rwidget_create(R_WIDGET_SWITCHER);
	Rid first = Rwidget_add_child(switcher, block(10, 10));
	Rid second = Rwidget_add_child(switcher, block(10, 10));
	Rid box, limited;
	float w, h;
	Rwindow_set_content(g_window, switcher);
	CHECK_RECT(first, 0, 0, 400, 300);
	Rswitcher_set_index(switcher, 1);
	CHECK(Rswitcher_get_index(switcher) == 1);
	CHECK_RECT(second, 0, 0, 400, 300);

	box = Rwidget_create(R_WIDGET_VBOX);
	limited = Rwidget_add_child(box, block(500, 5));
	Rwindow_set_content(g_window, box);
	Rslot_set_halign(limited, R_HALIGN_LEFT);
	Rwidget_set_max_size(limited, 120, -1);
	Rwidget_set_min_size(limited, -1, 33);
	Rwidget_get_desired_size(limited, &w, &h);
	CHECK_NEAR(w, 120);
	CHECK_NEAR(h, 33);
	CHECK_RECT(limited, 0, 0, 120, 33);
}

static void test_scroll_box(void) {
	Rid scroll = Rwidget_create(R_WIDGET_SCROLL_BOX);
	Rid rows[10];
	float x, y, bar = Rtheme_get_metric(R_METRIC_SCROLLBAR_SIZE);
	int i;
	for (i = 0; i < 10; i++) rows[i] = Rwidget_add_child(scroll, block(50, 100));
	Rwindow_set_content(g_window, scroll);

	/* 1000 units of content in a 300 unit view: the scrollbar takes its width */
	CHECK_RECT(rows[0], 0, 0, 400 - bar, 100);
	Rscroll_box_set_offset(scroll, 0, 250);
	CHECK_RECT(rows[0], 0, -250, 400 - bar, 100);
	CHECK_RECT(rows[3], 0, 50, 400 - bar, 100);

	/* offsets are clamped to the content */
	Rscroll_box_set_offset(scroll, 0, 5000);
	Rscroll_box_get_offset(scroll, &x, &y);
	CHECK_NEAR(y, 700);
	Rscroll_box_scroll_to_end(scroll);
	CHECK_RECT(rows[9], 0, 200, 400 - bar, 100);

	Rscroll_box_set_offset(scroll, 0, 0);
	Rwidget_scroll_into_view(rows[5]);
	Rscroll_box_get_offset(scroll, &x, &y);
	CHECK_NEAR(y, 300);

	/* the mouse wheel scrolls, and widgets scrolled out of view cannot be hit */
	Rscroll_box_set_offset(scroll, 0, 0);
	Rwindow_inject_mouse_move(g_window, 100, 100);
	Rwindow_inject_mouse_wheel(g_window, 0, -1);
	Rscroll_box_get_offset(scroll, &x, &y);
	CHECK(y > 0);

	/* a box that also scrolls across brings a widget into view along both axes */
	{
		Rid grid = Rwidget_create(R_WIDGET_SCROLL_BOX);
		Rid target = R_INVALID_ID;
		float w, h;
		int row, column;
		Rscroll_box_set_scroll_both(grid, R_TRUE);
		for (row = 0; row < 5; row++) {
			Rid line = Rwidget_add_child(grid, Rwidget_create(R_WIDGET_HBOX));
			for (column = 0; column < 10; column++) {
				Rid cell = Rwidget_add_child(line, block(100, 100));
				if (row == 3 && column == 7) target = cell;
			}
		}
		Rwindow_set_content(g_window, grid);
		Rwidget_scroll_into_view(target);
		Rscroll_box_get_offset(grid, &x, &y);
		CHECK(x > 0 && y > 0);
		Rwidget_get_rect(target, &x, &y, &w, &h);
		CHECK(x >= 0 && x + w <= 400 - bar);
		CHECK(y >= 0 && y + h <= 300 - bar);
	}
}

static void test_splitter_and_wrap(void) {
	Rid splitter = Rwidget_create(R_WIDGET_SPLITTER);
	Rid left = Rwidget_add_child(splitter, block(10, 10));
	Rid right = Rwidget_add_child(splitter, block(10, 10));
	float handle = Rtheme_get_metric(R_METRIC_SPLITTER_SIZE);
	float x, y, w, h;
	Rid wrap, items[5];
	int i;
	Rwindow_set_content(g_window, splitter);

	Rslot_set_fill(left, 1.0f);
	Rslot_set_fill(right, 3.0f);
	Rwidget_get_rect(left, &x, &y, &w, &h);
	CHECK_NEAR(w, (400 - handle) * 0.25f);
	CHECK_NEAR(h, 300);

	/* dragging the handle 50 units to the right grows the left pane by 50 */
	Rwindow_inject_mouse_move(g_window, w + handle * 0.5f, 150);
	Rwindow_inject_mouse_button(g_window, R_MOUSE_LEFT, R_TRUE);
	Rwindow_inject_mouse_move(g_window, w + handle * 0.5f + 50, 150);
	Rwindow_inject_mouse_button(g_window, R_MOUSE_LEFT, R_FALSE);
	CHECK_RECT(left, 0, 0, w + 50, 300);

	/* right to left: the first pane is on the right, and its handle is on its left (issue #123) */
	Rslot_set_fill(left, 1.0f);
	Rslot_set_fill(right, 3.0f);
	Rwidget_set_direction(splitter, R_DIRECTION_RTL);
	CHECK_RECT(left, 400 - w, 0, w, 300);
	CHECK_RECT(right, 0, 0, 400 - handle - w, 300);
	/* dragging that handle 50 units to the left grows the first pane by 50 */
	Rwindow_inject_mouse_move(g_window, 400 - w - handle * 0.5f, 150);
	Rwindow_inject_mouse_button(g_window, R_MOUSE_LEFT, R_TRUE);
	Rwindow_inject_mouse_move(g_window, 400 - w - handle * 0.5f - 50, 150);
	Rwindow_inject_mouse_button(g_window, R_MOUSE_LEFT, R_FALSE);
	CHECK_RECT(left, 400 - w - 50, 0, w + 50, 300);
	CHECK_RECT(right, 0, 0, 400 - handle - w - 50, 300);
	Rwidget_set_direction(splitter, R_DIRECTION_INHERIT);

	wrap = Rwidget_create(R_WIDGET_WRAP_BOX);
	for (i = 0; i < 5; i++) items[i] = Rwidget_add_child(wrap, block(150, 40));
	Rwindow_set_content(g_window, wrap);
	/* two blocks of 150 fit in 400, the third wraps */
	CHECK_RECT(items[1], 150, 0, 150, 40);
	CHECK_RECT(items[2], 0, 40, 150, 40);
	CHECK_RECT(items[4], 0, 80, 150, 40);
	Rwidget_get_desired_size(wrap, &w, &h);
	CHECK_NEAR(h, 120);
}

static void test_window_resize_and_text(void) {
	Rid box = Rwidget_create(R_WIDGET_VBOX);
	Rid label = Rwidget_add_child(box, Rlabel_create("The quick brown fox jumps over the lazy dog, again and again and again."));
	Rid filler = Rwidget_add_child(box, block(10, 10));
	float single_w, single_h, w, h, text_w, text_h;
	Rwindow_set_content(g_window, box);
	Rslot_set_fill(filler, 1.0f);

	Rwidget_get_desired_size(label, &single_w, &single_h);
	CHECK(single_w > 300 && single_h > 8);
	Rfont_measure_text(R_INVALID_ID, 0, "The quick brown fox", &text_w, &text_h);
	CHECK(text_w > 80 && text_w < single_w);
	/* the label rounds its desired size up to whole units */
	CHECK(text_h <= single_h && text_h > single_h - 1.0f);

	/* a wrapped label gets taller when the window gets narrower */
	Rlabel_set_wrap(label, R_TRUE);
	Rwindow_set_size(g_window, 150, 300);
	Rwidget_get_rect(label, NULL, NULL, &w, &h);
	CHECK_NEAR(w, 150);
	CHECK(h >= single_h * 3 - 1);
	CHECK_RECT(filler, 0, h, 150, 300 - h);

	Rwindow_set_size(g_window, 400, 300);
	Rwidget_get_rect(label, NULL, NULL, &w, &h);
	CHECK_NEAR(w, 400);
	CHECK(h < single_h * 3);
}

static void test_tree_api(void) {
	Rid box = Rwidget_create(R_WIDGET_VBOX);
	Rid a = Rwidget_add_child(box, block(10, 10));
	Rid b = Rwidget_add_child(box, block(10, 10));
	Rid other = Rwidget_create(R_WIDGET_HBOX);
	Rwindow_set_content(g_window, box);

	Rwidget_set_name(b, "second");
	CHECK(Rwidget_find(g_window, "second") == b);
	CHECK(Rwidget_find(box, "missing") == R_INVALID_ID);
	CHECK(Rwidget_get_parent(a) == box);
	CHECK(Rwidget_get_child(box, 1) == b);
	CHECK(Rwidget_get_window(a) == g_window);
	CHECK(Rwidget_get_type(box) == R_WIDGET_VBOX);

	/* moving a widget to another parent */
	Rwidget_insert_child(other, a, 0);
	CHECK(Rwidget_get_child_count(box) == 1);
	CHECK(Rwidget_get_parent(a) == other);
	CHECK(Rwidget_get_window(a) == R_INVALID_ID);

	/* deleting a parent deletes its children; stale handles are detected */
	Rwidget_destroy(other);
	CHECK(!Rwidget_is_valid(a));
	EXPECT_ERRORS_BEGIN();
	Rwidget_set_name(a, "ghost");
	CHECK(Rwidget_add_child(a, b) == R_INVALID_ID);
	CHECK(Rwidget_add_child(box, box) == R_INVALID_ID);
	CHECK(Rwidget_add_child(b, box) == R_INVALID_ID); /* a spacer has no children */
	Rgrid_set_column_fill(box, 0, 1.0f);             /* wrong widget type */
	EXPECT_ERRORS_END(5);
}

/* Rwidget_move_child reorders in place: the order changes, the focus and the slots stay. */
static void test_move_child(void) {
	Rid box = Rwidget_create(R_WIDGET_VBOX);
	Rid a = Rwidget_add_child(box, block(10, 10));
	Rid b = Rwidget_add_child(box, block(10, 20));
	Rid input = Rwidget_add_child(box, Rwidget_create(R_WIDGET_TEXT_INPUT));
	Rid c = Rwidget_add_child(box, block(10, 30));
	float y_b, y_c;
	Rslot_set_padding(c, 5, 5, 5, 5);
	Rwindow_set_content(g_window, box);
	Rdraw_frame();
	Rwidget_focus(input);
	Rdraw_frame();
	CHECK(Rwindow_get_focused_widget(g_window) == input);

	/* forward: a (0) to the end */
	Rwidget_move_child(box, 0, 3);
	CHECK(Rwidget_get_child(box, 0) == b);
	CHECK(Rwidget_get_child(box, 1) == input);
	CHECK(Rwidget_get_child(box, 2) == c);
	CHECK(Rwidget_get_child(box, 3) == a);
	/* backward: c (2) to the front */
	Rwidget_move_child(box, 2, 0);
	CHECK(Rwidget_get_child(box, 0) == c);
	CHECK(Rwidget_get_child(box, 1) == b);
	CHECK(Rwidget_get_child(box, 2) == input);
	CHECK(Rwidget_get_child(box, 3) == a);
	CHECK(Rwidget_get_child_count(box) == 4);
	CHECK(Rwidget_get_parent(c) == box);

	/* the layout follows the new order, the slot of c moved with it */
	Rdraw_frame();
	Rwidget_get_rect(c, NULL, &y_c, NULL, NULL);
	Rwidget_get_rect(b, NULL, &y_b, NULL, NULL);
	CHECK_NEAR(y_c, 5);
	CHECK_NEAR(y_b, 40);
	/* the moved input kept the focus: a move is not a detach */
	Rwidget_move_child(box, 2, 0);
	Rdraw_frame();
	CHECK(Rwidget_get_child(box, 0) == input);
	CHECK(Rwindow_get_focused_widget(g_window) == input);

	/* moving to the same place does nothing; out of range is an error */
	Rwidget_move_child(box, 1, 1);
	CHECK(Rwidget_get_child(box, 1) == c);
	EXPECT_ERRORS_BEGIN();
	Rwidget_move_child(box, -1, 0);
	Rwidget_move_child(box, 0, 4);
	Rwidget_move_child(box, 4, 0);
	EXPECT_ERRORS_END(3);
	CHECK(Rwidget_get_child(box, 0) == input);
}

/* Rcustom_set_layout_callbacks: the application lays a custom widget's children out, in a row. */
static void row_measure(Rid widget, float* width, float* height, void* user_data) {
	int i;
	(void)user_data;
	*width = 0.0f;
	*height = 0.0f;
	for (i = 0; i < Rwidget_get_child_count(widget); i++) {
		float w, h;
		Rwidget_measure_child(Rwidget_get_child(widget, i), &w, &h);
		*width += w;
		if (h > *height) *height = h;
	}
}

static void row_arrange(Rid widget, float width, float height, void* user_data) {
	int i;
	float x = 0.0f;
	(void)width;
	(void)user_data;
	for (i = 0; i < Rwidget_get_child_count(widget); i++) {
		float w, h;
		Rid child = Rwidget_get_child(widget, i);
		Rwidget_measure_child(child, &w, &h);
		Rwidget_arrange_child(child, x, 0.0f, w, height);
		x += w;
	}
}

static void test_custom_layout(void) {
	Rid custom = Rwidget_create(R_WIDGET_CUSTOM);
	Rid a = Rwidget_add_child(custom, block(50, 20));
	Rid b = Rwidget_add_child(custom, block(80, 30));
	float w, h;
	Rcustom_set_layout_callbacks(custom, row_measure, row_arrange, NULL);
	Rwindow_set_content(g_window, custom);
	CHECK_RECT(a, 0, 0, 50, 300);
	CHECK_RECT(b, 50, 0, 80, 300);
	Rwidget_get_desired_size(custom, &w, &h);
	CHECK_NEAR(w, 130);
	CHECK_NEAR(h, 30);
	/* the slot's padding is measured and kept inside the place given */
	Rslot_set_padding(a, 5, 0, 5, 0);
	CHECK_RECT(a, 5, 0, 50, 300);
	CHECK_RECT(b, 60, 0, 80, 300);
	Rslot_set_padding(a, 0, 0, 0, 0);
	/* outside the callbacks: an error, nothing done */
	EXPECT_ERRORS_BEGIN();
	Rwidget_measure_child(a, &w, &h);
	Rwidget_arrange_child(a, 0, 0, 10, 10);
	EXPECT_ERRORS_END(2);
	CHECK_NEAR(w, 0);
	/* right to left: the row is mirrored, as any parent's */
	Rwidget_set_direction(custom, R_DIRECTION_RTL);
	CHECK_RECT(a, 350, 0, 50, 300);
	CHECK_RECT(b, 270, 0, 80, 300);
	/* no callbacks: the children fill the widget again */
	Rwidget_set_direction(custom, R_DIRECTION_LTR);
	Rcustom_set_layout_callbacks(custom, NULL, NULL, NULL);
	CHECK_RECT(a, 0, 0, 400, 300);
	Rwindow_set_content(g_window, R_INVALID_ID);
}

static void test_justify(void) {
	Rid box = Rwidget_create(R_WIDGET_HBOX);
	Rid a = Rwidget_add_child(box, block(50, 20));
	Rid b = Rwidget_add_child(box, block(50, 20));
	Rid c = Rwidget_add_child(box, block(50, 20));
	Rid vbox, grid;
	Rwindow_set_content(g_window, box);

	/* 150 of 400 used: 250 left over */
	CHECK(Rpanel_get_justify(box) == R_JUSTIFY_START);
	CHECK_RECT(a, 0, 0, 50, 300);
	CHECK_RECT(c, 100, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_CENTER);
	CHECK(Rpanel_get_justify(box) == R_JUSTIFY_CENTER);
	CHECK_RECT(a, 125, 0, 50, 300);
	CHECK_RECT(c, 225, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_END);
	CHECK_RECT(a, 250, 0, 50, 300);
	CHECK_RECT(c, 350, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_SPACE_BETWEEN);
	CHECK_RECT(a, 0, 0, 50, 300);
	CHECK_RECT(b, 175, 0, 50, 300);
	CHECK_RECT(c, 350, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_SPACE_AROUND);
	CHECK_RECT(a, 250.0f / 6.0f, 0, 50, 300);
	CHECK_RECT(b, 175, 0, 50, 300);
	CHECK_RECT(c, 400 - 50 - 250.0f / 6.0f, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_SPACE_EVENLY);
	CHECK_RECT(a, 62.5f, 0, 50, 300);
	CHECK_RECT(b, 175, 0, 50, 300);
	CHECK_RECT(c, 287.5f, 0, 50, 300);

	/* the spacing is kept, the justify adding to it */
	Rpanel_set_spacing(box, 10);
	Rpanel_set_justify(box, R_JUSTIFY_CENTER);
	CHECK_RECT(a, 115, 0, 50, 300);
	CHECK_RECT(c, 235, 0, 50, 300);

	/* a fill slot takes the room: nothing is left to justify */
	Rpanel_set_spacing(box, 0);
	Rpanel_set_justify(box, R_JUSTIFY_SPACE_EVENLY);
	Rslot_set_fill(b, 1.0f);
	CHECK_RECT(a, 0, 0, 50, 300);
	CHECK_RECT(b, 50, 0, 300, 300);
	CHECK_RECT(c, 350, 0, 50, 300);
	/* a loose fill takes its child's size when that is less than its share, the rest justified */
	Rslot_set_fill_loose(b, R_TRUE);
	CHECK_RECT(a, 62.5f, 0, 50, 300);
	CHECK_RECT(b, 175, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_START);
	CHECK_RECT(b, 50, 0, 50, 300);
	CHECK_RECT(c, 100, 0, 50, 300);
	/* a loose fill smaller than its child is its share, as a fill */
	Rslot_set_max_size(b, 20.0f);
	CHECK_RECT(b, 50, 0, 20, 300);
	Rslot_set_max_size(b, 0.0f);
	Rslot_set_fill_loose(b, R_FALSE);
	Rslot_set_auto(b);

	/* right to left: start and end follow the mirror */
	Rwidget_set_direction(box, R_DIRECTION_RTL);
	Rpanel_set_justify(box, R_JUSTIFY_START);
	CHECK_RECT(a, 350, 0, 50, 300);
	CHECK_RECT(c, 250, 0, 50, 300);
	Rpanel_set_justify(box, R_JUSTIFY_END);
	CHECK_RECT(a, 100, 0, 50, 300);
	CHECK_RECT(c, 0, 0, 50, 300);
	Rwidget_set_direction(box, R_DIRECTION_INHERIT);

	/* a VBox justifies down */
	vbox = Rwidget_create(R_WIDGET_VBOX);
	a = Rwidget_add_child(vbox, block(50, 20));
	b = Rwidget_add_child(vbox, block(50, 20));
	Rwindow_set_content(g_window, vbox);
	Rpanel_set_justify(vbox, R_JUSTIFY_CENTER);
	CHECK_RECT(a, 0, 130, 400, 20);
	CHECK_RECT(b, 0, 150, 400, 20);

	/* a panel with no justify says so */
	grid = Rwidget_create(R_WIDGET_GRID);
	EXPECT_ERRORS_BEGIN();
	Rpanel_set_justify(grid, R_JUSTIFY_CENTER);
	Rpanel_set_justify(vbox, (RJustify)12345);
	EXPECT_ERRORS_END(2);
	CHECK(Rpanel_get_justify(vbox) == R_JUSTIFY_CENTER);
	Rwidget_destroy(grid);
}

static void test_wrap_lines(void) {
	Rid wrap = Rwidget_create(R_WIDGET_WRAP_BOX);
	Rid items[5];
	int i;
	for (i = 0; i < 5; i++) items[i] = Rwidget_add_child(wrap, block(150, i == 1 ? 60 : 40));
	Rwindow_set_content(g_window, wrap);

	/* lines: 0 and 1 (60 tall), 2 and 3, then 4 */
	CHECK_RECT(items[0], 0, 0, 150, 40);
	CHECK_RECT(items[2], 0, 60, 150, 40);
	/* the line spacing, apart from the spacing between items */
	Rwrap_box_set_line_spacing(wrap, 10);
	CHECK_RECT(items[2], 0, 70, 150, 40);
	CHECK_RECT(items[4], 0, 120, 150, 40);
	Rpanel_set_spacing(wrap, 4);
	CHECK_RECT(items[1], 154, 0, 150, 60);
	CHECK_RECT(items[2], 0, 70, 150, 40);
	Rwrap_box_set_line_spacing(wrap, -1);
	CHECK_RECT(items[2], 0, 64, 150, 40);
	Rpanel_set_spacing(wrap, 0);

	/* where a shorter item sits in its line */
	Rwrap_box_set_line_alignment(wrap, R_VALIGN_CENTER);
	CHECK_RECT(items[0], 0, 10, 150, 40);
	Rwrap_box_set_line_alignment(wrap, R_VALIGN_BOTTOM);
	CHECK_RECT(items[0], 0, 20, 150, 40);
	Rwrap_box_set_line_alignment(wrap, R_VALIGN_FILL);
	CHECK_RECT(items[0], 0, 0, 150, 60);
	Rwrap_box_set_line_alignment(wrap, R_VALIGN_TOP);
	CHECK_RECT(items[0], 0, 0, 150, 40);

	/* each line justified in the width */
	Rpanel_set_justify(wrap, R_JUSTIFY_CENTER);
	CHECK(Rpanel_get_justify(wrap) == R_JUSTIFY_CENTER);
	CHECK_RECT(items[0], 50, 0, 150, 40);
	CHECK_RECT(items[1], 200, 0, 150, 60);
	CHECK_RECT(items[4], 125, 100, 150, 40);
	Rpanel_set_justify(wrap, R_JUSTIFY_SPACE_BETWEEN);
	CHECK_RECT(items[0], 0, 0, 150, 40);
	CHECK_RECT(items[1], 250, 0, 150, 60);
	/* under right to left, mirrored */
	Rpanel_set_justify(wrap, R_JUSTIFY_START);
	Rwidget_set_direction(wrap, R_DIRECTION_RTL);
	CHECK_RECT(items[0], 250, 0, 150, 40);
	Rwidget_set_direction(wrap, R_DIRECTION_INHERIT);
}

static void test_slot_fractions(void) {
	Rid hbox = Rwidget_create(R_WIDGET_HBOX);
	Rid a = Rwidget_add_child(hbox, block(50, 20));
	Rid b = Rwidget_add_child(hbox, block(50, 20));
	Rid overlay, under, loose, vbox, c;
	float w, h;
	Rwindow_set_content(g_window, hbox);

	/* half the panel's width along the axis, half its height across, aligned as a desired size */
	Rslot_set_fraction(a, 0.5f, 0.5f);
	CHECK_RECT(a, 0, 0, 200, 150);
	CHECK_RECT(b, 200, 0, 50, 300);
	Rslot_set_valign(a, R_VALIGN_CENTER);
	CHECK_RECT(a, 0, 75, 200, 150);
	/* the fill slots share what the fractions leave */
	Rslot_set_fill(b, 1.0f);
	CHECK_RECT(b, 200, 0, 200, 300);
	Rslot_set_fraction(a, 0, 0);
	Rslot_set_valign(a, R_VALIGN_FILL);
	CHECK_RECT(a, 0, 0, 50, 300);

	/* a VBox: down the axis */
	vbox = Rwidget_create(R_WIDGET_VBOX);
	c = Rwidget_add_child(vbox, block(50, 20));
	Rwindow_set_content(g_window, vbox);
	Rslot_set_fraction(c, 0.0f, 0.5f);
	CHECK_RECT(c, 0, 0, 400, 150);

	/* an Overlay: of its size, both ways */
	overlay = Rwidget_create(R_WIDGET_OVERLAY);
	c = Rwidget_add_child(overlay, block(50, 20));
	Rwindow_set_content(g_window, overlay);
	Rslot_set_fraction(c, 0.25f, 0.5f);
	Rslot_set_halign(c, R_HALIGN_CENTER);
	Rslot_set_valign(c, R_VALIGN_CENTER);
	CHECK_RECT(c, 150, 75, 100, 150);

	/* an unmeasured child takes the Overlay's size as the others make it */
	hbox = Rwidget_create(R_WIDGET_HBOX);
	overlay = Rwidget_add_child(hbox, Rwidget_create(R_WIDGET_OVERLAY));
	Rwidget_add_child(overlay, block(60, 40));
	under = Rwidget_add_child(overlay, block(200, 200));
	Rwindow_set_content(g_window, hbox);
	Rwidget_get_desired_size(overlay, &w, &h);
	CHECK_NEAR(w, 200);
	Rslot_set_measured(under, R_FALSE);
	Rwidget_get_desired_size(overlay, &w, &h);
	CHECK_NEAR(w, 60);
	CHECK_NEAR(h, 40);
	CHECK_RECT(under, 0, 0, 60, 300);
	Rslot_set_measured(under, R_TRUE);
	CHECK_RECT(under, 0, 0, 200, 300);

	/* XML */
	{
		static const char xml[] =
			"<HBox Justify=\"SpaceEvenly\">"
			"  <Spacer Name=\"x\" Width=\"50\" Height=\"20\"/>"
			"  <Spacer Name=\"y\" Width=\"50\" Height=\"20\" Slot.Fill=\"1\" Slot.FillLoose=\"true\"/>"
			"  <Spacer Name=\"z\" Width=\"50\" Height=\"20\" Slot.Fraction=\"0.25,0.5\"/>"
			"</HBox>";
		Rid root = Rwidget_create_from_xml(xml, sizeof(xml) - 1);
		CHECK(Rwidget_is_valid(root));
		Rwindow_set_content(g_window, root);
		CHECK(Rpanel_get_justify(root) == R_JUSTIFY_SPACE_EVENLY);
		/* 50 + 50 + 100 of 400: 200 left, in four gaps of 50 */
		loose = Rwidget_find(root, "y");
		CHECK_RECT(Rwidget_find(root, "x"), 50, 0, 50, 300);
		CHECK_RECT(loose, 150, 0, 50, 300);
		CHECK_RECT(Rwidget_find(root, "z"), 250, 0, 100, 150);
	}
}

static void test_aspect_sizing(void) {
	Rid vbox = Rwidget_create(R_WIDGET_VBOX);
	Rid box = Rwidget_add_child(vbox, Rwidget_create(R_WIDGET_SIZE_BOX));
	Rid inner = Rwidget_add_child(box, block(40, 10));
	Rid hbox, tall, sized;
	float w, h;
	Rwindow_set_content(g_window, vbox);
	Rsize_box_set_aspect_ratio(box, 2.0f);

	/* by default the box is its child's size, the child placed at the ratio inside, as before */
	CHECK_RECT(box, 0, 0, 400, 10);
	CHECK_RECT(inner, 190, 0, 20, 10);
	/* width first: as wide as the VBox makes it, and half as tall */
	Rsize_box_set_aspect_sizing(box, R_ASPECT_SIZING_WIDTH_FIRST);
	CHECK_RECT(box, 0, 0, 400, 200);
	CHECK_RECT(inner, 0, 0, 400, 200);
	/* a fixed width decides, or a fixed height when no width is given */
	Rwidget_set_size(box, 100, -1);
	Rwidget_get_desired_size(box, &w, &h);
	CHECK_NEAR(w, 100);
	CHECK_NEAR(h, 50);
	Rwidget_set_size(box, -1, 30);
	Rwidget_get_desired_size(box, &w, &h);
	CHECK_NEAR(w, 60);
	CHECK_NEAR(h, 30);
	Rwidget_set_size(box, -1, -1);

	/* height first: as tall as an HBox makes it, twice as wide */
	hbox = Rwidget_create(R_WIDGET_HBOX);
	tall = Rwidget_add_child(hbox, Rwidget_create(R_WIDGET_SIZE_BOX));
	Rwidget_add_child(tall, block(10, 10));
	sized = Rwidget_add_child(hbox, block(10, 10));
	Rwindow_set_content(g_window, hbox);
	Rsize_box_set_aspect_ratio(tall, 0.5f);
	Rsize_box_set_aspect_sizing(tall, R_ASPECT_SIZING_HEIGHT_FIRST);
	CHECK_RECT(tall, 0, 0, 150, 300);
	CHECK_RECT(sized, 150, 0, 10, 300);

	EXPECT_ERRORS_BEGIN();
	Rsize_box_set_aspect_sizing(tall, (RAspectSizing)7);
	EXPECT_ERRORS_END(1);
}

static void test_scroll_content_padding(void) {
	Rid scroll = Rwidget_create(R_WIDGET_SCROLL_BOX);
	Rid rows[10], view, half, other;
	float x, y, bar = Rtheme_get_metric(R_METRIC_SCROLLBAR_SIZE);
	int i;
	for (i = 0; i < 10; i++) rows[i] = Rwidget_add_child(scroll, block(50, 100));
	Rwindow_set_content(g_window, scroll);

	/* room around the content, scrolling with it */
	Rscroll_box_set_content_padding(scroll, 5, 20, 7, 30);
	CHECK_RECT(rows[0], 5, 20, 400 - bar - 12, 100);
	Rscroll_box_set_offset(scroll, 0, 5000);
	Rscroll_box_get_offset(scroll, &x, &y);
	CHECK_NEAR(y, 1050 - 300);
	Rscroll_box_set_offset(scroll, 0, 0);
	Rscroll_box_scroll_to_end(scroll);
	/* the last row ends 30 above the view's end */
	CHECK_RECT(rows[9], 5, 170, 400 - bar - 12, 100);
	Rscroll_box_set_content_padding(scroll, 0, 0, 0, 0);
	Rscroll_box_set_offset(scroll, 0, 0);
	CHECK_RECT(rows[0], 0, 0, 400 - bar, 100);

	/* a fraction of the viewport */
	view = Rwidget_create(R_WIDGET_SCROLL_BOX);
	half = Rwidget_add_child(view, block(50, 20));
	other = Rwidget_add_child(view, block(50, 100));
	Rwindow_set_content(g_window, view);
	Rslot_set_fraction(half, 0.0f, 0.5f);
	CHECK_RECT(half, 0, 0, 400, 150);
	CHECK_RECT(other, 0, 150, 400, 100);

	/* content shorter than the view is justified in it; longer, it scrolls from the start as before */
	Rpanel_set_justify(view, R_JUSTIFY_END);
	CHECK(Rpanel_get_justify(view) == R_JUSTIFY_END);
	CHECK_RECT(half, 0, 50, 400, 150);
	CHECK_RECT(other, 0, 200, 400, 100);
	Rpanel_set_justify(view, R_JUSTIFY_SPACE_BETWEEN);
	CHECK_RECT(half, 0, 0, 400, 150);
	CHECK_RECT(other, 0, 200, 400, 100);
	Rwidget_add_child(view, block(50, 300));
	CHECK_RECT(half, 0, 0, 400 - bar, 150);
	CHECK_RECT(other, 0, 150, 400 - bar, 100);
}

int main(void) {
	if (!test_init(0)) {
		printf("cannot initialize Raven\n");
		return 1;
	}
	g_window = Rwindow_create("layout", 400, 300, R_WINDOW_DEFAULT);
	CHECK(Rwindow_is_valid(g_window));

	RUN(test_vbox);
	RUN(test_hbox);
	RUN(test_overlay_and_border);
	RUN(test_border_getters);
	RUN(test_grid);
	RUN(test_uniform_grid);
	RUN(test_size_box_and_canvas);
	RUN(test_switcher_and_constraints);
	RUN(test_scroll_box);
	RUN(test_splitter_and_wrap);
	RUN(test_window_resize_and_text);
	RUN(test_tree_api);
	RUN(test_move_child);
	RUN(test_custom_layout);
	RUN(test_justify);
	RUN(test_wrap_lines);
	RUN(test_slot_fractions);
	RUN(test_scroll_content_padding);
	RUN(test_aspect_sizing);

	Rshutdown();
	return test_report("test_layout");
}
