---
status: closed
---

# samples/workspace: the Tasks panel

Port the Tasks panel that upstream's `examples/workspace` gained on 2026-11-18, after the Kotlin port of 2026-11-14, proving batch 13. Spec: [8: Table](../spec.md#table-phase-5). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Table: editing, column kinds and frozen columns](archive/0353-table-editing-column-kinds-and-frozen-columns.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] In `samples/workspace`, the Tasks panel: the table of tasks with its frozen first column, grid lines and stripes, several rows selected, the estimate edited and checked as a number of hours (kept as "4.50"), the Done check column and the Progress column, and the person chosen in the searchable combo box given to every selected task.
- [x] An "Assign to…" context menu over the selected tasks.
- [x] Its log lines as the C example's ("Task done", "Task edited"…).
- [x] Headless tests of the panel: an edit refused and kept, Done toggled, several tasks assigned by the combo box and by the menu.
- [x] The port's ticket notes anything of the C panel left out, with its phase.

## Resolution

Built on 2026-12-02.

- **The Tasks panel** (`samples/workspace/.../Tasks.kt`), a tab beside Welcome as in the C example's XML: the eight tasks with the C example's columns, the Task column frozen, grid lines and stripes, several rows selected; Task, Owner, Estimate and Notes edited in place; Done a check column (checking it sets the status to Done and the progress to 1, unchecking to In progress); Progress a progress column; the searchable combo box of ten people giving the chosen one to every selected task.
- **"Assign to…"**: the table's context menu offers "Assign to" each person, for the selection (or the row right-clicked outside it).
- **Log lines** as the C example's: "Task done", "Task opened again", "Task edited: <task>, <header>: <text>", "Not a number of hours", "Assigned: N task(s) to <person>".
- **`ComboBox(searchable = false)`** added over `Rcombo_box_set_searchable` (the spec's ComboBox row updated); `performSelection` in the test kit now reaches the first item of a searchable or editable box with Up, since Home goes to its text field.
- **Tests** in `WorkspaceTest` (3): an estimate refused ("soon", the editor staying open) and kept as "4.50"; Done checked; two tasks assigned by the combo box and one by the menu.

**Left out of the C panel, or different**: the C example keeps `%g` of the hours ("4.5") though its comment says "4.50"; the port follows this ticket and keeps two digits. The C table sorts its stored rows and keeps the selection with them; the port sorts its list itself (as the translator does) and starts the selection over on a new sort, since `Table`'s indices are those of the order shown (no phase: a Compose app would keep the selection by key). The menu is flat, one entry per person, as `ContextMenuItem` has no submenus (phase 6's menus).
