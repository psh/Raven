---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Gestures and drag: pointerInput and drag gestures

## Question

How compose-raven offers Compose's coroutine pointer input: `Modifier.pointerInput(key) { awaitPointerEventScope { } }`, `detectTapGestures` (long press, double tap), `detectDragGestures` and `Modifier.draggable`, beyond today's `onPointerEvent`. Which Raven events feed it (press, move, release, capture while dragging), how a gesture consumes events from the widgets under it, what of `PointerInputChange` is real (position, pressed, consumed, type), and the test app or sample that proves it. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **APIs**: `Modifier.pointerInput(keys) { awaitPointerEventScope { awaitPointerEvent(), awaitFirstDown() } }`, `detectTapGestures(onPress, onTap, onDoubleTap, onLongPress)`, `detectDragGestures` with its horizontal and vertical variants, `Modifier.draggable(state, orientation)` with `rememberDraggableState`, and `combinedClickable(onLongClick)`. Left out: `detectTransformGestures` (it waits on [Touch and pen](../0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md)), `detectDragGesturesAfterLongPress` (for [drag and drop inside the app](../0289-gestures-and-drag-drag-and-drop-inside-the-app.md) to decide), and the touch-slop helpers as public API.
- **One `PointerEvent`, in Compose's shape**: `changes`, `type`, `buttons`, `keyboardModifiers`, with Compose Desktop's `button` kept. Today's flat `PointerEvent` is reshaped, and `onPointerEvent`'s users (samples and tests) migrate in the same ticket. `PointerInputChange` has `id` (one pointer), `position`, `previousPosition`, `pressed`, `previousPressed`, `uptimeMillis`, `type` (`Mouse` until touch and pen), `isConsumed`, `consume()`, `positionChange()` and `scrollDelta`. `awaitPointerEvent` sees Press, Release, Move, Enter, Exit and Scroll, with hovering as Move with `pressed = false`.
- **Main pass only**: no `PointerEventPass` parameter, because Raven only bubbles events. It gets a port-gap row in section 12.
- **Dispatch**: `awaitPointerEvent` is resumed inside Raven's event callback, so a `consume()` reaches Raven's return value. `AwaitPointerEventScope` is restricted to awaiting events and `withTimeout`/`withTimeoutOrNull`. The block runs on `RavenDispatcher`, restarts when its keys change and is cancelled when its node leaves. `LocalViewConfiguration` holds a long press of 400 ms, the double-tap window from Raven's click timing, and a touch slop of 8 dp. Its timers follow `mainClock` in tests.
- **Claiming the pointer** (fork change): `Rwidget_capture_pointer(w)` and `Rwidget_release_pointer(w)` are made public over the internal capture, with capture still ending when the last button is released. A gesture claims the pointer only once it is sure: a drag past the slop, or a long press that fires. Until then, events bubble, so a child's tap and a parent's drag can compete as they do in Compose.
- **Consumption across nodes**: a consumed event keeps bubbling (compose-raven returns false to Raven) while an ancestor node has a pointer handler. It stops at Raven only when no ancestor would look at it. This keeps Compose's "consumed, still delivered" rule, as `awaitFirstDown(requireUnconsumed = false)` needs. Port gap: a gesture can't start on Raven's own interactive widgets (`Button`, `Slider`, `TextField`), whose classes consume the press and capture the pointer.
- **On one node**: every pointer handler (`pointerInput`, `onPointerEvent`, `clickable`…) sees the event, innermost (last in the chain) first, with one shared consumed flag and no early stop. Key handlers keep "the first to consume wins".
- **Cancelling**: when a gesture claims the pointer, the window's pointer dispatcher hands every other waiting gesture one final consumed event, so it cancels. An Exit cancels a tap that nobody has claimed, because its release will land elsewhere.
- **Buttons**: the built-in detectors, `draggable`, `clickable` and `combinedClickable` react to the primary button only, as on Compose Desktop. Every button reaches `awaitPointerEvent`. A right-click still opens `ContextMenuArea` on release.
- **`clickable` and `combinedClickable`** are rebuilt on `detectTapGestures`: they respect consumption, gain `onLongClick`, and a release outside the widget cancels the click. `onDoubleClick` keeps Raven's click count.
- **Proof**: headless tests, using a new `performMouseInput { moveTo, moveBy, press, release, click, doubleClick, longClick, scroll }` in `compose-raven-test` over `Rwindow_inject_mouse_*`, timed by `mainClock`. `performTouchInput` waits for touch and pen. Batch 11's sample is chosen in its last decision ticket, probably a sortable board that exercises all three of its patches.
- **Handed on**: dragging selected text, which a gesture can't do from outside a text field, goes to [drag and drop inside the app](../0289-gestures-and-drag-drag-and-drop-inside-the-app.md) as a Raven change to its text widgets.
