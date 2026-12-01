---
status: open
wayfinder: grilling
parent: 0287
blocked_by: [0368]
assignee: null
---

# Touch and pen: long press

## Question

What a touch long press is in compose-raven. Raven's only long press is a right click after 0.5 s, cancelled by the slop, while [Gestures and drag: pointerInput and drag gestures](archive/0288-gestures-and-drag-pointerinput-and-drag-gestures.md) chose 400 ms for `detectTapGestures`' `onLongPress`. Decide whether it stays a right click (`ContextMenuArea`) or becomes Compose's `onLongPress` and `combinedClickable(onLongClick)`; whether `detectDragGesturesAfterLongPress` comes (its long press is cancelled by leaving the bounds, not the slop); and whether a touch transfer ([Gestures and drag: drag and drop inside the app](archive/0289-gestures-and-drag-drag-and-drop-inside-the-app.md)) starts after a long press, as Compose's `dragAndDropSource` does on Android and Skiko, given `Rdrag_begin` follows the mouse button. From [Touch and pen: what Raven offers and how Compose shapes it](archive/0302-touch-and-pen-what-raven-offers-and-how-compose-shapes-it.md) (findings on branch `research/touch-and-pen`, `compose/docs/research/touch-and-pen.md`).
