---
status: closed
---

# Raven: pointer capture

Make Raven's internal pointer capture public, so a compose-raven gesture can claim the pointer and keep a drag's moves and release once the pointer leaves its widget. Spec: [11: change 18](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).

**Depends on:** [samples/blocks](archive/0286-samples-blocks.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rwidget_capture_pointer(Rid widget)` and `Rwidget_release_pointer(Rid widget)` in `raven_widget.h`, over `rvn_widget_capture_mouse` and `rvn_widget_release_mouse`, documented: while a widget has captured the pointer, its moves and releases go only to it (not bubbling), as for Raven's own widgets; capture ends by itself when the last button is released, and when the window loses the keyboard or the widget is destroyed.
- [x] A C test: a press on a widget whose event callback captures, a move outside it and the release still delivered to it; capture gone after the release; releasing early hands the moves back to the widget under the pointer.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 18 marked made.

## Resolution

Built on 2026-12-01, in commit `378e8be`.

- **`raven_widget.h`** gains `Rwidget_capture_pointer`, `Rwidget_release_pointer` and, beyond the plan, `Rwidget_has_pointer_capture`, so a binding can tell whether its widget still holds the pointer (a drag and drop started, the window lost the keyboard). Their bodies are in `src/widget/widget.c`, over `rvn_widget_capture_mouse` and `rvn_widget_release_mouse`.
- **An early release brings the hover up to date**, as the last button's release already did, so the widget under the pointer is hovered at once. `rvn_window_refresh_hover` is no longer static for that.
- **Capture also ends when a drag and drop starts**, as it already did inside Raven; documented.
- **`test_pointer_capture`** in `tests/test_widgets.c` checks a press that captures, moves over another widget and outside the window's widgets, the release delivered and the capture gone after it; without a capture, moves going to the widget under the pointer and bubbling; an early release handing the moves back, another widget's release doing nothing; and destroying the widget ending its capture. All 108 C tests pass (`test_pdf` skipped without PDFium).
- **Bindings** regenerated (20 files), `bindgen.py --check` passing; **`docs/reference.html`** gains the three entries and their index links.
- **Spec** section 11's change 18 is marked made; `api-coverage.md`'s numbers are refreshed (1,729 declared). The upstream proposal is [Propose pointer capture upstream](../on-hold/0318-propose-pointer-capture-upstream.md), on hold, with its commit noted.
