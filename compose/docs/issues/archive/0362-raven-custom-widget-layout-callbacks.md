---
status: closed
---

# Raven: custom widget layout callbacks

Let a custom widget hold children and lay them out through the application, so compose-raven can offer Compose's `Layout`. Spec: [11: change 28](../spec.md#11-required-raven-changes). Planned in [Layout and direction: custom Layout](archive/0300-layout-and-direction-custom-layout.md).

**Depends on:** [samples/music: a Now playing window and list-detail](archive/0361-samples-music-now-playing-window-and-list-detail.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rcustom_set_layout_callbacks(Rid widget, RCustomMeasureCallback measure, RCustomArrangeCallback arrange, void* user_data)` in `raven_draw.h`, `typedef void (*RCustomMeasureCallback)(Rid widget, float* width, float* height, void* user_data)` and `typedef void (*RCustomArrangeCallback)(Rid widget, float width, float height, void* user_data)`: a custom widget with them holds children, measured and placed only by them.
- [x] `Rwidget_measure_child(Rid child, float* width, float* height)` (the desired size, the slot's padding included) and `Rwidget_arrange_child(Rid child, float x, float y, float width, float height)`, allowed only inside those callbacks (an error elsewhere); a right-to-left parent mirrors what is arranged, as any parent does.
- [x] A C test: children measured and placed by the callbacks, the desired size reported, a call outside the callbacks an error, the mirror under right-to-left.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 28 marked made.

## Resolution

Built on 2026-12-02, in commit `92e9779`: `RCustomMeasureCallback`, `RCustomArrangeCallback`, `Rcustom_set_layout_callbacks`, `Rwidget_measure_child` and `Rwidget_arrange_child` in `raven_draw.h` (`src/widgets/viewport.c`). The custom widget's class gains an arrange that runs the callback, or fills the widget with each child as before; the widget laying out now (and whether it arranges) is kept around the callbacks, so a child call is an error unless that widget is the child's parent. `Rwidget_arrange_child` places the slot's padding inside the rect given and goes through `rvn_widget_arrange`, which mirrors under right-to-left. `test_custom_layout` in `tests/test_layout.c`. All 108 C tests pass; bindings regenerated; the reference gains the entries. Spec section 11's change 28 marked made; `api-coverage.md` refreshed (1,743 declared). Upstream proposal: [Propose custom widget layout callbacks upstream](../on-hold/0363-propose-custom-widget-layout-callbacks-upstream.md), on hold.
