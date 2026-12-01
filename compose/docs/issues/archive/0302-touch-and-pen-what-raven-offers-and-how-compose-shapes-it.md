---
status: closed
wayfinder: research
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Touch and pen: what Raven offers and how Compose shapes it

## Question

What `include/raven/raven_touch.h` offers (touches, pen pressure and tilt, gestures it recognises itself, per platform), and how Compose Multiplatform shapes touch and stylus input (`PointerType`, `PointerInputChange.pressure`, `detectTransformGestures`, `Modifier.transformable`), so the design of touch and pen can be ticketed. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

It also covers `detectDragGesturesAfterLongPress` (long press, then drag), which [Gestures and drag: drag and drop inside the app](0289-gestures-and-drag-drag-and-drop-inside-the-app.md) left to touch: with a mouse, transfers and reorders start on the slop. That includes whether a touch transfer starts after a long press, as on Android.

## Resolution

Researched on 2026-11-30. Findings: branch `research/touch-and-pen` (commit `95970020`, local and unpushed), file `compose/docs/research/touch-and-pen.md`.

- **Raven treats fingers and pens as a mouse by default.** A tap is a left click, and a finger resting 0.5 s is a right click (Raven's only long press). Past an 8-unit slop, a finger either pans what scrolls under it (with inertia) or becomes a held left button. A pen is a mouse with pressure, and its barrel button is the right button. `REvent` doesn't say whether a finger or a pen made it.
- **Raven also has typed callbacks per widget**, which bubble from the widget a finger came down on:
  - touch: finger id, phase, pressure, contact size, finger count;
  - pen: pressure curve and raw pressure, tilt x/y, rotation, eraser, two barrel buttons, hover;
  - gestures: pinch scale, rotation and pan, and trackpad swipe.

  A callback can take a finger, stroke or gesture only on its down (`R_TOUCH_DOWN`, `R_PEN_DOWN`, `R_GESTURE_BEGIN`). Raven decides at the down, and allows up to 10 fingers, each bound to the widget it came down on.
- **Raven's own pinch** zooms and pans its built-in widgets (MapView, NodeGraph, Timeline, the lists). Rotation is only reported. Nothing starts `Rdrag_begin` after a touch long press.
- **Platforms**:
  - Windows, X11 and Wayland: fingers, pen and trackpad gestures. Windows's trackpad has pinch scale only.
  - macOS: pen and trackpad, but no touch screen.
  - iOS and Android: everything arrives as a finger, with no pen events, no tilt and no trackpad gestures. Android doesn't check the tool type.
  - Web: fingers and pen, but no twist or gestures.
- **An apparent Raven bug**: on X11 and macOS the platform turns the pen into the mouse itself, so taking a stroke doesn't stop the mouse events there, against `raven_touch.h`'s documentation.
- **Compose**:
  - Pointers: every pointer arrives in one `PointerEvent.changes`, each with a `PointerId` and a `PointerType` (Touch, Mouse, Stylus, Eraser). Each is hit-tested once, at its first event, and gestures claim it late (after the slop).
  - Stylus: `PointerInputChange.pressure` exists, but tilt and orientation aren't exposed.
  - Transforms: `detectTransformGestures` and `transformable` use the touch slop. `transformable` also takes Ctrl+scroll and trackpad scale and pan events.
  - Long-press drag: `detectDragGesturesAfterLongPress` uses no slop after the long press, and its long press is cancelled by leaving the bounds or by consumption.
  - Drag and drop: `dragAndDropSource` starts on the slop with a mouse, and on a long press with touch or a stylus, on Android and on Skiko.
  - Desktop: Compose Desktop treats all input as a mouse, with no multi-touch.
  - Unverified: whether Compose on iOS reports Apple Pencil as `Stylus`.
- **Against [Gestures and drag: pointerInput and drag gestures](0288-gestures-and-drag-pointerinput-and-drag-gestures.md)**: that decision assumed one pointer, one capture per window, and a claim after the slop. Raven has several fingers, each bound at its down, and a finger nobody takes has already become a pan or a mouse before a Compose detector could claim it. The long press differs too: 400 ms there, against Raven's 0.5 s cancelled by the slop.
- **The design questions it leaves** became four decision tickets on the map, replacing the "touch and pen's design" fog: pointers from Raven's fingers, transform gestures, long press, and the pen.
