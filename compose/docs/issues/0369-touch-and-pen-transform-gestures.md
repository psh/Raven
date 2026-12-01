---
status: open
wayfinder: grilling
parent: 0287
blocked_by: [0368]
assignee: null
---

# Touch and pen: transform gestures

## Question

Whether and how compose-raven offers `detectTransformGestures` and `Modifier.transformable` (pan, zoom, rotation, `panZoomLock`). Compute them from raw fingers as Compose does, or consume Raven's gesture events (pinch scale, rotation and pan), which also cover trackpads. Decide how they coexist with Raven's own pinch-zoom in MapView, NodeGraph, Timeline and the lists, how Ctrl+scroll and trackpad pinch on desktop reach `transformable`, and the platform gaps (Windows's trackpad has scale only; iOS and Android have no trackpad gestures). From [Touch and pen: what Raven offers and how Compose shapes it](archive/0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`).
