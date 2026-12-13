---
status: open
---

# Coverage: remembered windows and state

Raven 0.3.1 remembers windows between launches: a window given a key keeps its place, size and
state, and the named Splitters, TabViews, Tables, TreeViews, Expanders and DockAreas inside it,
in one state file per app; an app keeps its own strings there too. It also lists the app's
windows. Decide how much of it a Compose app should get from Raven rather than from its own state,
and bind that.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

15 functions (`raven_window.h`). Its window list (`Rwindow_get_count`, `Rwindow_get_at`) was the
fork's already, merged with it in [0509](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

## Remembering

`Rapp_set_id`, `Rapp_get_id`, `Rwindow_set_remember`, `Rwindow_get_remember`,
`Rwindow_save_state`, `Rwindow_restore_state`, `Rwidget_set_remember`, `Rwidget_get_remember`,
`Rstate_set_string`, `Rstate_get_string`, `Rstate_clear`, `Rstate_save`, `Rstate_set_path`,
`Rstate_get_path`, `Rstate_set_save_delay`.

Proposed: `application(id = "com.example.notes")` over `Rapp_set_id`;
`rememberWindowState(key = "main")` restoring the placement, position and size Raven saved, and
written back through `WindowState` (Compose holds the state, so Raven's own saving of the window
may be what is bound, or only its file); a `Modifier.remember(RRemember)` or a parameter on the
widgets Raven remembers, weighed against the Compose state that already drives them (a Splitter's
fraction, a TabView's selection); `rememberSaveable`'s registry kept in `Rstate_*` so it survives
a relaunch.

## Deliverables

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be (a window's bounds saved and
      restored through a state file in a temporary folder, `RAVEN_STATE_DIR`).
- [ ] A sample shows it only where an existing sample already fits (`samples/workspace` keeping its
      window and docked panels).
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header row, the totals and
      the ceiling.
