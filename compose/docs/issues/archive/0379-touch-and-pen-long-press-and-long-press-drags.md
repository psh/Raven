---
status: closed
---

# Touch and pen: long press and long-press drags

A touch long press as Compose's, and drags after it. Spec: [7: Touch and pen](../spec.md#touch-and-pen-phase-5) and section 12. Planned in [Touch and pen: long press](archive/0370-touch-and-pen-long-press.md).

**Depends on:** [Touch and pen: transformable](archive/0378-touch-and-pen-transformable.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Raven's touch long press (a touch right click) given to `detectTapGestures` as `onLongPress` and `combinedClickable` as `onLongClick`; consumed, no context menu opens; unconsumed, `ContextMenuArea` opens as today.
- [x] `detectDragGesturesAfterLongPress`: with a mouse, compose-raven's 400 ms timer, cancelled by leaving the bounds or consumption; with touch, `DRAG` mode on its widget (change 30) and a press with `long_press` starting the drag.
- [x] `dragAndDropSource`, and TreeView's and TileView's `draggable`, setting `DRAG` mode, so a touch transfer starts after a long press while a swipe scrolls.
- [x] Tests: `onLongClick` on touch, an unconsumed long press opening a context menu, a long-press drag with touch and with a mouse, a touch transfer from a `dragAndDropSource`, a TreeView item dragged by a long press while a swipe scrolls.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **Touch long press as `onLongPress`/`onLongClick`**: the tap detector takes a Secondary press from a `Touch` pointer (Raven's long press, `CLICK` mode) as `onLongPress` when it has one, consumed until the release, so `ContextMenuArea` opens nothing; untaken, the right click opens the menu as before.
- **`detectDragGesturesAfterLongPress(onDragStart, onDragEnd, onDragCancel, onDrag)`**: sets `R_TOUCH_LONG_PRESS_DRAG` on its widget; a press carrying `REvent.long_press` (`PointerEvent.longPress`, internal) starts the drag at once, a finger's other presses don't; a mouse press waits out the long-press time (a move out, a release or a consumption cancels). The drag claims the pointer and follows it to the release.
- **Transfers and views**: `dragAndDropSource` sets `DRAG` and starts a finger's transfer only from its long press; draggable `TreeView`s and `TileView`s set `DRAG` (and `CLICK` back when not draggable).
- **`pointerInput` starts with its node**: a long press sends no event before it fires, so a block now starts when its session is made, not on its first event; a session replacing another (keys changed) still starts on its first event, after the old one's `finally` (whose cancellation goes through the dispatcher).
- **Tests**: `LongPressTest` (5): `onLongClick` on touch with no menu and a tap still clicking; an untaken long press opening the context menu; a long-press drag with a finger (and a swipe not dragging) and with a mouse (and a quick move not dragging); a finger's transfer from a `dragAndDropSource` after a long press, a swipe carrying nothing; a TreeView scrolled by a swipe and its item dragged to a target by a long press. Every module's `macosArm64Test` passes.
