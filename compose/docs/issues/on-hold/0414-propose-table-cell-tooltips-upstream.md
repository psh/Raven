---
status: on-hold
---

# Propose table cell tooltips upstream

> **On hold (2026-12-03).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rtable_set_cell_tooltip_callback`, so a table's cell cut short can show its full value on hover. It doesn't mention compose-raven. Split out of [Raven: table cell tooltips](../archive/0413-raven-table-cell-tooltips.md), built in commit `94753c3` (spec section 11, change 39).

**Depends on:** [Raven: table cell tooltips](../archive/0413-raven-table-cell-tooltips.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_controls.h`, the calls in `src/widgets/table.c`, the C test, and the bindings regenerated against upstream's headers.
