---
status: open
---

# Touch and pen: pointer types, pressure and test input

Fingers and pens in `pointerInput`, with their types and pressure, and the test input that drives them. Spec: [7: Touch and pen](../spec.md#touch-and-pen-phase-5) and section 12. Planned in [Touch and pen: pointers from Raven's fingers](archive/0368-touch-and-pen-pointers-from-ravens-fingers.md) and [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md).

**Depends on:** [Raven: a touch long press that drags](archive/0375-raven-a-touch-long-press-that-drags.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `PointerInputChange.type` from `REvent.pointer_type` (`Mouse`, `Touch`, `Stylus`, `Eraser`) and `pressure` from `REvent.pressure` (change 29); the pen's hover as Move with `pressed = false`; its second barrel button as `PointerButton.Tertiary`.
- [ ] The compose-raven extras `PointerInputChange.penTilt: Offset?` and `penRotation: Float?`, null for anything but a pen.
- [ ] `LocalViewConfiguration.touchSlop` following Raven's 8 units for touch; Raven's timing kept (a tap's press at lift, a drag along a scrollable's axis scrolling it).
- [ ] `performTouchInput { down, moveTo, moveBy, up, click, swipe, longClick, longPressAndDrag, pinch }` over `Rwindow_inject_touch` and `Rwindow_advance_touch`; `performPenInput { down(position, pressure, tilt), moveTo, up, hover, eraser }` over `Rwindow_inject_pen`.
- [ ] Tests: a tap on a `clickable`, a drag on a `draggable` outside any scroll, a swipe scrolling a `LazyColumn` instead of a child's drag, `type == Touch`, a pen stroke with pressure and tilt, the eraser.
- [ ] The spec's sections checked against what was built.
