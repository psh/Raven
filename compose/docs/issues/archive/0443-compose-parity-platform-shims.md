---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: platform shims

## Question

How compose-raven offers small platform calls common code makes: `isSystemInDarkTheme` (from Raven's system theme), `rememberWindowState(width, height)`, the suspending `getString` and `getPluralString` outside composition and `Res.readBytes`, and Compose's suspending `Clipboard` with `ClipEntry` beside today's `ClipboardManager` of strings (section 12). Each is small; the decisions are their shapes where Raven differs. From [Compose parity](../maps/0431-compose-parity.md), proposed by [Compose parity: a yardstick](0432-compose-parity-a-yardstick.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 4, Platform shims](../../spec.md#platform-shims-compose-parity) with
[section 11, change 44](../../spec.md#11-required-raven-changes), and filed as
[Raven: the desktop's dark mode and dialogs dismissed from outside](../0475-raven-the-desktops-dark-mode-and-dialogs-dismissed-from-outside.md)
(its upstream proposal [on hold](../on-hold/0476-propose-the-desktops-dark-mode-and-dialogs-dismissed-from-outside-upstream.md)),
[Platform shims: dark theme, windows and dialogs](../0477-platform-shims-dark-theme-windows-and-dialogs.md)
and [Platform shims: strings, clipboard and keyboard](../0478-platform-shims-strings-clipboard-and-keyboard.md).

- **`isSystemInDarkTheme`**: Raven reads the desktop's dark mode on macOS, Windows and GNOME (it
  answered -1 on every desktop before) and reports changes; false where unknown.
- **Windows**: Compose's `width`/`height` overloads and `singleWindowApplication(icon)`;
  fullscreen stays out.
- **Dialogs**: a Raven option, off by default, for a scrim click to dismiss; compose-raven passes
  Compose's default `true`, so its dialogs now dismiss on an outside click.
  `usePlatformDefaultWidth` ignored.
- **`getString`/`getPluralString`** outside composition; `Res.readBytes` already existed.
- **`Clipboard` and `ClipEntry`** with the common plain-text calls and Raven's formats, no AWT.
- **`LocalSoftwareKeyboardController`** a no-op, as on desktop Compose.
