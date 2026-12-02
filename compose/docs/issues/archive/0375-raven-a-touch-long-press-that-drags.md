---
status: closed
---

# Raven: a touch long press that drags

Let a touch long press turn into a held left button the finger then drags, so long-press drags and touch transfers can start. Spec: [11: change 30](../spec.md#11-required-raven-changes). Planned in [Touch and pen: long press](archive/0370-touch-and-pen-long-press.md).

**Depends on:** [Raven: pointer data in REvent](archive/0373-raven-pointer-data-in-revent.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rwidget_set_touch_long_press(Rid widget, RTouchLongPress mode)` in `raven_touch.h`, with `R_TOUCH_LONG_PRESS_CLICK` (the default: the right click of today) and `R_TOUCH_LONG_PRESS_DRAG`: in `DRAG` mode, the long press becomes a left button held where the finger rests, its press marked by `REvent.long_press = R_TRUE`, the finger then moving as a mouse with no further slop. A swipe still scrolls and a tap still clicks.
- [x] `Rdrag_begin` working from that held button; TreeView's and TileView's own drags starting after a long press on a widget in `DRAG` mode.
- [x] Text fields and editors (`TextInput`, `TextEditor`) in `DRAG` mode by default: a finger long-pressing inside the selection drags it, as a mouse press inside it does (change 20); a swipe still scrolls and a tap still places the caret. Handed on from [Raven: text widgets drag and drop text](archive/0323-raven-text-widgets-drag-and-drop-text.md), which came before the mode existed.
- [x] A C test: the default right click, a long press then a drag in `DRAG` mode, a swipe scrolling, a tap clicking, `Rdrag_begin` from a long press (`Rwindow_advance_touch`).
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 30 marked made.

## Resolution

Built on 2026-12-02, in commit `ce2891d`: `RTouchLongPress` (`R_TOUCH_LONG_PRESS_CLICK` = 0x0CA0, `_DRAG`), `Rwidget_set_touch_long_press` and `Rwidget_get_touch_long_press` in `raven_touch.h`, `REvent.long_press` in `raven_window.h`. A widget's mode is the nearest set on it or a parent, else `DRAG` for a `TextInput` or `TextEditor`, else `CLICK`. In `DRAG` mode the long press (`rvn_touch_long_press`) turns the pending finger into the mouse: the left button down where it rests, marked `long_press` through the window's pointer state, then `RVN_TS_MOUSE`, whose moves pass with no slop; a swipe before it still pans, a tap still clicks. `Rdrag_begin` and a tree's own drag work from the held button. XML: `Touch.LongPressMode="Click|Drag"` (`Touch.LongPress` was already the window's delay). Tests in `tests/test_touch.c`: `test_long_press_drag`, `test_long_press_drag_swipe`, `test_long_press_drags_tree_items`. All 108 C tests pass; bindings regenerated; the reference gains the entries; compose-raven builds and passes on the changed `REvent`. Spec section 11's change 30 marked made. Upstream proposal: [Propose a touch long press that drags upstream](../on-hold/0376-propose-a-touch-long-press-that-drags-upstream.md), on hold.
