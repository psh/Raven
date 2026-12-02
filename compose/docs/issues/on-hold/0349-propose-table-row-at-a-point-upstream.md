---
status: on-hold
---

# Propose the table row at a point upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rtable_get_row_at`, so an application can tell which row a right-click or a drop is over, as `Rtree_view_get_item_at` does for trees. It doesn't mention compose-raven. Split out of [Raven: table row at a point](../archive/0348-raven-table-row-at-a-point.md), built in commit `0414bc4` (spec section 11, change 26).

**Depends on:** [Raven: table row at a point](../archive/0348-raven-table-row-at-a-point.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declaration and documentation in `raven_controls.h`, the function in `src/widgets/table.c`, the C test, and the bindings regenerated against upstream's headers.
