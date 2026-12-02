---
status: closed
---

# Table: editing, column kinds and frozen columns

Cells edited in place, check and progress columns, and frozen columns, over what Raven's Table has. Spec: [8: Table](../spec.md#table-phase-5). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Table: several rows, a context menu and column widths](archive/0352-table-several-rows-a-context-menu-and-column-widths.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `column(editable = false, kind = TableColumnKind.Text | Check | Progress)` (`Rtable_set_column_editable`, `Rtable_set_column_kind`).
- [x] `Table(onCellEdit: (row, column, text) -> Boolean)` over the cell edited callback: false keeping the editor open after Enter or Tab; a check box toggled arriving as "1" or "0".
- [x] `Table(frozenColumns = 0)` (`Rtable_set_frozen_columns`) and `TableState.editCell(row, column)` (`Rtable_edit_cell`).
- [x] The XML translator mapping `Editable`, `Kind`, `FrozenColumns` and a multiple `SelectionMode` in place of its warnings.
- [x] Tests: an edit kept and one refused, a check toggled, a progress column drawn from "45%", frozen columns, `editCell`, and the translator's output.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`column(editable, kind)`** with `TableColumnKind.Text | Check | Progress`, applied by the column mirror (the kind before `editable`, as a check column is made editable by Raven).
- **`onCellEdit: ((row, column, text) -> Boolean)?`** on both `Table`s over the cell edited callback (`TableCellEdited` in `Binding.kt`, returning the handler's answer; taken without a handler); **`frozenColumns`**; **`TableState.editCell(row, column)`**, false for a cell out of range.
- **The XML translator** maps `Editable`, `Kind` (a check column editable unless `Editable="false"`), `FrozenColumns` and `SelectionMode="Multiple"`/`MultiSelect` (a set as the state); editable tables keep their rows in a `mutableStateListOf` updated by an `onCellEdit`; only `SelectionMode="None"` stays a warning.
- **Tests**: `TableEditingTest` (an edit kept, one refused keeping the editor open, a check toggled arriving as "1", the kinds and editable flags, frozen columns, `editCell` out of range); `TranslatorTest.aTableOfSeveralRowsEditedInPlace` and the updated `aTableWithColumnsAndStoredRows`. The progress column's drawing from "45%" is Raven's, tested in C; here its kind is checked. Every module's `macosArm64Test` passes.
