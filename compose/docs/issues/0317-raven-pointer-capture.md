---
status: open
---

# Raven: pointer capture

Make Raven's internal pointer capture public, so a compose-raven gesture can claim the pointer and keep a drag's moves and release once the pointer leaves its widget. Spec: [11: change 18](../spec.md#11-required-raven-changes). Planned in [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).

**Depends on:** [samples/blocks](archive/0286-samples-blocks.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Rwidget_capture_pointer(Rid widget)` and `Rwidget_release_pointer(Rid widget)` in `raven_widget.h`, over `rvn_widget_capture_mouse` and `rvn_widget_release_mouse`, documented: while a widget has captured the pointer, its moves and releases go only to it (not bubbling), as for Raven's own widgets; capture ends by itself when the last button is released, and when the window loses the keyboard or the widget is destroyed.
- [ ] A C test: a press on a widget whose event callback captures, a move outside it and the release still delivered to it; capture gone after the release; releasing early hands the moves back to the widget under the pointer.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 18 marked made.
