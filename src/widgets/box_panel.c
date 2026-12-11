/**
 * Raven - widgets/box_panel.c
 * VBox and HBox: children stacked along one axis (Slate SVerticalBox /
 * SHorizontalBox).
 *
 *   auto slot : takes the desired size of the child along the axis
 *   fill slot : shares the remaining space in proportion to its coefficient
 * Across the axis, every slot spans the whole panel and the child is placed
 * in it according to its alignment.
 */

#include "common.h"

static int rvn_box_is_vertical(const rvn_widget_t* widget) {
	return widget->cls->type == R_WIDGET_VBOX;
}

/* Size of a child along the axis, slot padding excluded, limited by the slot maximum. */
static float rvn_box_child_main(const rvn_widget_t* child, int vertical) {
	float size = vertical ? child->desired.y : child->desired.x;
	if (child->slot.max_size > 0.0f && size > child->slot.max_size) size = child->slot.max_size;
	return size;
}

static float rvn_box_padding_main(const rvn_widget_t* child, int vertical) {
	return vertical ? child->slot.padding.t + child->slot.padding.b : child->slot.padding.l + child->slot.padding.r;
}

/* A VBox or HBox: a spaced panel with a justify. */
typedef struct rvn_box_panel_t {
	rvn_widget_t base;
	float spacing;
	/** RJustify less R_JUSTIFY_START: 0, packed at the start. */
	int justify;
} rvn_box_panel_t;

static rvn_vec2_t rvn_box_measure(rvn_widget_t* widget) {
	rvn_box_panel_t* panel = (rvn_box_panel_t*)widget;
	int vertical = rvn_box_is_vertical(widget);
	float main = 0.0f, cross = 0.0f;
	uint32_t i, visible = 0;

	for (i = 0; i < widget->child_count; i++) {
		rvn_widget_t* child = widget->children[i];
		rvn_vec2_t size;
		if (rvn_widget_collapsed(child)) continue;
		size = rvn_widget_measure_slot(child);
		main += rvn_box_child_main(child, vertical) + rvn_box_padding_main(child, vertical);
		cross = rvn_maxf(cross, vertical ? size.x : size.y);
		visible++;
	}
	if (visible > 1) main += panel->spacing * (float)(visible - 1);
	return vertical ? rvn_vec2(cross, main) : rvn_vec2(main, cross);
}

/* A fraction of the panel along its axis, 0 for none. */
static float rvn_box_fraction_main(const rvn_widget_t* child, int vertical) {
	return child->slot.fraction[vertical ? 1 : 0];
}

/* The size of a child along the axis, slot padding excluded, once the fill slots share `remaining`. */
static float rvn_box_child_size(const rvn_widget_t* child, int vertical, float main_size, float remaining, float fill_total) {
	float size;
	if (rvn_box_fraction_main(child, vertical) > 0.0f) return rvn_box_fraction_main(child, vertical) * main_size;
	if (!child->slot.is_fill) return rvn_box_child_main(child, vertical);
	size = fill_total > 0.0f ? remaining * child->slot.fill / fill_total : 0.0f;
	if (child->slot.max_size > 0.0f && size > child->slot.max_size) size = child->slot.max_size;
	/* a loose fill takes no more than its child asks for, the rest going to the justify */
	if (child->slot.fill_loose) size = rvn_minf(size, vertical ? child->desired.y : child->desired.x);
	return size;
}

void rvn_justify(int justify, float room, uint32_t count, float* start, float* gap) {
	*start = 0.0f;
	*gap = 0.0f;
	if (room <= 0.0f || count == 0) return;
	switch (justify + R_JUSTIFY_START) {
		case R_JUSTIFY_CENTER: *start = room * 0.5f; break;
		case R_JUSTIFY_END: *start = room; break;
		case R_JUSTIFY_SPACE_BETWEEN: if (count > 1) *gap = room / (float)(count - 1); break;
		case R_JUSTIFY_SPACE_AROUND: *gap = room / (float)count; *start = *gap * 0.5f; break;
		case R_JUSTIFY_SPACE_EVENLY: *gap = room / (float)(count + 1); *start = *gap; break;
		default: break;
	}
}

