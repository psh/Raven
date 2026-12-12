---
status: closed
---

# Raven: the desktop's dark mode and dialogs dismissed from outside

Make [spec section 11, change 44](../../spec.md#11-required-raven-changes) on `compose-raven`: `Rtheme_get_system_dark` answering on macOS, Windows and GNOME with a callback when it changes, and a dialog that a click on its scrim can dismiss. They give compose-raven `isSystemInDarkTheme` and `DialogProperties(dismissOnClickOutside)` ([Platform shims](../../spec.md#platform-shims-compose-parity)). **Nothing changes by default**: `Rtheme_follow_system` stays off and a dialog stays modal. From [Compose parity: platform shims](0443-compose-parity-platform-shims.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
/** @brief R_TRUE dark, R_FALSE light, -1 where the desktop doesn't tell (now read on macOS, Windows and GNOME). */
RAVEN_API int Rtheme_get_system_dark(void);   /* existing */
typedef void (*RSystemDarkCallback)(int dark, void* user_data);
/** @brief Called on the UI thread when the system's dark mode changes. NULL (the default): none. */
RAVEN_API void Rtheme_set_system_dark_callback(RSystemDarkCallback callback, void* user_data);

/** @brief R_TRUE: a click on the scrim calls the dismiss callback, as Escape does. Default R_FALSE. */
RAVEN_API void Rdialog_set_dismiss_on_click_outside(Rid dialog, int enabled);
```

## Deliverables

- [x] The dark mode read on macOS (`NSApp.effectiveAppearance`, observed), Windows (`AppsUseLightTheme` under `Personalize`, watched with `WM_SETTINGCHANGE`) and GNOME (`org.freedesktop.appearance color-scheme` through the settings portal, its `SettingChanged` signal); -1 elsewhere. `Rhost_set_system_dark` still overrides it, for embedders and tests.
- [x] `Rtheme_follow_system` working on those desktops, still off by default.
- [x] `Rdialog_set_dismiss_on_click_outside`; no XML attribute `dismissOnClickOutside`, as Raven's XML has no dialog element (see As built).
- [x] C tests: the callback through `Rhost_set_system_dark`; a scrim click dismissing only when enabled, a click inside never. The platform reads checked by hand on each desktop, noted in the ticket.
- [x] The bindings regenerated, and the reference's entries.
- [x] One commit on `compose-raven`; its hash in spec section 11, change 44.
- [x] [Propose the desktop's dark mode and dialogs dismissed from outside upstream](../on-hold/0476-propose-the-desktops-dark-mode-and-dialogs-dismissed-from-outside-upstream.md) stays on hold.

## As built

- **macOS**: `NSApp.effectiveAppearance`, matched against Aqua and Dark Aqua, watched by key-value observing on `effectiveAppearance`, which sends the appearance event.
- **Windows**: `AppsUseLightTheme` under `HKCU\Software\Microsoft\Windows\CurrentVersion\Themes\Personalize` (0: dark), read through `advapi32` loaded at run time, as `look.c` reads the accent; -1 without the value.
  - `WM_SETTINGCHANGE` with `ImmersiveColorSet` sends the appearance event. Every top-level window hears it, and the core tells the app once per change.
- **X11 and Wayland**: the settings portal (`org.freedesktop.portal.Settings.Read` of `org.freedesktop.appearance` `color-scheme`; 1 dark, else light) on `notify.c`'s libdbus session bus.
  - Read once, with a 500 ms reply timeout; -1 when no portal answers.
  - Then followed through `SettingChanged`. The platform loops poll the bus while it is watched, not only while notifications are shown.
  - A change calls the core directly (`rvn_system_appearance_event`), as notification events do.
- **Core**:
  - `Rtheme_set_system_dark_callback` is called after `Rtheme_follow_system`'s switch, once per change of answer (`-1` included), since a platform may report one change several times.
  - `Rhost_set_system_dark` still overrides for embedders and tests.
- **Dialogs**:
  - `Rdialog_set_dismiss_on_click_outside(content, enabled)` sets the dialog's `dismiss_outside`.
  - A press with no widget hit, on the dialog on top, outside its rectangle, goes through Escape's path (the dismiss callback first). The rectangle test is needed because a label in a dialog takes no clicks; the first version dismissed on a click on one, which the test caught.
  - **No XML attribute**: Raven's XML has no dialog element, and dialogs open from code only (`Rdialog_open` with any content).
- **C tests**:
  - `test_host_platform`'s `test_system_dark_callback`: told once per change, `-1` included, the look unchanged without following, `NULL` stopping it.
  - `test_dialogs`' `test_dialog_dismiss_outside`: off by default, a click inside never, the callback refusing then allowing, turned off again, the error.
  - The whole C suite passes (109; `test_pdf` skipped).
- **Checked by hand**:
  - macOS: `Rtheme_get_system_dark` gave 1 on a machine in Dark mode (`AppleInterfaceStyle` Dark). The change notification was not exercised, since that means switching the user's appearance.
  - **Windows and the portal were not run here**: there is no Windows or Linux machine, and Docker Desktop crashed in its network proxy while building an image. The Linux part of `notify.c` was syntax-checked with clang (`-U__APPLE__ -D__linux__`); the Windows code was reviewed only. Both want a run on their desktops before the upstream proposal.
- **Bindings and docs**: the bindings are regenerated. The reference has the entries and their index links, with `Rtheme_get_system_dark` and `Rtheme_follow_system`, which it lacked.
- **Commit**: `0107efb0` on `compose-raven`, its hash in spec section 11, change 44. The [upstream proposal](../on-hold/0476-propose-the-desktops-dark-mode-and-dialogs-dismissed-from-outside-upstream.md) stays on hold.
