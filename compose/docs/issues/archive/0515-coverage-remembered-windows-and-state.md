---
status: closed
---

# Coverage: remembered windows and state

Raven 0.3.1 remembers windows between launches: a window given a key keeps its place, size and
state, and the named Splitters, TabViews, Tables, TreeViews, Expanders and DockAreas inside it,
in one state file per app; an app keeps its own strings there too. It also lists the app's
windows. Decide how much of it a Compose app should get from Raven rather than from its own state,
and bind that.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](0509-merge-raven-0-3-1-into-compose-raven.md).

15 functions (`raven_window.h`). Its window list (`Rwindow_get_count`, `Rwindow_get_at`) was the
fork's already, merged with it in [0509](0509-merge-raven-0-3-1-into-compose-raven.md).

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

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be (a window's bounds saved and
      restored through a state file in a temporary folder, `RAVEN_STATE_DIR`).
- [x] A sample shows it only where an existing sample already fits (`samples/workspace` keeping its
      window and docked panels): its window is remembered.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header row, the totals and
      the ceiling.

## Resolution

Built on 2026-12-13.

- **`Window(…, remember = "key")`**: the window is remembered under the key
  (`Rwindow_set_remember`, called while it is still hidden). What Raven saved under it (size, place,
  monitor, maximised) goes into the `WindowState` as the window opens, in place of the size,
  position and placement the app gave, which are a first launch's. The composition that opened the
  window still holds those, so its settings don't move the window back; the next composition has the
  restored state. A changed key is given to Raven; null stops remembering.
- **`RememberedState`**: `appId` (`Rapp_set_id`, `Rapp_get_id`), `path` (`Rstate_set_path`,
  `get_path`), `saveDelay`, `getString`, `setString`, `clear` and `save`. Raven returns the
  fallback's own pointer from `Rstate_get_string`, and the C copy of a Kotlin string is gone by then,
  so the binding applies the fallback itself.
- **`rememberStoredString(key, default)`**: a `MutableState<String>` read from `RememberedState`
  and written back as it changes, kept between launches as `rememberSaveable` is kept within one.
- **`application(…, appId)`** sets the app's id before Raven starts.
- **Not needed** (`never-mapped.txt`): the getters `Rwindow_get_remember` and
  `Rwidget_get_remember`. **Written off**: `Rwidget_set_remember` and `Rwindow_restore_state`: a
  widget's state (a splitter's fraction, a tab, a table's widths) is the composition's, which drives
  the widget and would undo what Raven put back; `rememberStoredString` keeps what an app wants kept.
  `Rwindow_save_state`: `RememberedState.save()` writes what changed, and Raven writes the window as
  it changes, when it closes and at shutdown.
- **Tests**: `RememberedStateTest` (3), two or more launches of a headless Raven sharing a state file
  in `/tmp`: values kept, removed and cleared; a stored string read at the next launch; a window
  coming back at the size and place the user left, then maximised, and another key left alone.
- **Sample**: `samples/workspace` has an app id and remembers its window (`remember = "main"`);
  `WorkspaceTest.theWindowIsRemembered`. Its docked panels are its `DockAreaState`'s, saved and
  restored by its buttons as before.
- **Bookkeeping**: `api-coverage.sh` named 5 functions in `never-mapped.txt` that are used
  (`Rtext_input_set_input_type`, `Rtext_input_set_return_key`, `Rsize_box_set_aspect_ratio`,
  `Rtheme_get_system_dark`, `Rwindow_is_key_down`), and found 3 getters nothing listed
  (`Rlabel_get_max_lines`, `Rlabel_get_overflow`, `Rpanel_get_justify`), both from before the
  merge; they are corrected, and the ceiling's getters row, one too high, with them.
- `api-coverage.md`: 1,313 of the 1,313 functions a Compose binding can use (100%), 59 of 62 widget
  types (the 3 left are Compose idioms, as before).
