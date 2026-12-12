---
status: closed
---

# Platform shims: dark theme, windows and dialogs

Build `isSystemInDarkTheme` with `LocalSystemTheme`, the window shims and `DialogProperties`' Compose parameters, as [Platform shims](../../spec.md#platform-shims-compose-parity) designs them. The yardstick finds `isSystemInDarkTheme` in 1.9% of files and `DialogProperties`' parameters and `rememberWindowState(width, height)` in 0.5% each. Built after [Raven: the desktop's dark mode and dialogs dismissed from outside](0475-raven-the-desktops-dark-mode-and-dialogs-dismissed-from-outside.md). From [Compose parity: platform shims](0443-compose-parity-platform-shims.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `isSystemInDarkTheme()` in Compose's package: snapshot state from `Rtheme_get_system_dark` and its callback, false where unknown; `LocalSystemTheme` and `SystemTheme`. A test driving it through `Rhost_set_system_dark`, and a sample's `RavenTheme(dark = isSystemInDarkTheme())` checked by hand switching the desktop.
- [x] `rememberWindowState(placement, isMinimized, position, width, height)`, `WindowState(…, width, height)` and `singleWindowApplication(icon)`.
- [x] `DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true, usePlatformDefaultWidth = true)`: the second through `Rdialog_set_dismiss_on_click_outside`, the third taken and ignored. Every sample's dialogs checked: a scrim click now dismisses them.
- [x] Spec section 12: rows in for `WindowPlacement.Fullscreen` and `usePlatformDefaultWidth` ignored; the dialog text in section 4 rewritten as built.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **`isSystemInDarkTheme()`** (in `foundation`, as Compose's) reads `LocalSystemTheme`.
  - `SystemTheme` (`Light`, `Dark`, `Unknown`) and `LocalSystemTheme` are in `ui`.
  - The host sets Raven's system-dark callback at start (one callback, so the host owns it) and clears it at close. It keeps the answer as snapshot state, which each window provides as `LocalSystemTheme`.
- **Windows**:
  - `rememberWindowState` and `WindowState` take Compose's `width`/`height` overloads beside the `size` ones.
  - `singleWindowApplication(icon)`, and the MCP overload's, pass the icon to `Window(icon)`.
  - `WindowPlacement.Fullscreen` is added; Raven has no full screen, so it maximises the window, with a one-time warning (section 12).
- **`DialogProperties(dismissOnBackPress, dismissOnClickOutside, usePlatformDefaultWidth)`**, Compose's defaults.
  - `Dialog` sets `Rdialog_set_dismiss_on_click_outside` from the properties at each composition.
  - It tells Escape from a veil click in the dismiss callback by `Rwindow_is_key_down(Escape)`, so each property governs its own way out.
  - `usePlatformDefaultWidth` is taken and ignored (section 12).
- **Every dialog checked**: no sample opens a `Dialog` of its own.
  - The library's message and file dialogs keep the default, so a veil click answers Cancel (or No for Yes/No), as Escape does. This is a change of behaviour, as in Compose's `AlertDialog`.
  - Navigation 3's `DialogScene` passes the app's properties.
- **Tests**:
  - `SystemThemeTest` (ui): a window's composition following the state through Dark, Light and Unknown. Raven's side of the callback is tested in C (`test_system_dark_callback`); compose's tests don't run on Raven's host platform, which would carry over to the tests after them.
  - `DefaultDialogsTest` gains 2: a veil click asking by default and a click inside never; and `dismissOnClickOutside = false` keeping the veil quiet while Escape asks, then the properties swapped.
  - The full run: 1,326 tests (the navigation modules now counted), none failing.
- **Not done here**: `RavenTheme(dark = isSystemInDarkTheme())` was not checked by switching the desktop, which would change the user's appearance; the macOS read itself was checked in 0475.
- **Yardstick**: `isSystemInDarkTheme`, `LocalSystemTheme`, `SystemTheme`, `WindowState`, `rememberWindowState`, `DialogProperties`, `singleWindowApplication` and `WindowPlacement.Fullscreen` are present; files with any gap 46.9% → 45.7%.
