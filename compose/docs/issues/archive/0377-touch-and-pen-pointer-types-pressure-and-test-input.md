---
status: closed
---

# Touch and pen: pointer types, pressure and test input

Fingers and pens in `pointerInput`, with their types and pressure, and the test input that drives them. Spec: [7: Touch and pen](../spec.md#touch-and-pen-phase-5) and section 12. Planned in [Touch and pen: pointers from Raven's fingers](archive/0368-touch-and-pen-pointers-from-ravens-fingers.md) and [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md).

**Depends on:** [Raven: a touch long press that drags](archive/0375-raven-a-touch-long-press-that-drags.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `PointerInputChange.type` from `REvent.pointer_type` (`Mouse`, `Touch`, `Stylus`, `Eraser`) and `pressure` from `REvent.pressure` (change 29); the pen's hover as Move with `pressed = false`; its second barrel button as `PointerButton.Tertiary`.
- [x] The compose-raven extras `PointerInputChange.penTilt: Offset?` and `penRotation: Float?`, null for anything but a pen.
- [x] `LocalViewConfiguration.touchSlop` following Raven's 8 units for touch; Raven's timing kept (a tap's press at lift, a drag along a scrollable's axis scrolling it).
- [x] `performTouchInput { down, moveTo, moveBy, up, click, swipe, longClick, longPressAndDrag, pinch }` over `Rwindow_inject_touch` and `Rwindow_advance_touch`; `performPenInput { down(position, pressure, tilt), moveTo, up, hover, eraser }` over `Rwindow_inject_pen`.
- [x] Tests: a tap on a `clickable`, a drag on a `draggable` outside any scroll, a swipe scrolling a `LazyColumn` instead of a child's drag, `type == Touch`, a pen stroke with pressure and tilt, the eraser.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **The pointer's data**: the dispatcher reads `REvent.pointer_type` into `PointerInputChange.type` (`Mouse`, `Touch`, `Stylus`, `Eraser`) and `pressure`, and for a pen `penTilt` (`Offset` of `tilt_x`, `tilt_y`) and `penRotation`, null otherwise. A hovering pen is already a Move with `pressed = false`. The second barrel button becomes `PointerButton.Tertiary` through a small Raven change, its own commit `ddb9b51` (the emulated mouse presses its middle button for it; `test_pointer_data` checks it).
- **`touchSlop`** was already Raven's 8 units; Raven's timing is kept as it is.
- **Test input** (`compose-raven-test`, `TouchInjection.kt`): `performTouchInput { down, moveTo, moveBy, up, click, swipe, longClick, longPressAndDrag, pinch }` over `Rwindow_inject_touch`, time advancing Raven's touch clock (`Rwindow_advance_touch`) and the test's; `performPenInput { hover, down(position, pressure, tilt, barrelButton), moveTo, up, leave, eraser { }, stroke }` over `Rwindow_inject_pen`.
- **Tests**: `TouchInputTest` (4): a tap clicking a `clickable` with `type == Touch` and pressure 1; a swipe dragging a `draggable` outside any scroll; a swipe scrolling a `LazyColumn` while a row's drag detector never starts; a pen stroke with its pressure and tilt, `Stylus`, and the eraser's `Eraser`. Every module's `macosArm64Test` passes.
