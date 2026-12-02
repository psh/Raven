---
status: open
---

# Lazy grids: lines, cells, arrangements and spans

`LazyVerticalGrid` over the lazy list window, by lines, with Compose's cells, arrangements and spans. Spec: [8: Lazy grids](../spec.md#lazy-grids-phase-5) and section 12. Planned in [Lists at scale, continued: lazy grids](archive/0295-lists-at-scale-continued-lazy-grids.md).

**Depends on:** [Pagers: lazy pages](archive/0345-pagers-lazy-pages.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `LazyVerticalGrid` as the lazy list window over lines, dropping UniformGrid: cells' widths from `GridCells`, a line as tall as its tallest item, heights cached by item key, the anchor found by item key, the near-range key map shared; `minCellSize` a minimum on each cell.
- [ ] `GridCells.Adaptive(minSize)` and `GridCells.FixedSize(size)` beside `Fixed`; `horizontalArrangement` and `verticalArrangement` in place of `spacing`.
- [ ] `span = { GridItemSpan(n) }` on `item` and `items`, with `maxLineSpan`; lines worked out in cached buckets when there are spans.
- [ ] `contentType` on the grid's DSL, accepted and ignored.
- [ ] `LazyGridState` and `rememberLazyGridState()`: `firstVisibleItemIndex` and its offset, `scrollToItem`, `animateScrollToItem`, `layoutInfo` with each item's row and column, `canScrollForward`/`canScrollBackward`, saving.
- [ ] `samples/glass` moved to the arrangements, its tests passing.
- [ ] Tests: 100,000 items with only nearby lines composed, `Adaptive` columns following the width, spans with a jump to a far item.
- [ ] The spec's sections checked against what was built.
