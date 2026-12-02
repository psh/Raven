---
status: closed
---

# Raven: table column resized callback

Report a column resized by the user, so an app can keep a table's layout. Spec: [11: change 27](../spec.md#11-required-raven-changes). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Raven: table row at a point](archive/0348-raven-table-row-at-a-point.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rtable_set_column_resized_callback(Rid table, RTableColumnResizedCallback callback, void* user_data)` and `typedef void (*RTableColumnResizedCallback)(Rid table, int column, float width, void* user_data)`: called as the user drags a column's edge, not for `Rtable_set_column_width`.
- [x] A C test: a drag on a header's edge reported with the new width, the application's own width not reported.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 27 marked made.

## Resolution

Built on 2026-12-02, in commit `db5699b`: `RTableColumnResizedCallback` and `Rtable_set_column_resized_callback` in `raven_controls.h`; the table calls it from the drag of a column's edge when the width changes (a column that filled the table counts as changed), not from `Rtable_set_column_width`. `test_column_resized` in `tests/test_table_features.c`. All 108 C tests pass; bindings regenerated; the reference gains the entries. Spec section 11's change 27 marked made; `api-coverage.md` refreshed (1,740 declared). Upstream proposal: [Propose table column resized callback upstream](../on-hold/0351-propose-table-column-resized-callback-upstream.md), on hold.
