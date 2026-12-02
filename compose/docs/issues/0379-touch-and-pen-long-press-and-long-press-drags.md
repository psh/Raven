---
status: open
---

# Touch and pen: long press and long-press drags

A touch long press as Compose's, and drags after it. Spec: [7: Touch and pen](../spec.md#touch-and-pen-phase-5) and section 12. Planned in [Touch and pen: long press](archive/0370-touch-and-pen-long-press.md).

**Depends on:** [Touch and pen: transformable](archive/0378-touch-and-pen-transformable.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Raven's touch long press (a touch right click) given to `detectTapGestures` as `onLongPress` and `combinedClickable` as `onLongClick`; consumed, no context menu opens; unconsumed, `ContextMenuArea` opens as today.
- [ ] `detectDragGesturesAfterLongPress`: with a mouse, compose-raven's 400 ms timer, cancelled by leaving the bounds or consumption; with touch, `DRAG` mode on its widget (change 30) and a press with `long_press` starting the drag.
- [ ] `dragAndDropSource`, and TreeView's and TileView's `draggable`, setting `DRAG` mode, so a touch transfer starts after a long press while a swipe scrolls.
- [ ] Tests: `onLongClick` on touch, an unconsumed long press opening a context menu, a long-press drag with touch and with a mouse, a touch transfer from a `dragAndDropSource`, a TreeView item dragged by a long press while a swipe scrolls.
- [ ] The spec's sections checked against what was built.
