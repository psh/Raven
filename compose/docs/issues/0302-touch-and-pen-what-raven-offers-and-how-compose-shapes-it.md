---
status: open
wayfinder: research
parent: 0287
blocked_by: []
assignee: null
---

# Touch and pen: what Raven offers and how Compose shapes it

## Question

What `include/raven/raven_touch.h` offers (touches, pen pressure and tilt, gestures it recognises itself, per platform), and how Compose Multiplatform shapes touch and stylus input (`PointerType`, `PointerInputChange.pressure`, `detectTransformGestures`, `Modifier.transformable`), so the design of touch and pen can be ticketed. From [compose-raven phase 5 spec](maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

It also covers `detectDragGesturesAfterLongPress` (long press, then drag), which [Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md) left to touch: with a mouse, transfers and reorders start on the slop. That includes whether a touch transfer starts after a long press, as on Android.
