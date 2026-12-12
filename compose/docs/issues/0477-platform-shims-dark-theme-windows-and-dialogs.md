---
status: open
---

# Platform shims: dark theme, windows and dialogs

Build `isSystemInDarkTheme` with `LocalSystemTheme`, the window shims and `DialogProperties`' Compose parameters, as [Platform shims](../spec.md#platform-shims-compose-parity) designs them. The yardstick finds `isSystemInDarkTheme` in 1.9% of files and `DialogProperties`' parameters and `rememberWindowState(width, height)` in 0.5% each. Built after [Raven: the desktop's dark mode and dialogs dismissed from outside](archive/0475-raven-the-desktops-dark-mode-and-dialogs-dismissed-from-outside.md). From [Compose parity: platform shims](archive/0443-compose-parity-platform-shims.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `isSystemInDarkTheme()` in Compose's package: snapshot state from `Rtheme_get_system_dark` and its callback, false where unknown; `LocalSystemTheme` and `SystemTheme`. A test driving it through `Rhost_set_system_dark`, and a sample's `RavenTheme(dark = isSystemInDarkTheme())` checked by hand switching the desktop.
- [ ] `rememberWindowState(placement, isMinimized, position, width, height)`, `WindowState(…, width, height)` and `singleWindowApplication(icon)`.
- [ ] `DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true, usePlatformDefaultWidth = true)`: the second through `Rdialog_set_dismiss_on_click_outside`, the third taken and ignored. Every sample's dialogs checked: a scrim click now dismisses them.
- [ ] Spec section 12: rows in for `WindowPlacement.Fullscreen` and `usePlatformDefaultWidth` ignored; the dialog text in section 4 rewritten as built.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
