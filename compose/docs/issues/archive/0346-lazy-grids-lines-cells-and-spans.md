---
status: closed
---

# Lazy grids: lines, cells, arrangements and spans

`LazyVerticalGrid` over the lazy list window, by lines, with Compose's cells, arrangements and spans. Spec: [8: Lazy grids](../spec.md#lazy-grids-phase-5) and section 12. Planned in [Lists at scale, continued: lazy grids](archive/0295-lists-at-scale-continued-lazy-grids.md).

**Depends on:** [Pagers: lazy pages](archive/0345-pagers-lazy-pages.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `LazyVerticalGrid` as the lazy list window over lines, dropping UniformGrid: cells' widths from `GridCells`, a line as tall as its tallest item, heights cached by item key, the anchor found by item key, the near-range key map shared; `minCellSize` a minimum on each cell.
- [x] `GridCells.Adaptive(minSize)` and `GridCells.FixedSize(size)` beside `Fixed`; `horizontalArrangement` and `verticalArrangement` in place of `spacing`.
- [x] `span = { GridItemSpan(n) }` on `item` and `items`, with `maxLineSpan`; lines worked out in cached buckets when there are spans.
- [x] `contentType` on the grid's DSL, accepted and ignored.
- [x] `LazyGridState` and `rememberLazyGridState()`: `firstVisibleItemIndex` and its offset, `scrollToItem`, `animateScrollToItem`, `layoutInfo` with each item's row and column, `canScrollForward`/`canScrollBackward`, saving.
- [x] `samples/glass` moved to the arrangements, its tests passing.
- [x] Tests: 100,000 items with only nearby lines composed, `Adaptive` columns following the width, spans with a jump to a far item.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02 (`lazy/grid/LazyGrid.kt`), UniformGrid dropped.

- **`LazyVerticalGrid(columns, modifier, state, minCellSize, verticalArrangement, horizontalArrangement, content)`** is a `LazyColumn` of lines inside a Box that follows its width once a frame; each line is a Row of cells, keyed by its first item's key, so it shares the lists' window, near-range keys, sizes cached by key and anchor. A cell is a panel that stretches its item (`PanelLayout.Fill`, new, internal) to its width, at least `minCellSize`.
- **`GridCells.Fixed`, `Adaptive(minSize)` and `FixedSize(size)`**, worked out from the width and the horizontal gap (one column before the width is known); `spacing` is gone, replaced by the arrangements.
- **Spans**: `span` on `item` and `items` (and the list forms), with `LazyGridItemSpanScope.maxLineSpan` and `maxCurrentLineSpan`, `GridItemSpan(n)`; with spans the lines are worked out item by item once per set of items and column count (an `IntArray` of line starts), without them arithmetically. `contentType` accepted and ignored.
- **`LazyGridState`** and `rememberLazyGridState()`: `firstVisibleItemIndex` (its line's first item) and offset, `scrollToItem`, `animateScrollToItem`, `layoutInfo` (`LazyGridItemInfo` with row, column, offset and size, its line's height), `canScrollForward`/`Backward`, `Saver`.
- **`samples/glass`** moved to `Arrangement.spacedBy(16.dp)` both ways; its tests pass.
- **Tests**: `LazyGridTest` (3): 100,000 items composing a few lines, a jump to item 50,001 landing on its line with `layoutInfo` giving row and column; `Adaptive` columns at 400 and 600 dp; spans making header lines and a jump to a far item. `TabsAndGridsTest`'s minimum cell size passes. Every module's `macosArm64Test` passes.
