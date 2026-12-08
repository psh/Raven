---
status: open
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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
