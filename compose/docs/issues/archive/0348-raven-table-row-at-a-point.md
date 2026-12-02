---
status: closed
---

# Raven: table row at a point

Tell which row of a table is at a point, for its context menu and for drops on it. Spec: [11: change 26](../spec.md#11-required-raven-changes). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Lazy grids: LazyHorizontalGrid and animateItem](archive/0347-lazy-grids-lazyhorizontalgrid-and-animateitem.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `int Rtable_get_row_at(Rid table, float local_x, float local_y)` in `raven_controls.h`: the row under a point relative to the table (as drop callbacks give it), -1 over the header, the empty space or a scrollbar; in a virtual table too.
- [x] A C test: rows at points scrolled and not, the header and the empty space, a virtual table.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 26 marked made.

## Resolution

Built on 2026-12-02, in commit `0414bc4`: `Rtable_get_row_at(table, local_x, local_y)` in `raven_controls.h`, over the table's own `rvn_table_row_at` (its body leaves out the header and the scrollbars), laying the window out first if needed. `test_row_at` in `tests/test_table_features.c`: rows at points, the header and the empty space, a scrolled table, the scrollbar, a virtual table of 100,000 rows at its end. All 108 C tests pass; bindings regenerated; the reference gains the entry. Spec section 11's change 26 marked made; `api-coverage.md` refreshed (1,739 declared; 926 used, the UniformGrid calls gone with the lazy grid's rebuild). Upstream proposal: [Propose table row at a point upstream](../on-hold/0349-propose-table-row-at-a-point-upstream.md), on hold.
