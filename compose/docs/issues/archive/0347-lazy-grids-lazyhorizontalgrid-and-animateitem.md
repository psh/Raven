---
status: closed
---

# Lazy grids: LazyHorizontalGrid and animateItem

`LazyHorizontalGrid`, and `animateItem` in the grids. Spec: [8: Lazy grids](../spec.md#lazy-grids-phase-5). Planned in [Lists at scale, continued: lazy grids](archive/0295-lists-at-scale-continued-lazy-grids.md).

**Depends on:** [Lazy grids: lines, cells, arrangements and spans](archive/0346-lazy-grids-lines-cells-and-spans.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `LazyHorizontalGrid(rows: GridCells, ...)` over a `HorizontalScroll`, the axes swapped.
- [x] `animateItem` in both grids, as in the lists.
- [x] Tests: the horizontal grid scrolled and jumped, and an item moved between lines with `animateItem` partway through.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`LazyHorizontalGrid(rows, modifier, state, minCellSize, horizontalArrangement, verticalArrangement, content)`**: both grids are one `LazyGrid` along an axis; the horizontal one is a `LazyRow` of Columns, its cells' heights from the rows and the measured height.
- **`animateItem` in grids** (`GridItemAnimation.kt`): `LazyGridItemScope.animateItem(fadeInSpec, placementSpec, fadeOutSpec)`; each cell reports its place in the scroll content (its rect in the scroll box plus the box's offset) once the frame is laid out (a follower's `settle`), and an item that moved glides back in both axes from where it was, to another line too (a cell gone is kept a composition, so the item coming back in the other line's new cell finds its old place); a key new in a composition with more items fades in. **A removed item goes at once in a grid**: ghosts would need the lists' movable content across lines; a section 12 row records it.
- **Tests**: `LazyGridMoreTest` (2): a horizontal grid of 3 rows laid out top to bottom, scrolled to its third line and jumped to item 2,000; an item moved from the first line's start to the second line's end partway through its glide. Every module's `macosArm64Test` passes.
