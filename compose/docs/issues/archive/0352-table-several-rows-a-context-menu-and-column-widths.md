---
status: closed
---

# Table: several rows, a context menu and column widths

Several rows selected, a context menu on rows, the row at a point, and the widths the user sets kept. Spec: [8: Table](../spec.md#table-phase-5) and section 12. Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Raven: table column resized callback](archive/0350-raven-table-column-resized-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Table(items, selection: Set<Int>, onSelectionChange: (Set<Int>) -> Unit, ...)` over Raven's multiple selection mode: Ctrl/Shift ranges and select all; controlled, a change the app doesn't take reverting.
- [x] `Table(contextMenu: (rows: List<Int>) -> List<ContextMenuItem>)` over `Rtable_get_row_at` (change 26): a right-click on a row outside the selection selecting it first, the menu for the selection.
- [x] `TableState.rowAt(position)`, for drop targets placed on a table.
- [x] `TableState.columnWidths: List<Dp>`, observable and saveable, over the resized callback (change 27); `column(width)` the starting width.
- [x] Tests: a range and a toggle selected, a refused selection reverting, a context menu on a row in and out of the selection, `rowAt`, widths saved and restored.
- [x] The spec's sections checked against what was built; `api-coverage.md`'s Table row updated.

## Resolution

Built on 2026-12-02.

- **Several rows**: `Table(items, selection: Set<Int>, onSelectionChange, ...)` over Raven's multiple selection mode, its own widget kind since Raven has one selection callback; the selection is read by ranges (`tableSelection`) and written back as a controlled value (`TableSelection`, `TableSelectionSetChanged` in `Binding.kt`), so a change the app doesn't take reverts.
- **Context menu**: `contextMenu: ((rows: List<Int>) -> List<ContextMenuItem>)?` on both `Table`s, opened on the secondary button's release through a pointer listener: a row in the selection gets the selection's menu, a row outside it is selected first, the header or empty space gives an empty list.
- **`TableState.rowAt(position)`** over `Rtable_get_row_at`, null for none.
- **`TableState.columnWidths`**, observable, set from the resized callback (`TableColumnResized`) with every column's width, applied over `column(width)` while the number of columns matches, saved by `rememberTableState()` (`TableState.Saver`).
- **Tests**: `TableExtrasTest` (4): a Shift range and a Ctrl toggle, a refused selection reverting, the app's own selection applied; a context menu on a row in and out of the selection, an item chosen; `rowAt` on a row, the header and the empty space; widths dragged, saved and restored onto a new table. Every module's `macosArm64Test` passes. Spec Table section gains an As built note; `api-coverage.md`'s Table row and numbers updated.
