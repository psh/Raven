---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0293]
assignee: Paul Hawke
---

# Lists at scale, continued: lazy grids

## Question

Virtualising `LazyVerticalGrid`, adding `LazyHorizontalGrid`, and whether a grid scrolling both ways (spreadsheet style) belongs in phase 5; left alone by [Lists at scale: TileView](0216-lists-at-scale-tileview.md). How the grids share the lazy list window and the interval DSL decided by [Lists at scale, continued: lazy list extras](0293-lists-at-scale-continued-lazy-list-extras.md). The grid DSL takes no `contentType` yet, which the lists accept and ignore since [Lists at scale: layoutInfo and contentType](0234-lists-at-scale-layoutinfo-and-contenttype.md). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **A lazy list of lines**: `LazyVerticalGrid` drops Raven's UniformGrid and becomes the lazy list window over **lines** (a row of a vertical grid). Line *i* holds the items from its first index, laid out across it in cells whose widths come from `GridCells`. A line is as tall as its tallest item, as in Compose, rather than every cell taking the largest item's size. Item heights are cached by item key, and a line's height is the largest of its items'. Keeping the place across inserts finds the anchor item by its key and uses the line that holds it. The near-range key map and `animateItem` come from [Lists at scale, continued: lazy list extras](0293-lists-at-scale-continued-lazy-list-extras.md). `minCellSize` stays as a compose-raven extra: a minimum on each cell.
- **Cells and arrangements**: `GridCells.Fixed(count)`, `GridCells.Adaptive(minSize)` (as many columns as fit the viewport's width) and `GridCells.FixedSize(size)`. Compose's `horizontalArrangement` and `verticalArrangement` (with the `Arrangement.spacedBy` compose-raven has) replace `spacing`. `samples/glass`, the grid's one user, moves to them. Its photos are one size, so its look doesn't change.
- **Spans**: `span = { GridItemSpan(n) }` on `item` and `items`, with `maxLineSpan` for full-width headers. Without spans, an item's line is arithmetic. With them, lines are worked out from the start in cached buckets, as Compose does, so a jump lands on the right line. Keys are still asked for only near the view.
- **`LazyHorizontalGrid`**: the same with the axes swapped, its rows from `GridCells`, scrolling sideways over a `HorizontalScroll`.
- **State and extras**: `LazyGridState` and `rememberLazyGridState()`, with what `LazyListState` has: `firstVisibleItemIndex` and its offset, `scrollToItem`, `animateScrollToItem`, `layoutInfo` (each item with its row and column), `canScrollForward`/`canScrollBackward`, and saving. `contentType` is accepted and ignored, as in the lists. `animateItem` works in grids. There are no sticky headers in grids.
- **Out of scope**: a grid that scrolls both ways (spreadsheet style). `Table` covers tabular data and TileView covers huge collections, and no sample needs one. It is ruled out on the map.
- **Section 12**: the row "`LazyVerticalGrid` has `GridCells.Fixed` only and one spacing, and a `minCellSize`" goes, and `minCellSize` remains as a compose-raven extra.
- **Proof**: tests through `runRavenTest`: 100,000 items with only nearby lines composed, `Adaptive` columns following the width, spans with a jump to a far item, and the horizontal grid. `samples/glass`'s tests pass after its move to the arrangements. Batch 13's sample or test app is chosen in [Lists at scale, continued: Table extras](../0296-lists-at-scale-continued-table-extras.md).
- **Glossary**: **Line**.
