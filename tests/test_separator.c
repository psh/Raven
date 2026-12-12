/* A Separator's line: its thickness measured and painted, in each orientation. */
#include "test.h"
#include "../src/widget/widget.h"
#include "../src/render/renderer.h"

#include <math.h>

#define MAX_RECTS 512
static RDrawInstance g_rects[MAX_RECTS];
static Ruint g_rect_count;

static void observe_frame(const RDrawData* data, RCapture* capture) {
	Ruint i;
	(void)capture;
	g_rect_count = 0;
	for (i = 0; i < data->instance_count && g_rect_count < MAX_RECTS; i++)
		if ((data->instances[i].flags & R_PRIM_MASK) == R_PRIM_RECT && data->instances[i].border_width == 0.0f)
			g_rects[g_rect_count++] = data->instances[i];
}

/* Whether a filled rectangle exactly (x, y, w, h) was painted. */
static int painted(float x, float y, float w, float h) {
	Ruint i;
	for (i = 0; i < g_rect_count; i++) {
		const float* r = g_rects[i].rect;
		if (fabsf(r[0] - x) < 0.01f && fabsf(r[1] - y) < 0.01f && fabsf(r[2] - r[0] - w) < 0.01f && fabsf(r[3] - r[1] - h) < 0.01f) return R_TRUE;
	}
	return R_FALSE;
}

static void check_line(Rid separator, int horizontal, float thickness) {
	float x, y, w, h, dw, dh;
	Rdraw_frame();
	Rwidget_get_desired_size(separator, &dw, &dh);
	Rwidget_get_rect(separator, &x, &y, &w, &h);
	CHECK_NEAR(horizontal ? dh : dw, thickness);
	CHECK_NEAR(horizontal ? dw : dh, 1.0f);
	if (horizontal) CHECK(painted(x, y + floorf((h - thickness) * 0.5f), w, thickness));
	else CHECK(painted(x + floorf((w - thickness) * 0.5f), y, thickness, h));
}

static void test_thickness(void) {
	Rid window = Rwindow_create("Separator", 300, 200, 0);
	Rid column = Rwidget_create(R_WIDGET_VBOX);
	Rid across = Rwidget_add_child(column, Rwidget_create(R_WIDGET_SEPARATOR));
	Rid row = Rwidget_add_child(column, Rwidget_create(R_WIDGET_HBOX));
	Rid down = Rwidget_add_child(row, Rwidget_create(R_WIDGET_SEPARATOR));
	Rid label = Rwidget_add_child(row, Rwidget_create(R_WIDGET_LABEL));
	Rlabel_set_text(label, "beside");
	Rseparator_set_orientation(down, R_VERTICAL);
	Rwindow_set_content(window, column);

	/* by default, one unit, exactly as before */
	check_line(across, R_TRUE, 1.0f);
	check_line(down, R_FALSE, 1.0f);

	/* four units, measured and painted, centred */
	Rseparator_set_thickness(across, 4.0f);
	Rseparator_set_thickness(down, 4.0f);
	check_line(across, R_TRUE, 4.0f);
	check_line(down, R_FALSE, 4.0f);

	/* turned: the thickness goes with the orientation */
	Rseparator_set_orientation(across, R_VERTICAL);
	Rdraw_frame();
	{
		float dw, dh;
		Rwidget_get_desired_size(across, &dw, &dh);
		CHECK_NEAR(dw, 4.0f);
		CHECK_NEAR(dh, 1.0f);
	}
	Rseparator_set_orientation(across, R_HORIZONTAL);

	/* back to 1: as before */
	Rseparator_set_thickness(across, 1.0f);
	check_line(across, R_TRUE, 1.0f);

	/* a thickness that isn't positive: an error, the thickness kept */
	EXPECT_ERRORS_BEGIN();
	Rseparator_set_thickness(down, 0.0f);
	Rseparator_set_thickness(down, -2.0f);
	Rseparator_set_thickness(down, NAN);
	EXPECT_ERRORS_END(3);
	check_line(down, R_FALSE, 4.0f);

	Rwindow_destroy(window);
}

static void test_xml(void) {
	Rid window = Rwindow_create("Separator XML", 300, 200, 0);
	const char* xml = "<VBox><Separator Name=\"line\" Thickness=\"3\"/></VBox>";
	Rid root = Rwidget_create_from_xml(xml, strlen(xml));
	Rid line;
	float dw, dh;
	CHECK(root != R_INVALID_ID);
	Rwindow_set_content(window, root);
	line = Rwidget_find(root, "line");
	Rdraw_frame();
	Rwidget_get_desired_size(line, &dw, &dh);
	CHECK_NEAR(dh, 3.0f);
	Rwindow_destroy(window);
}

int main(void) {
	RBackendVTable backend = *rvn_backend_null();
	RInitDesc desc;
	memset(&desc, 0, sizeof(desc));
	desc.backend = R_BACKEND_CUSTOM;
	desc.headless = R_TRUE;
	desc.worker_threads = 1;
	desc.disable_render_thread = R_TRUE;
	backend.RenderFrame = observe_frame;
	Rbackend_register(&backend);
	Rerror_set_callback(test_error_callback);
	if (!Rinit_ex(&desc)) return 1;
	Rset_animations_enabled(R_FALSE);
	RUN(test_thickness);
	RUN(test_xml);
	Rshutdown();
	return test_report("test_separator");
}
