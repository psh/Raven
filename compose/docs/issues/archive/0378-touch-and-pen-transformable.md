---
status: closed
---

# Touch and pen: transformable

`Modifier.transformable` over Raven's gesture. Spec: [7: Touch and pen](../spec.md#touch-and-pen-phase-5) and section 12. Planned in [Touch and pen: transform gestures](archive/0369-touch-and-pen-transform-gestures.md).

**Depends on:** [Touch and pen: pointer types, pressure and test input](archive/0377-touch-and-pen-pointer-types-pressure-and-test-input.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Modifier.transformable(state, lockRotationOnZoomPan, enabled)`: a gesture callback taking Raven's gesture at `R_GESTURE_BEGIN`, its `scale_delta`, pan and `rotation_delta` given to the state with the centre as the centroid; Ctrl+scroll zooming (`2^(scrollDelta.y / 545)`).
- [x] Declining a gesture whose target is inside a nested Raven widget that zooms or pans by itself (MapView, NodeGraph, Timeline, Plot, PdfView, the lists, a scroll box), marked by compose-raven.
- [x] `rememberTransformableState`, `isTransformInProgress`, `transform { }`, `zoomBy`, `panBy`, `rotateBy`, `animateZoomBy`, `animatePanBy`, `animateRotateBy`, `stopTransformation`.
- [x] `performTrackpadInput { pinch(scale), rotate(degrees), pan(offset) }` over `Rwindow_inject_trackpad_gesture`.
- [x] Tests: a touch pinch and a trackpad pinch zooming a `transformable` Box, rotation, Ctrl+scroll, `lockRotationOnZoomPan`, a MapView inside a transformable keeping its own pinch.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`Modifier.transformable(state, lockRotationOnZoomPan, enabled)`** (`gestures/Transformable.kt`): a widget-attached element sets Raven's gesture callback on the widget and takes a pinch gesture at `R_GESTURE_BEGIN`, handing `scale_delta`, the pan and `rotation_delta` to the state; a pointer listener makes Ctrl with the wheel zoom (`2^(lines * 48 / 545)`). `lockRotationOnZoomPan` locks rotation for a gesture that zooms or pans first.
- **Declining**: a gesture whose target is inside a Raven widget that zooms or scrolls by itself (map, vector map, node graph, timeline, plot, PDF view, list, tree, tile view, table, scroll box, text editor) is left to it.
- **The state**: `TransformScope.transformBy`, `TransformableState` (`transform`, `isTransformInProgress`), `rememberTransformableState`, `zoomBy`, `panBy`, `rotateBy`, `animateZoomBy`, `animatePanBy`, `animateRotateBy` (following an `Animatable` frame by frame) and `stopTransformation`; priorities as `DraggableState`'s, a gesture at `UserInput` cancelling a running transformation.
- **`performTrackpadInput { pinch(scale), rotate(degrees), pan(offset) }`** (`TrackpadInjectionScope`) over `Rwindow_inject_trackpad_gesture`.
- **Tests**: `TransformableTest` (5): a touch pinch zooming, a trackpad pinch, turn and pan, `lockRotationOnZoomPan`, Ctrl with the wheel, a scroll box inside keeping its pinch and `zoomBy`/`panBy` in code; `MapViewTest.aMapInsideATransformableKeepsItsOwnPinch` in `compose-raven-map`. Every module's `macosArm64Test` passes.
