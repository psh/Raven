---
status: closed
---

# Raven: table cell tooltips

Raven's Table has no tooltip for a cell: `raven_controls.h` has none for tables, lists or trees, so a cell cut short (a long text, a BLOB summarised) can't show its full value on hover. Found by [samples/sqlite-browser: build it](0412-samples-sqlite-browser-build-it.md), which shows the selected row's values beneath its table instead. Spec: [11: change 39](../../spec.md#11-required-raven-changes), [8: Table](../../spec.md#8-component-vocabulary).

## Deliverables

- [x] A Raven change: a tooltip callback for table cells (`Rtable_set_cell_tooltip_callback(table, callback, user_data)`, the row and column hovered, the text returned or NULL for none), shown with Raven's own tooltip delay and look, with a C test; whether lists and trees take the same is decided with it.
- [x] compose-raven: `Table(…, cellTooltip: ((row: Int, column: Int) -> String?)? = null)`, and `samples/sqlite-browser`'s cells showing their full values.

## Resolution

Built on 2026-12-03.

- **Raven**, commit `94753c3`: `RTableCellTooltipCallback` and `Rtable_set_cell_tooltip_callback` in `raven_controls.h`. The table asks the callback when the pointer comes to rest on another cell of the rows (not the header, not the space below), once per cell, and makes the text its own tooltip, rearming the window's tooltip as the text editor's hover callback does, so the delay and look are the window's. While a cell shows one it replaces a tooltip set on the table; the callback removed takes the cell's text away. **Lists and trees don't take it**: nothing needs it yet. `test_cell_tooltip` in `tests/test_table_features.c`; all 108 C tests pass; bindings regenerated; the reference gains the entries. Upstream proposal: [Propose table cell tooltips upstream](../on-hold/0414-propose-table-cell-tooltips-upstream.md), on hold.
- **compose-raven**: `TableCellTooltip` in the binding layer, registered only while there is a handler (`bindRegistered`), since it takes the table's tooltip over; both `Table`s take `cellTooltip`. `TableExtrasTest.aCellsTooltipIsAskedForTheCellUnderThePointer`.
- **samples/sqlite-browser**: both tables (a table's rows and the SQL tab's) show a cell's full value as its tooltip. Raven doesn't wrap a tooltip, so `tooltipText` breaks lines every 80 characters and cuts at 24 lines. The selected row's values stay beneath the table, to read several at once. `SqliteBrowserTest.aCellsTooltipIsItsValueInFull`, `DatabaseTest.aTooltipIsWrappedAndCut`.
- Left as it is: a wheel scroll under a still pointer doesn't ask again until the pointer moves (as the text editor's hover).
