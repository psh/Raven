---
status: open
---

# samples/board

A new sample proving batch 11: a board of cards in columns. Spec: [10: samples/board](../spec.md#samplesboard-phase-5). Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Nested scroll: nestedScroll and the drawn scroll position](archive/0331-nested-scroll-nestedscroll-and-the-drawn-scroll-position.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `samples/board`: columns of cards, each column a `LazyColumn`; cards reordered within a column and moved between columns (`dragAndDropSource` and `dragAndDropTarget`, `DragContent.App` of the card's key).
- [ ] On a card: a tap selects it, a double tap opens it for editing, a long press opens its menu.
- [ ] Cards' text fields, with text dragged between them.
- [ ] A collapsing header over the board (`nestedScroll`, the header animating its own height towards what it took).
- [ ] A column resized by a dragged handle (`draggable`).
- [ ] Headless tests of the sample with `performMouseInput`.
- [ ] The spec's sections checked against what was built.
