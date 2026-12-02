---
status: open
---

# Gestures: tap and drag detectors, draggable, and clickable on taps

The gesture detectors over `pointerInput`, and `clickable` rebuilt on them. Spec: [7: Gestures](../spec.md#gestures-phase-5) and section 12. Planned in [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md).

**Depends on:** [Gestures: pointerInput and PointerEvent in Compose's shape](archive/0319-gestures-pointerinput-and-pointerevent-in-composes-shape.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `detectTapGestures(onPress, onTap, onDoubleTap, onLongPress)`: primary button only; a long press claims the pointer; an Exit cancels a tap nobody has claimed.
- [ ] `detectDragGestures` and `detectHorizontalDragGestures` / `detectVerticalDragGestures`: a drag claims the pointer past the slop.
- [ ] `Modifier.draggable(state, orientation)` with `rememberDraggableState`.
- [ ] `clickable` and `combinedClickable(onClick, onDoubleClick, onLongClick)` rebuilt on `detectTapGestures`: consumption respected, a release outside the widget cancels, `onDoubleClick` from Raven's click count; their semantics kept.
- [ ] Headless tests with `performMouseInput`: tap, double tap, long press, a drag in each orientation, a child's tap against a parent's drag, a click cancelled outside, a long click; the existing `clickable` tests unchanged.
- [ ] The spec's sections checked against what was built; `api-coverage.md` updated.