static void rvn_box_arrange(rvn_widget_t* widget) {
	rvn_box_panel_t* panel = (rvn_box_panel_t*)widget;
	int vertical = rvn_box_is_vertical(widget);
	float main_size = vertical ? widget->rect.h : widget->rect.w;
	float cross_size = vertical ? widget->rect.w : widget->rect.h;
	float fixed = 0.0f, fill_total = 0.0f, remaining, used = 0.0f, position, gap;
	uint32_t i, visible = 0;

	/* first pass: space taken by the auto and fraction slots, the paddings and the gaps */
	for (i = 0; i < widget->child_count; i++) {
		rvn_widget_t* child = widget->children[i];
		if (rvn_widget_collapsed(child)) continue;
		fixed += rvn_box_padding_main(child, vertical);
		if (rvn_box_fraction_main(child, vertical) > 0.0f) fixed += rvn_box_fraction_main(child, vertical) * main_size;
		else if (child->slot.is_fill) fill_total += child->slot.fill;
		else fixed += rvn_box_child_main(child, vertical);
		visible++;
	}
	if (visible > 1) fixed += panel->spacing * (float)(visible - 1);
	remaining = rvn_maxf(0.0f, main_size - fixed);

	/* the room the children leave goes where the justify says (packed at the start, as always, by default) */
	if (panel->justify != 0) {
		for (i = 0; i < widget->child_count; i++) {
			rvn_widget_t* child = widget->children[i];
			if (rvn_widget_collapsed(child)) continue;
			used += rvn_box_child_size(child, vertical, main_size, remaining, fill_total) + rvn_box_padding_main(child, vertical);
		}
		if (visible > 1) used += panel->spacing * (float)(visible - 1);
		rvn_justify(panel->justify, main_size - used, visible, &position, &gap);
	} else {
		position = gap = 0.0f;
	}

	/* second pass: place the children */
	for (i = 0; i < widget->child_count; i++) {
		rvn_widget_t* child = widget->children[i];
		float size, padding;
		rvn_rect_t slot;
		if (rvn_widget_collapsed(child)) continue;
		padding = rvn_box_padding_main(child, vertical);
		size = rvn_box_child_size(child, vertical, main_size, remaining, fill_total);
		slot = vertical ? rvn_rect(0.0f, position, cross_size, size + padding)
			: rvn_rect(position, 0.0f, size + padding, cross_size);
		rvn_widget_arrange_slot(child, slot);
		position += size + padding + panel->spacing + gap;
	}
}

static const char* const rvn_justify_names[] = { "Start", "Center", "End", "SpaceBetween", "SpaceAround", "SpaceEvenly" };

int rvn_parse_justify(const char* value, int* justify) {
	int i;
	for (i = 0; i < 6; i++) {
		if (rvn_stricmp(value, rvn_justify_names[i]) == 0) {
			*justify = i;
			return R_TRUE;
		}
	}
	return R_FALSE;
}

const char* rvn_justify_name(int justify) {
	return justify >= 0 && justify < 6 ? rvn_justify_names[justify] : "Start";
}

int rvn_box_panel_justify(const rvn_widget_t* box) {
	return ((const rvn_box_panel_t*)box)->justify;
}

static int rvn_box_set_attribute(rvn_widget_t* widget, const char* name, const char* value) {
	rvn_box_panel_t* panel = (rvn_box_panel_t*)widget;
	if (RVN_ATTR("Spacing")) {
		if (!rvn_parse_float(value, &panel->spacing)) return R_FALSE;
		rvn_widget_invalidate_layout(widget);
		return R_TRUE;
	}
	if (RVN_ATTR("Justify")) {
		if (!rvn_parse_justify(value, &panel->justify)) return R_FALSE;
		rvn_widget_invalidate_layout(widget);
		return R_TRUE;
	}
	return R_FALSE;
}

