---
status: closed
---

# Raven: pointer data in REvent

Say which pointer made a mouse event, and carry a pen's or finger's pressure, tilt and rotation, so Compose's pointer types and pressure are real. Spec: [11: change 29](../spec.md#11-required-raven-changes). Planned in [Touch and pen: pointers from Raven's fingers](archive/0368-touch-and-pen-pointers-from-ravens-fingers.md) and [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md).

**Depends on:** [samples/notes: localised, right to left, and staggered](archive/0367-samples-notes-localised-right-to-left-and-staggered.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `REvent.pointer_type` (`R_POINTER_MOUSE`, `R_POINTER_TOUCH`, `R_POINTER_PEN`, `R_POINTER_ERASER`), `REvent.pressure` (0 to 1 for a pen or a finger, 1 for a mouse), and `REvent.tilt_x`, `tilt_y` (degrees) and `rotation` (0 for anything but a pen), in `raven_window.h`, set on every mouse event, the ones Raven emulates from fingers and pens included.
- [x] A C test: a mouse event, a finger's tap and drag, and a pen's stroke (pressure, tilt) and eraser, each with its type and data, through `Rwindow_inject_*`.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 29 marked made.

## Resolution

Built on 2026-12-02, in commit `e4121bb`: `RPointerType` (`R_POINTER_MOUSE` = 0, so a zeroed `REvent` is a mouse's, then `R_POINTER_TOUCH` = 0x0C90, `_PEN`, `_ERASER`) and `REvent.pointer_type`, `pressure`, `tilt_x`, `tilt_y`, `rotation` in `raven_window.h`. The window keeps what drives the mouse now (`rvn_window_set_pointer`): a finger sets it as it is handled (`rvn_touch_finger`, its pressure or 1), a pen once its pressure is known (`rvn_pen`, the eraser as `R_POINTER_ERASER`, no pressure while hovering), and a real mouse event, from the platform or injected, sets it back to the mouse; `rvn_window_event` copies it into every event. A platform that makes the pen a mouse itself (`native_mouse`) reports those events as the mouse's. `test_pointer_data` in `tests/test_touch.c`. All 108 C tests pass; bindings regenerated; the reference gains the fields and the enum; compose-raven builds and passes on the new struct. A shadowing variable of the table's column resize (0350) is renamed in the same commit. Spec section 11's change 29 marked made. Upstream proposal: [Propose pointer data in REvent upstream](../on-hold/0374-propose-pointer-data-in-revent-upstream.md), on hold.
