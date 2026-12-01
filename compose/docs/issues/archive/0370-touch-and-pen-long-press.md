---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0368]
assignee: Paul Hawke
---

# Touch and pen: long press

## Question

What a touch long press is in compose-raven. Raven's only long press is a right click after 0.5 s, cancelled by the slop, while [Gestures and drag: pointerInput and drag gestures](0288-gestures-and-drag-pointerinput-and-drag-gestures.md) chose 400 ms for `detectTapGestures`' `onLongPress`. Decide whether it stays a right click (`ContextMenuArea`) or becomes Compose's `onLongPress` and `combinedClickable(onLongClick)`; whether `detectDragGesturesAfterLongPress` comes (its long press is cancelled by leaving the bounds, not the slop); and whether a touch transfer ([Gestures and drag: drag and drop inside the app](0289-gestures-and-drag-drag-and-drop-inside-the-app.md)) starts after a long press, as Compose's `dragAndDropSource` does on Android and Skiko, given `Rdrag_begin` follows the mouse button. From [Touch and pen: what Raven offers and how Compose shapes it](0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`).

## Resolution

- **A touch long press is `onLongPress`.** Raven's only long press is a timer on the first finger: at 0.5 s it emits a right press and release where the finger rests (cancelled by the slop, a second finger or a lift). Touch rides on Raven's mouse emulation ([Touch and pen: pointers from Raven's fingers](0368-touch-and-pen-pointers-from-ravens-fingers.md)), so that click arrives with `type == Touch`. compose-raven gives it to `detectTapGestures` as `onLongPress`, and to `combinedClickable` as `onLongClick`. If something consumes it, no context menu opens. If nothing does, it stays a right click and `ContextMenuArea` opens, as today. Port gap: the touch long press is Raven's 0.5 s, not compose-raven's 400 ms for the mouse.
- **Fork change: a long press that drags.** `Rwidget_set_touch_long_press(Rid widget, RTouchLongPress mode)`, with `R_TOUCH_LONG_PRESS_CLICK` (the default, today's right click) and `R_TOUCH_LONG_PRESS_DRAG`. In `DRAG` mode, the long press becomes a held left button where the finger rests, its press marked by `REvent.long_press = R_TRUE`, and the finger then moves as a mouse with no further slop. Today the finger is finished once its long press fires. A quick swipe still scrolls and a tap still clicks, and because the left button is held, Raven's own `Rdrag_begin` works. It has a C test.
- **`detectDragGesturesAfterLongPress(onDragStart, onDragEnd, onDragCancel, onDrag)`**: with a mouse, compose-raven's own 400 ms timer, cancelled by leaving the bounds or by consumption, as in Compose. With touch, it sets `DRAG` mode on its widget, and a press with `long_press` starts the drag at once.
- **Touch transfers start on a long press**, as Compose's `dragAndDropSource` does on Android and Skiko:
  - `dragAndDropSource` sets `DRAG` mode on its widget, so on touch a transfer starts after a long press. With a mouse, the slop rule of [Gestures and drag: drag and drop inside the app](0289-gestures-and-drag-drag-and-drop-inside-the-app.md) stands;
  - TreeView's and TileView's `draggable = true` set `DRAG` mode, so their items are dragged by a long press while a swipe still scrolls;
  - Raven's text drag ([Raven: text widgets drag and drop text](../0323-raven-text-widgets-drag-and-drop-text.md)) follows the same rule: a finger long-pressing inside the selection drags it. That ticket gains the deliverable.
- **Tests**: `performTouchInput { longClick() }` and a new `longPressAndDrag(to)` (a down, `Rwindow_advance_touch` past 0.5 s, then moves).
- **Proof**: headless tests covering `onLongClick` on touch, an unconsumed long press opening a context menu, `detectDragGesturesAfterLongPress` with touch and with a mouse, a touch transfer from a `dragAndDropSource`, a TreeView item dragged by a long press while a swipe scrolls, and the fork change's C test. Batch 16's sample or test app is chosen in [Touch and pen: the pen](../0371-touch-and-pen-the-pen.md).
