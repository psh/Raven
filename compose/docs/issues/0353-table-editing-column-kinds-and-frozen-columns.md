---
status: open
---

# Table: editing, column kinds and frozen columns

Cells edited in place, check and progress columns, and frozen columns, over what Raven's Table has. Spec: [8: Table](../spec.md#table-phase-5). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Table: several rows, a context menu and column widths](archive/0352-table-several-rows-a-context-menu-and-column-widths.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `column(editable = false, kind = TableColumnKind.Text | Check | Progress)` (`Rtable_set_column_editable`, `Rtable_set_column_kind`).
- [ ] `Table(onCellEdit: (row, column, text) -> Boolean)` over the cell edited callback: false keeping the editor open after Enter or Tab; a check box toggled arriving as "1" or "0".
- [ ] `Table(frozenColumns = 0)` (`Rtable_set_frozen_columns`) and `TableState.editCell(row, column)` (`Rtable_edit_cell`).
- [ ] The XML translator mapping `Editable`, `Kind`, `FrozenColumns` and a multiple `SelectionMode` in place of its warnings.
- [ ] Tests: an edit kept and one refused, a check toggled, a progress column drawn from "45%", frozen columns, `editCell`, and the translator's output.
- [ ] The spec's sections checked against what was built.
