---
status: open
---

# Table: several rows, a context menu and column widths

Several rows selected, a context menu on rows, the row at a point, and the widths the user sets kept. Spec: [8: Table](../spec.md#table-phase-5) and section 12. Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Raven: table column resized callback](archive/0350-raven-table-column-resized-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Table(items, selection: Set<Int>, onSelectionChange: (Set<Int>) -> Unit, ...)` over Raven's multiple selection mode: Ctrl/Shift ranges and select all; controlled, a change the app doesn't take reverting.
- [ ] `Table(contextMenu: (rows: List<Int>) -> List<ContextMenuItem>)` over `Rtable_get_row_at` (change 26): a right-click on a row outside the selection selecting it first, the menu for the selection.
- [ ] `TableState.rowAt(position)`, for drop targets placed on a table.
- [ ] `TableState.columnWidths: List<Dp>`, observable and saveable, over the resized callback (change 27); `column(width)` the starting width.
- [ ] Tests: a range and a toggle selected, a refused selection reverting, a context menu on a row in and out of the selection, `rowAt`, widths saved and restored.
- [ ] The spec's sections checked against what was built; `api-coverage.md`'s Table row updated.
