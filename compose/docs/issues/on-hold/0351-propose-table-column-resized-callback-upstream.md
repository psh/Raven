---
status: on-hold
---

# Propose the table column resized callback upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rtable_set_column_resized_callback`, so an application can keep the widths the user gives a table's columns, to save them. It doesn't mention compose-raven. Split out of [Raven: table column resized callback](../archive/0350-raven-table-column-resized-callback.md), built in commit `db5699b` (spec section 11, change 27).

**Depends on:** [Raven: table column resized callback](../archive/0350-raven-table-column-resized-callback.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_controls.h`, the call in `src/widgets/table.c`, the C test, and the bindings regenerated against upstream's headers.
