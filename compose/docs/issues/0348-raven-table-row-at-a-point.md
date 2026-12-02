---
status: open
---

# Raven: table row at a point

Tell which row of a table is at a point, for its context menu and for drops on it. Spec: [11: change 26](../spec.md#11-required-raven-changes). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Lazy grids: LazyHorizontalGrid and animateItem](archive/0347-lazy-grids-lazyhorizontalgrid-and-animateitem.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `int Rtable_get_row_at(Rid table, float local_x, float local_y)` in `raven_controls.h`: the row under a point relative to the table (as drop callbacks give it), -1 over the header, the empty space or a scrollbar; in a virtual table too.
- [ ] A C test: rows at points scrolled and not, the header and the empty space, a virtual table.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 26 marked made.
