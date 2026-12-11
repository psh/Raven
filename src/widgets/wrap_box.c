/**
 * Raven - widgets/wrap_box.c
 * WrapBox (Slate SWrapBox): children flow left to right and continue on a
 * new line when the width is used up.
 *
 * The height depends on the width the panel receives, which is only known
 * when it is arranged: the panel remembers that width and, when it changes,
 * asks for one more layout pass.
 */

#include "common.h"

typedef struct rvn_wrap_box_t {
	rvn_widget_t base;
	float spacing;
	/** RJustify less R_JUSTIFY_START: 0, packed at the start. */
	int justify;
	/** Rwrap_box_set_line_spacing: negative, the spacing. */
	float line_spacing;
	/** Rwrap_box_set_line_alignment: R_VALIGN_TOP by default. */
	RVAlign line_alignment;
	/** Width received at the last arrange; 0 before the first one. */
	float wrap_width;
} rvn_wrap_box_t;

static void rvn_wrap_box_init(rvn_widget_t* widget) {
	((rvn_wrap_box_t*)widget)->line_spacing = -1.0f;
	((rvn_wrap_box_t*)widget)->line_alignment = R_VALIGN_TOP;
}

static RVAlign rvn_wrap_box_align(const rvn_wrap_box_t* box) {
	return box->line_alignment;
}

/* Places the children [first, last) of one line, `width` wide, `y` down, `height` tall. */
static void rvn_wrap_box_place_line(rvn_widget_t* widget, uint32_t first, uint32_t last, float width, float used, uint32_t count, float y, float height) {
	rvn_wrap_box_t* box = (rvn_wrap_box_t*)widget;
	RVAlign align = rvn_wrap_box_align(box);
	float x, gap;
	uint32_t i;
	rvn_justify(box->justify, width > 0.0f ? width - used : 0.0f, count, &x, &gap);
	for (i = first; i < last; i++) {
		rvn_widget_t* child = widget->children[i];
		rvn_vec2_t size;
		float top;
		if (rvn_widget_collapsed(child)) continue;
		size = rvn_widget_measure_slot(child);
		top = y;
		if (align == R_VALIGN_CENTER) top += (height - size.y) * 0.5f;
		else if (align == R_VALIGN_BOTTOM) top += height - size.y;
		else if (align == R_VALIGN_FILL) size.y = height;
		rvn_widget_arrange_slot(child, rvn_rect(x, top, size.x, size.y));
		x += size.x + box->spacing + gap;
	}
}

/**
 * Walks the children as they flow in `width`, a line at a time. With `place`,
 * gives them their bounds. Returns the size used.
 */
static rvn_vec2_t rvn_wrap_box_flow(rvn_widget_t* widget, float width, int place) {
	rvn_wrap_box_t* box = (rvn_wrap_box_t*)widget;
	float line_gap = box->line_spacing >= 0.0f ? box->line_spacing : box->spacing;
	float x = 0.0f, y = 0.0f, line_height = 0.0f, used_width = 0.0f, line_used = 0.0f;
	uint32_t i, line_start = 0, line_count = 0;

	for (i = 0; i < widget->child_count; i++) {
		rvn_widget_t* child = widget->children[i];
		rvn_vec2_t size;
		if (rvn_widget_collapsed(child)) continue;
		size = rvn_widget_measure_slot(child);
		if (x > 0.0f && width > 0.0f && x + size.x > width + 0.01f) {
			if (place) rvn_wrap_box_place_line(widget, line_start, i, width, line_used, line_count, y, line_height);
			x = 0.0f;
			y += line_height + line_gap;
			line_height = 0.0f;
			line_start = i;
			line_count = 0;
		}
		x += size.x;
		line_used = x;
		used_width = rvn_maxf(used_width, x);
		x += box->spacing;
		line_height = rvn_maxf(line_height, size.y);
		line_count++;
	}
	if (place && line_count > 0) rvn_wrap_box_place_line(widget, line_start, widget->child_count, width, line_used, line_count, y, line_height);
	return rvn_vec2(used_width, y + line_height);
}

