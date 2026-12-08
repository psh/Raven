---
status: open
---

# Coverage: window

`Window` binds most of a window's life; these eleven are left. Filed from the
[ceiling count](../api-coverage.md#ceiling).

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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
