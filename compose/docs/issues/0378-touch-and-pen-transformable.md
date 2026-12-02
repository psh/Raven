---
status: open
---

# Touch and pen: transformable

`Modifier.transformable` over Raven's gesture. Spec: [7: Touch and pen](../spec.md#touch-and-pen-phase-5) and section 12. Planned in [Touch and pen: transform gestures](archive/0369-touch-and-pen-transform-gestures.md).

**Depends on:** [Touch and pen: pointer types, pressure and test input](archive/0377-touch-and-pen-pointer-types-pressure-and-test-input.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Modifier.transformable(state, lockRotationOnZoomPan, enabled)`: a gesture callback taking Raven's gesture at `R_GESTURE_BEGIN`, its `scale_delta`, pan and `rotation_delta` given to the state with the centre as the centroid; Ctrl+scroll zooming (`2^(scrollDelta.y / 545)`).
- [ ] Declining a gesture whose target is inside a nested Raven widget that zooms or pans by itself (MapView, NodeGraph, Timeline, Plot, PdfView, the lists, a scroll box), marked by compose-raven.
- [ ] `rememberTransformableState`, `isTransformInProgress`, `transform { }`, `zoomBy`, `panBy`, `rotateBy`, `animateZoomBy`, `animatePanBy`, `animateRotateBy`, `stopTransformation`.
- [ ] `performTrackpadInput { pinch(scale), rotate(degrees), pan(offset) }` over `Rwindow_inject_trackpad_gesture`.
- [ ] Tests: a touch pinch and a trackpad pinch zooming a `transformable` Box, rotation, Ctrl+scroll, `lockRotationOnZoomPan`, a MapView inside a transformable keeping its own pinch.
- [ ] The spec's sections checked against what was built.
