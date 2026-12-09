---
status: closed
---

# Coverage: window

`Window` binds most of a window's life; these eleven are left. Filed from the
[ceiling count](../../api-coverage.md#ceiling).

11 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Window behaviour

- `Rwindow_set_topmost`: Keeps the window above the other windows (splash screens, tools). @return R_FALSE when the window system cannot do it.
- `Rwindow_set_owner`: Gives the window an owner (a tool window or an inspector of the main window): it stays above its owner, has no button of its own in the taskbar, is minimized and restored with it (where the window system does it: Windows.
- `Rwindow_begin_move`: Custom headers. Call these from a mouse-down handler, while the left button is held: the window follows the pointer until the button is released (the widget does not receive the release). A R_WIDGET_HEADER_BAR and the wi.
- `Rwindow_begin_resize`
- `Rwindow_set_tab_navigation`: R_FALSE: Tab no longer moves the keyboard focus (the application uses it as a shortcut). Default R_TRUE.
- `Rwindow_set_background`: Image drawn behind the content, scaled to cover the window: what the glass of a glass theme looks through. R_INVALID_ID removes it.
- `Rwindow_set_theme`: Gives the window a theme of its own, by name ("Dark", "WindowsLight", or a theme of Rtheme_load): everything inside it (its content, its island, its menus, lists and dialogs, its background) is drawn with that theme, whi.
- `Rwindow_set_picture_in_picture_layout`: Size (logical units) and corner of the window in picture in picture, for the next time it goes in (now, when it is in). 0, 0 (the default): 320 wide, with the proportions the content has when it goes in. The proportions .

Proposed: `alwaysOnTop`, an owner window for tool windows, `beginMove()`/`beginResize(edge)` on `LocalWindowController` for custom headers, tab navigation on or off, a per-window theme and background, the picture-in-picture layout.

## Shortcuts and the inspector

- `Rwindow_register_shortcut`
- `Rwindow_unregister_shortcut`
- `Rwindow_set_inspector`: Shows (R_TRUE) or hides (R_FALSE) the inspector of the window: a window beside it that lists its widgets as a tree, says what the selected one is (type, name, classes, place and size in the window, desired size, constrai.

Proposed: Window-wide shortcuts beside `onKeyEvent`, settled against what `KeyShortcut` already does; the inspector on a debug flag.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08, the shapes close to the proposals, `alwaysOnTop` by Compose Desktop's name.
9 functions bound, 2 written off, and 1 getter used that the ceiling had counted as not needed
(`Rwindow_is_inspector_shown`). Raw coverage 1,098 to 1,108 (62%); of the usable API, 1,108 of
1,157 (96%).

**Bound** (compose-raven-ui):

- **`Window` parameters**, each given to Raven when it changes, Raven's defaults needing no call:
  - `alwaysOnTop`. A refusal of the window system is a warning.
  - `theme: String?`, the window's own theme (`Rwindow_set_theme`): its menus, lists, dialogs,
    island and background too, which a window-level `RavenTheme(theme)` doesn't reach. A name
    Raven doesn't know is reported by Raven, and the window keeps the theme it had.
  - `backgroundImage: Painter?`, drawn behind the content, the painter's whole texture.
  - `tabMovesFocus`.
  - `ownedByParent`: a `Window` composed inside another window's content gets that window as
    owner (`Rwindow_set_owner`). Without a parent window it warns. Compose disposes the owned
    window first, so Raven's destroying it with its owner never comes to pass.
  - `pictureInPictureLayout: PictureInPictureLayout(size, corner)`, unspecified size being
    Raven's 320 wide.
- **`WindowController`**: `beginMove()`, `beginResize(WindowEdge)`, and `isInspectorShown`, read
  from Raven and set to show or hide the inspector.

**Written off**, each counted in [Ceiling](../../api-coverage.md#ceiling):

- **`Rwindow_register_shortcut`, `_unregister_shortcut`**: a registered shortcut fires one of
  Raven's named actions, which XML documents use and a composition has none of. A menu item's
  `KeyShortcut` is a window-wide shortcut already, and `Window(onKeyEvent)` sees every key nothing
  consumed.

**Not done**: a sample. The glass sample is the one a background image would fit, but it shows
the look's own wallpaper on purpose and has no images.

**Tests**:

- **`WindowExtrasTest`**: 7. The defaults make no call; `alwaysOnTop` set and cleared, its
  refusals warned; a window's theme, an unknown one, and back to the app's; the background image,
  Tab and the picture-in-picture layout through `windowCalls`, which a headless Raven doesn't
  show; an owned window's owner, and given back; `ownedByParent` alone; moving, resizing and the
  inspector from the controller.
- **Suites**: compose-raven-ui 165 and foundation 604, all passing.
