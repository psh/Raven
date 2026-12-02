---
status: open
---

# samples/workspace: the Tasks panel

Port the Tasks panel that upstream's `examples/workspace` gained on 2026-11-18, after the Kotlin port of 2026-11-14, proving batch 13. Spec: [8: Table](../spec.md#table-phase-5). Planned in [Lists at scale, continued: Table extras](archive/0296-lists-at-scale-continued-table-extras.md).

**Depends on:** [Table: editing, column kinds and frozen columns](archive/0353-table-editing-column-kinds-and-frozen-columns.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] In `samples/workspace`, the Tasks panel: the table of tasks with its frozen first column, grid lines and stripes, several rows selected, the estimate edited and checked as a number of hours (kept as "4.50"), the Done check column and the Progress column, and the person chosen in the searchable combo box given to every selected task.
- [ ] An "Assign to…" context menu over the selected tasks.
- [ ] Its log lines as the C example's ("Task done", "Task edited"…).
- [ ] Headless tests of the panel: an edit refused and kept, Done toggled, several tasks assigned by the combo box and by the menu.
- [ ] The port's ticket notes anything of the C panel left out, with its phase.
