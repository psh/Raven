---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Lists at scale, continued: Table extras

## Question

Which Table extras to design, over [Lists at scale: Table](0235-lists-at-scale-table.md): composable cells (a table over the lazy lists rather than Raven's Table), several rows selected, a context menu on a row, and widths the app controls (a Raven change to report a resize). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **Composable cells: out of scope.** A table whose cells are composables is a different widget, which an app builds from a `LazyColumn` of `Row`s under a header (`stickyHeader`, from [Lists at scale, continued: lazy list extras](0293-lists-at-scale-continued-lazy-list-extras.md)). `Table` stays Raven's fast text grid, and the spec says how to build the other. Compose has no table, so there is no port gap.
- **Multiple selection**: `Table(items, selection: Set<Int>, onSelectionChange: (Set<Int>) -> Unit, ...)`, an overload over Raven's multiple selection mode (`Rtable_set_selection_mode`), with Ctrl/Shift ranges and select all. It is controlled, as single selection is: a change the app doesn't take reverts. The indices are indices of `items`.
- **Fork change: the row at a point.** `Rtable_get_row_at(Rid table, float local_x, float local_y)`, -1 for none, as `Rtree_view_get_item_at` is for trees. Over it:
  - `Table(contextMenu: (rows: List<Int>) -> List<ContextMenuItem>)`: a right-click on a row outside the selection selects that row first, as native tables do, and the menu is for the selection;
  - `TableState.rowAt(position)`, so a table can be a drop target, as trees and tiles are from [Gestures and drag: drag and drop inside the app](0289-gestures-and-drag-drag-and-drop-inside-the-app.md).
- **Fork change: a column resized.** `Rtable_set_column_resized_callback(Rid table, RTableColumnResizedCallback callback, void* user_data)`, `typedef void (*RTableColumnResizedCallback)(Rid table, int column, float width, void* user_data)`, called when the user drags a column's edge. `TableState.columnWidths: List<Dp>` is observable and saveable, so a layout the user made comes back. `column(width = ...)` stays the starting width.
- **Editing, kinds and frozen columns**, over what Raven has:
  - `column(editable = false, kind = TableColumnKind.Text | Check | Progress)` (`Rtable_set_column_editable`, `Rtable_set_column_kind`);
  - `Table(onCellEdit: (row, column, text) -> Boolean)` over the cell edited callback: false refuses, and the editor stays open on the text after Enter or Tab, as Raven does. The table is virtual, so the app keeps the text in its own data. A user's toggle of a check box arrives as "1" or "0";
  - `Table(frozenColumns = 0)` (`Rtable_set_frozen_columns`);
  - `TableState.editCell(row, column)` (`Rtable_edit_cell`).

  The XML translator maps `Editable`, `Kind`, `FrozenColumns` and a multiple `SelectionMode` instead of warning about them.
- **Spec**: Table's "Not yet" line goes.
- **Batch 13's proof**: the **Tasks panel** of upstream's `examples/workspace` (added on 2026-11-18, after the Kotlin port of 2026-11-14) is ported into `samples/workspace`. It exercises multiple selection, editing, the Done check and Progress columns, frozen columns, grid lines and stripes, and an "Assign to…" context menu over the selected tasks. The rest of batch 13 is proved by the headless tests its decisions named, and `samples/glass` covers the grid.