static rvn_vec2_t rvn_wrap_box_measure(rvn_widget_t* widget) {
	rvn_wrap_box_t* box = (rvn_wrap_box_t*)widget;
	return rvn_wrap_box_flow(widget, box->wrap_width, R_FALSE);
}

static void rvn_wrap_box_arrange(rvn_widget_t* widget) {
	rvn_wrap_box_t* box = (rvn_wrap_box_t*)widget;
	if (box->wrap_width != widget->rect.w) {
		box->wrap_width = widget->rect.w;
		/* the height we announced was computed for another width */
		rvn_widget_invalidate_layout(widget);
	}
	rvn_wrap_box_flow(widget, widget->rect.w, R_TRUE);
}

static int rvn_wrap_box_set_attribute(rvn_widget_t* widget, const char* name, const char* value) {
	rvn_wrap_box_t* box = (rvn_wrap_box_t*)widget;
	if (RVN_ATTR("Spacing")) {
		if (!rvn_parse_float(value, &box->spacing)) return R_FALSE;
		rvn_widget_invalidate_layout(widget);
		return R_TRUE;
	}
	if (RVN_ATTR("Justify")) {
		if (!rvn_parse_justify(value, &box->justify)) return R_FALSE;
		rvn_widget_invalidate_layout(widget);
		return R_TRUE;
	}
	if (RVN_ATTR("LineSpacing")) {
		if (!rvn_parse_float(value, &box->line_spacing)) return R_FALSE;
		rvn_widget_invalidate_layout(widget);
		return R_TRUE;
	}
	if (RVN_ATTR("LineAlignment")) {
		RVAlign align;
		if (rvn_stricmp(value, "Top") == 0) align = R_VALIGN_TOP;
		else if (rvn_stricmp(value, "Center") == 0) align = R_VALIGN_CENTER;
		else if (rvn_stricmp(value, "Bottom") == 0) align = R_VALIGN_BOTTOM;
		else if (rvn_stricmp(value, "Fill") == 0) align = R_VALIGN_FILL;
		else return R_FALSE;
		Rwrap_box_set_line_alignment(widget->id, align);
		return R_TRUE;
	}
	return R_FALSE;
}

const rvn_widget_class_t rvn_class_wrap_box = {
	.type = R_WIDGET_WRAP_BOX,
	.name = "WrapBox",
	.size = sizeof(rvn_wrap_box_t),
	.init = rvn_wrap_box_init,
	.flags = RVN_CF_NO_HIT,
	.measure = rvn_wrap_box_measure,
	.arrange = rvn_wrap_box_arrange,
	.set_attribute = rvn_wrap_box_set_attribute
};

void rvn_wrap_box_set_justify(rvn_widget_t* widget, int justify) {
	((rvn_wrap_box_t*)widget)->justify = justify;
	rvn_widget_invalidate_layout(widget);
}

int rvn_wrap_box_justify(const rvn_widget_t* widget) {
	return ((const rvn_wrap_box_t*)widget)->justify;
}

float rvn_wrap_box_line_spacing(const rvn_widget_t* widget) {
	return ((const rvn_wrap_box_t*)widget)->line_spacing;
}

RVAlign rvn_wrap_box_line_alignment(const rvn_widget_t* widget) {
	return rvn_wrap_box_align((const rvn_wrap_box_t*)widget);
}

void Rwrap_box_set_line_spacing(Rid id, float spacing) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_WRAP_BOX);
	((rvn_wrap_box_t*)widget)->line_spacing = spacing >= 0.0f ? spacing : -1.0f;
	rvn_widget_invalidate_layout(widget);
}

void Rwrap_box_set_line_alignment(Rid id, RVAlign align) {
	RVN_WIDGET_VOID(widget, id, R_WIDGET_WRAP_BOX);
	if (align < R_VALIGN_FILL || align > R_VALIGN_BOTTOM) {
		rvn_error(R_ERROR_INVALID_ENUM, R_SEVERITY_ERROR, "Rwrap_box_set_line_alignment: %d is not an RVAlign", (int)align);
		return;
	}
	((rvn_wrap_box_t*)widget)->line_alignment = align;
	rvn_widget_invalidate_layout(widget);
}
