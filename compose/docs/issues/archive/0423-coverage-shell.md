---
status: closed
---

# Coverage: shell

The shell widgets are bound; these are their details. The jump list waits for the Windows target
(phase 4). Filed from the [ceiling count](../api-coverage.md#ceiling).

11 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Dock area, header bar, island, tray

- `Rdock_area_set_panel_title`
- `Rdock_area_set_panel_closable`: R_FALSE removes the close button of the tab of a panel. Panels can be closed by default.
- `Rdock_area_set_close_hides`: R_TRUE: the close button of a tab hides its panel (Rdock_area_hide_panel) instead of deleting it. XML: CloseHides="true". The close callback is asked first either way.
- `Rheader_bar_set_title_align`: @param align R_HALIGN_CENTER (default) or R_HALIGN_LEFT.
- `Rheader_bar_set_button_side`: @param side R_HALIGN_RIGHT: minimize, maximize, close, as on Windows. R_HALIGN_LEFT: three round colored buttons, as on macOS. Until it is set, the side is the one of the system the program runs on (left on macOS, right .
- `Rheader_bar_set_title_notch`: R_TRUE: the title sits in a dark tab hanging from the top edge of the bar (slanted sides, round bottom corners). XML: TitleStyle="Notch".
- `Risland_expand_for`: Unfolds the island, and folds it back by itself after a while: to tell something to the user. It stays open while the pointer is on it.
- `Rtray_set_title`: A short text shown beside the icon (macOS menu bar), drawn by the system in its own font and colors; the item widens to fit it. NULL or "": the icon alone. Systems that show no text there ignore it (the tooltip is the pl.

Proposed: A panel's title and closability, and closing that hides, as parameters of the dock's panels; the header bar's title alignment, button side and notch; an island expanded for a time; the tray's title.

## File browser and jump list

- `Rfile_browser_refresh`: Reads the folder again.
- `Rfile_browser_select`: Selects an entry of the folder by its name.
- `Rtaskbar_set_jump_list`: The tasks of the jump list of Windows (right click on the button of the application in the taskbar, or on its tile in the Start menu). Choosing one starts the application again with its arguments: the application reads t.

Proposed: Refresh and select on the file browser's state; the jump list with the Windows target.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. 8 of the 11 functions bound, 3 written off, and 1 getter used that the ceiling
had counted as not needed (`Rfile_browser_get_directory`). Raw coverage 1,120 to 1,129 (63%); of
the usable API, 1,129 of 1,154 (98%).

**Bound** (compose-raven-foundation):

- **Header bar**: `HeaderBar(titleAlignment, titleNotch, buttonSide)`.
  - `HeaderTitleAlignment` is `Center` (the default) or `Start`.
  - `titleNotch` draws the title in a dark tab hanging from the top edge.
  - `WindowButtonSide` is `Left` (round coloured buttons, as on macOS) or `Right` (as on Windows).
    Null is the system's side. Raven has no way back to "the system's" once a side is set, so null
    sets the side of the system the app runs on.
- **Island**: `Island(controller)`, with `IslandController.expandFor(duration)` and
  `rememberIslandController()`. `expanded` stays the app's: Raven unfolds the island without
  calling `onExpandedChange`, and calls it with false when it folds back, as when the pointer
  leaves.
- **Tray**: `Tray(title)`, the text beside the icon in the macOS menu bar. It is sent only when it
  changes, so a tray without one makes no call; empty is none.
- **Jump list**: `ApplicationScope.JumpList(tasks)` with `JumpTask(title, arguments, description)`,
  shaped as `TaskbarBadge` and `DockMenu` are: the last composed wins, and the list empties once
  none is left. It is bound now rather than with the Windows target because the call is the same on
  every system; macOS and Linux refuse it, and the headless window system takes it, so the tests
  see it. A task needs a title, as Raven does.
- **File browser**: `FileBrowser(state)`, with `FileBrowserState` and `rememberFileBrowserState()`.
  - `directory` is the folder shown, followed once a frame.
  - `refresh()` reads the folder again.
  - `select(name)` selects an entry, calls `onSelectionChange`, and returns whether the folder has
    the entry.

**Written off**, all three on the dock area's panels:

- `Rdock_area_set_panel_title` and `Rdock_area_set_panel_closable`: a `Panel`'s `title` and
  `closable` already reach Raven through the panel's slot (`Rslot_set_title`, `Slot.Closable`),
  which sets the same fields and is there before the panel is in the area.
- `Rdock_area_set_close_hides`: a `Panel` is controlled. Its close button calls `onClose` and
  keeps the panel, which is hidden only when `open` becomes false. Raven asks the close callback
  first, and the binding's callback always refuses, so closing that hides would never be reached.

**Sample**: the music sample's island unfolds for 3 seconds when a new song starts (not for the
song playing at launch).

**Docs**: `spec.md`'s Tray, taskbar, HeaderBar, Island and FileBrowser entries.

**Tests**:

- **`ShellExtrasTest`** (foundation): 5.
  - The header bar's alignment, notch and side are recorded through a seam (`HeaderBarCalls`),
    since Raven has no getters for them; null is macOS's side here.
  - The tray's title is sent only when it changes.
  - Two jump lists: the last composed wins, and the list empties when both leave.
  - An island unfolds for 0.2 seconds without asking the app, then folds back and tells it.
    Raven's timer runs on the real clock, so the test waits in real time.
  - A file browser's folder: a file written there is selected only after `refresh()`.
- **`MusicTest`**: a new song unfolds the island, and the app's `islandExpanded` stays false.
- **Suites**: foundation 614, xml 77; the samples' music 8, workspace 7 and notepad 9; animations
  builds.
