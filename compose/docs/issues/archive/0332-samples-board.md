---
status: closed
---

# samples/board

A new sample proving batch 11: a board of cards in columns. Spec: [10: samples/board](../spec.md#samplesboard-phase-5). Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Nested scroll: nestedScroll and the drawn scroll position](archive/0331-nested-scroll-nestedscroll-and-the-drawn-scroll-position.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `samples/board`: columns of cards, each column a `LazyColumn`; cards reordered within a column and moved between columns (`dragAndDropSource` and `dragAndDropTarget`, `DragContent.App` of the card's key).
- [x] On a card: a tap selects it, a double tap opens it for editing, a long press opens its menu.
- [x] Cards' text fields, with text dragged between them.
- [x] A collapsing header over the board (`nestedScroll`, the header animating its own height towards what it took).
- [x] A column resized by a dragged handle (`draggable`).
- [x] Headless tests of the sample with `performMouseInput`.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-01: `compose/samples/board` (`Main.kt`, `BoardTest.kt`, `launch-board`), registered in `settings.gradle.kts` and listed in `compose/README.md`. Batch eleven is built.

- **The board**: three columns ("To do", "Doing", "Done") of cards, each a `LazyColumn` keyed by card id, with a handle after each. A card is a `dragAndDropSource` of `DragContent.App(id, "card")` and a `dragAndDropTarget` that puts the dragged card before it; the column is a target that puts it at its end.
- **On a card**: `detectTapGestures`: a tap selects it (its colour), a double tap renames it (a `TextField` for the title), a long press opens its `DropdownMenu` (Rename, Delete). Each card has a notes `TextField`, so text drags between cards through Raven's text widgets.
- **The header** is a `NestedScrollConnection` (`CollapsingHeader`): it gives up its 64 dp before a column scrolls down and takes it back with what is left at the top; the header animates its own height towards it (`animateFloatAsState`).
- **The handle** is `draggable(Orientation.Horizontal)`, the column's width kept between 160 and 420 dp.
- **Bugs found and fixed**: a `LazyColumn` whose app list lost an item (a card moved away) before the next frame had its state look up a key past the list's end: `LazyListItems` now keeps the keys it was made with. A drag that started on Raven's Exit (a narrow handle left by the first move) counted that move twice, once from the Exit and again as the claimed widget's move: the drag detector now measures each step from the last position it saw.
- **Tests**: `BoardTest` (6): a card moved within its column, a card moved to another column, a tap selecting / a double tap editing / a long press opening the menu and Delete, notes' text dragged between cards, the header collapsing on a scroll down and coming back, and a handle widening its column. Every module's `macosArm64Test` passes. Not yet run live on screen in this session.
