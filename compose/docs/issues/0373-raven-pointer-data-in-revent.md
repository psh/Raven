---
status: open
---

# Raven: pointer data in REvent

Say which pointer made a mouse event, and carry a pen's or finger's pressure, tilt and rotation, so Compose's pointer types and pressure are real. Spec: [11: change 29](../spec.md#11-required-raven-changes). Planned in [Touch and pen: pointers from Raven's fingers](archive/0368-touch-and-pen-pointers-from-ravens-fingers.md) and [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md).

**Depends on:** [samples/notes: localised, right to left, and staggered](archive/0367-samples-notes-localised-right-to-left-and-staggered.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `REvent.pointer_type` (`R_POINTER_MOUSE`, `R_POINTER_TOUCH`, `R_POINTER_PEN`, `R_POINTER_ERASER`), `REvent.pressure` (0 to 1 for a pen or a finger, 1 for a mouse), and `REvent.tilt_x`, `tilt_y` (degrees) and `rotation` (0 for anything but a pen), in `raven_window.h`, set on every mouse event, the ones Raven emulates from fingers and pens included.
- [ ] A C test: a mouse event, a finger's tap and drag, and a pen's stroke (pressure, tilt) and eraser, each with its type and data, through `Rwindow_inject_*`.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 29 marked made.
