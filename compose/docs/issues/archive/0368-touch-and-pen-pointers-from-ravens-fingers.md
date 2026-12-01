---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Touch and pen: pointers from Raven's fingers

## Question

How touch reaches Compose's `pointerInput`, given [Touch and pen: what Raven offers and how Compose shapes it](0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`). Either ride on Raven's mouse emulation, which gives one pointer and no `PointerType`, or use Raven's typed touch callbacks, which give several fingers with ids, each bound to the widget it came down on and taken only at its down. If the callbacks, decide what claiming a finger *after* the slop needs (a Raven change, since a finger nobody takes has already become a pan or a mouse). Also decide how [Gestures and drag: pointerInput and drag gestures](0288-gestures-and-drag-pointerinput-and-drag-gestures.md)'s single capture per window, consumption across nodes and `PointerInputChange` (`id`, `type` Touch/Stylus/Eraser, `pressure`) grow to several pointers, how Raven's built-in scrolling under a finger meets Compose's scrollables, the test injection (`performTouchInput` over `Rwindow_inject_touch`), and whether touch is proved by headless tests only, since no desktop runner has a touch screen.

## Resolution

- **Touch rides on Raven's mouse emulation.** One finger goes through Raven's state machine, and `pointerInput` sees what it becomes:
  - a tap is a press and a release at lift;
  - a drag past the slop, where nothing under the finger scrolls, is a press at the down point and then moves;
  - a long press stays Raven's right click (0.5 s) until [Touch and pen: long press](../0370-touch-and-pen-long-press.md) decides otherwise.

  Scrolling under a finger stays Raven's own panning, with inertia, which every scroll box and list already does. `PointerEvent.changes` keeps one entry, as [Gestures and drag: pointerInput and drag gestures](0288-gestures-and-drag-pointerinput-and-drag-gestures.md) decided, and multi-finger input reaches Compose only as transform gestures ([Touch and pen: transform gestures](../0369-touch-and-pen-transform-gestures.md)). Raven's raw touch callbacks aren't used. They would need a Raven change to claim a finger after its down, and compose-raven would have to rebuild taps, clicks and scrolling for touch. Port gap: no gestures built from several raw pointers (two-finger drawing, say).
- **Fork change: the pointer type.** `REvent.pointer_type` (`R_POINTER_MOUSE`, `R_POINTER_TOUCH`, `R_POINTER_PEN`), set on every mouse event, emulated ones included. `PointerInputChange.type` becomes `Touch` for a finger and `Stylus` for a pen (`Eraser` is for [Touch and pen: the pen](../0371-touch-and-pen-the-pen.md) to decide), honestly and per event, rather than guessed from the window-wide `Rwindow_is_touch_active`. It has a C test.
- **Raven's timing is kept**, each with a port-gap row:
  - a tap's press reaches Compose at lift, since Raven waits to see whether the finger will scroll, so `onPress` feedback on touch comes late;
  - inside a scrollable, a finger dragging along its axis scrolls it rather than starting a child's drag gesture (starting a drag on touch in a list is [Touch and pen: long press](../0370-touch-and-pen-long-press.md)'s ground);
  - `LocalViewConfiguration.touchSlop` follows Raven's 8 units for touch.
- **Tests**: `performTouchInput { down(position), moveTo(position), moveBy(delta), up(), click(), swipe(start, end, durationMillis), longClick(), pinch(…) }` in `compose-raven-test`, over `Rwindow_inject_touch`, with `Rwindow_advance_touch` firing a due long press. It uses one finger, plus a two-finger `pinch` for the transform gestures.
- **Proof**: headless tests, as no desktop runner has a touch screen: a tap on a `clickable`, a drag on a `draggable` outside any scroll, a swipe scrolling a `LazyColumn` instead of starting a child's drag, `PointerInputChange.type == Touch`, and the fork change's C test. Batch 16's sample or test app is chosen in [Touch and pen: the pen](../0371-touch-and-pen-the-pen.md), its last decision ticket.