const rvn_widget_class_t rvn_class_vbox = {
	.type = R_WIDGET_VBOX,
	.name = "VBox",
	.size = sizeof(rvn_box_panel_t),
	.flags = RVN_CF_NO_HIT,
	.measure = rvn_box_measure,
	.arrange = rvn_box_arrange,
	.set_attribute = rvn_box_set_attribute
};

const rvn_widget_class_t rvn_class_hbox = {
	.type = R_WIDGET_HBOX,
	.name = "HBox",
	.size = sizeof(rvn_box_panel_t),
	.flags = RVN_CF_NO_HIT,
	.measure = rvn_box_measure,
	.arrange = rvn_box_arrange,
	.set_attribute = rvn_box_set_attribute
};

/* ---------------------------------------------------------------------------
 *  Public API shared by the panels that have a spacing
 * ------------------------------------------------------------------------- */

float Rpanel_get_spacing(Rid id) {
	RVN_WIDGET(widget, id, 0, 0.0f);
	switch (widget->cls->type) {
		case R_WIDGET_VBOX:
		case R_WIDGET_HBOX:
		case R_WIDGET_WRAP_BOX:
		case R_WIDGET_GRID:
		case R_WIDGET_UNIFORM_GRID:
		case R_WIDGET_SCROLL_BOX:
			return ((rvn_spaced_panel_t*)widget)->spacing;
		default:
			return 0.0f;
	}
}

void Rpanel_set_spacing(Rid id, float spacing) {
	RVN_WIDGET_VOID(widget, id, 0);
	switch (widget->cls->type) {
		case R_WIDGET_VBOX:
		case R_WIDGET_HBOX:
		case R_WIDGET_WRAP_BOX:
		case R_WIDGET_GRID:
		case R_WIDGET_UNIFORM_GRID:
		case R_WIDGET_SCROLL_BOX:
			((rvn_spaced_panel_t*)widget)->spacing = spacing > 0.0f ? spacing : 0.0f;
			rvn_widget_invalidate_layout(widget);
			break;
		default:
			rvn_error(R_ERROR_INVALID_OPERATION, R_SEVERITY_ERROR, "Rpanel_set_spacing: a %s has no spacing", widget->cls->name);
			break;
	}
}

void Rpanel_set_justify(Rid id, RJustify justify) {
	RVN_WIDGET_VOID(widget, id, 0);
	if (justify < R_JUSTIFY_START || justify > R_JUSTIFY_SPACE_EVENLY) {
		rvn_error(R_ERROR_INVALID_ENUM, R_SEVERITY_ERROR, "Rpanel_set_justify: %d is not an RJustify", (int)justify);
		return;
	}
	switch (widget->cls->type) {
		case R_WIDGET_VBOX:
		case R_WIDGET_HBOX:
			((rvn_box_panel_t*)widget)->justify = (int)(justify - R_JUSTIFY_START);
			rvn_widget_invalidate_layout(widget);
			break;
		case R_WIDGET_WRAP_BOX:
			rvn_wrap_box_set_justify(widget, (int)(justify - R_JUSTIFY_START));
			break;
		case R_WIDGET_SCROLL_BOX:
			rvn_scroll_box_set_justify(widget, (int)(justify - R_JUSTIFY_START));
			break;
		default:
			rvn_error(R_ERROR_INVALID_OPERATION, R_SEVERITY_ERROR, "Rpanel_set_justify: a %s has no justify", widget->cls->name);
			break;
	}
}

RJustify Rpanel_get_justify(Rid id) {
	RVN_WIDGET(widget, id, 0, R_JUSTIFY_START);
	switch (widget->cls->type) {
		case R_WIDGET_VBOX:
		case R_WIDGET_HBOX:
			return (RJustify)(R_JUSTIFY_START + ((rvn_box_panel_t*)widget)->justify);
		case R_WIDGET_WRAP_BOX:
			return (RJustify)(R_JUSTIFY_START + rvn_wrap_box_justify(widget));
		case R_WIDGET_SCROLL_BOX:
			return (RJustify)(R_JUSTIFY_START + rvn_scroll_box_justify(widget));
		default:
			return R_JUSTIFY_START;
	}
}
