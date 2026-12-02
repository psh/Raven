---
status: open
---

# samples/sketch

A new sample proving batch 16: a drawing canvas. Spec: [10: samples/sketch](../spec.md#samplessketch-phase-5). Planned in [Touch and pen: the pen](archive/0371-touch-and-pen-the-pen.md).

**Depends on:** [Touch and pen: long press and long-press drags](archive/0379-touch-and-pen-long-press-and-long-press-drags.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `samples/sketch`: strokes drawn by a pen, their width following its pressure and their shade its tilt (`penTilt`); the eraser erasing; a finger drawing too.
- [ ] The canvas `transformable`: pinch, trackpad pinch and Ctrl+scroll.
- [ ] A long press on a stroke opening a menu with "Delete".
- [ ] Headless tests driving it with `performPenInput`, `performTouchInput` and `performTrackpadInput`.
