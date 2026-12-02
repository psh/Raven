---
status: open
---

# Lazy grids: LazyHorizontalGrid and animateItem

`LazyHorizontalGrid`, and `animateItem` in the grids. Spec: [8: Lazy grids](../spec.md#lazy-grids-phase-5). Planned in [Lists at scale, continued: lazy grids](archive/0295-lists-at-scale-continued-lazy-grids.md).

**Depends on:** [Lazy grids: lines, cells, arrangements and spans](archive/0346-lazy-grids-lines-cells-and-spans.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `LazyHorizontalGrid(rows: GridCells, ...)` over a `HorizontalScroll`, the axes swapped.
- [ ] `animateItem` in both grids, as in the lists.
- [ ] Tests: the horizontal grid scrolled and jumped, and an item moved between lines with `animateItem` partway through.
- [ ] The spec's sections checked against what was built.
