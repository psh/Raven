---
status: open
---

# Raven: table cell tooltips

Raven's Table has no tooltip for a cell: `raven_controls.h` has none for tables, lists or trees, so a cell cut short (a long text, a BLOB summarised) can't show its full value on hover. Found by [samples/sqlite-browser: build it](archive/0412-samples-sqlite-browser-build-it.md), which shows the selected row's values beneath its table instead.

## Deliverables

- [ ] A Raven change: a tooltip callback for table cells (`Rtable_set_cell_tooltip_callback(table, callback, user_data)`, the row and column hovered, the text returned or NULL for none), shown with Raven's own tooltip delay and look, with a C test; whether lists and trees take the same is decided with it.
- [ ] compose-raven: `Table(…, cellTooltip: ((row: Int, column: Int) -> String?)? = null)`, and `samples/sqlite-browser`'s cells showing their full values.
