---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0368]
assignee: Paul Hawke
---

# Touch and pen: transform gestures

## Question

Whether and how compose-raven offers `detectTransformGestures` and `Modifier.transformable` (pan, zoom, rotation, `panZoomLock`). Compute them from raw fingers as Compose does, or consume Raven's gesture events (pinch scale, rotation and pan), which also cover trackpads. Decide how they coexist with Raven's own pinch-zoom in MapView, NodeGraph, Timeline and the lists, how Ctrl+scroll and trackpad pinch on desktop reach `transformable`, and the platform gaps (Windows's trackpad has scale only; iOS and Android have no trackpad gestures). From [Touch and pen: what Raven offers and how Compose shapes it](0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`).

## Resolution

- **`Modifier.transformable(state, lockRotationOnZoomPan = false, enabled = true)` over Raven's gesture.** It sets a gesture callback (`Rwidget_set_gesture_callback`) on its widget, takes the gesture at `R_GESTURE_BEGIN`, and gives the state `scale_delta` as the zoom change, the pan, and `rotation_delta` as the rotation change, with the gesture's centre as the centroid. Raven makes that gesture in its core from two fingers on a touch screen, and from a trackpad pinch on macOS (with rotation), X11, Wayland and Windows (scale only). Like Compose's, it also zooms with Ctrl+scroll (`2^(scrollDelta.y / 545)`). `lockRotationOnZoomPan` is honoured in Kotlin.
- **No `detectTransformGestures`**: [Touch and pen: pointers from Raven's fingers](0368-touch-and-pen-pointers-from-ravens-fingers.md) gives `pointerInput` one pointer, so a detector reading several raw pointers can't work. It gets a port-gap row.
- **Coexisting with Raven's own zooming.** Raven offers a gesture to the callbacks from its target up before any built-in widget, so an ancestor's callback would beat a widget under it. `transformable` therefore declines a gesture whose target is inside a nested Raven widget that zooms or pans by itself (MapView, NodeGraph, Timeline, Plot, PdfView, the lists, a scroll box…). compose-raven marks those widget kinds. The inner widget keeps its own pinch, as Compose's innermost-first order would give.
- **State**: `rememberTransformableState { zoomChange, panChange, rotationChange -> }`, `isTransformInProgress`, `transform { }`, `zoomBy`, `panBy`, `rotateBy`, `animateZoomBy`, `animatePanBy`, `animateRotateBy` (on compose-raven's `Animatable` and specs), and `stopTransformation`.
- **Port gaps**: Windows trackpads give pinch scale only, with no rotation; the web, iOS and Android have no trackpad gestures (their touch pinch works where fingers arrive); a third finger is ignored; and a second finger does nothing once the first is already acting as a mouse. Raven decides all of these, and no Raven change is made.
- **Tests**: `performTouchInput { pinch(…) }` (two fingers through `Rwindow_inject_touch`) and a new `performTrackpadInput { pinch(scale), rotate(degrees), pan(offset) }` over `Rwindow_inject_trackpad_gesture`.
- **Proof**: headless tests covering a touch pinch and a trackpad pinch zooming a `transformable` Box, rotation reaching it, Ctrl+scroll, `lockRotationOnZoomPan`, and a MapView inside a transformable keeping its own pinch. Batch 16's sample or test app is chosen in [Touch and pen: the pen](../0371-touch-and-pen-the-pen.md).
