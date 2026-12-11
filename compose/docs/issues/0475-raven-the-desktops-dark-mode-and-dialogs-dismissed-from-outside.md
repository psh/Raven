---
status: open
---

# Raven: the desktop's dark mode and dialogs dismissed from outside

Make [spec section 11, change 44](../spec.md#11-required-raven-changes) on `compose-raven`: `Rtheme_get_system_dark` answering on macOS, Windows and GNOME with a callback when it changes, and a dialog that a click on its scrim can dismiss. They give compose-raven `isSystemInDarkTheme` and `DialogProperties(dismissOnClickOutside)` ([Platform shims](../spec.md#platform-shims-compose-parity)). **Nothing changes by default**: `Rtheme_follow_system` stays off and a dialog stays modal. From [Compose parity: platform shims](archive/0443-compose-parity-platform-shims.md), on [Compose parity](maps/0431-compose-parity.md).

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

- [ ] The dark mode read on macOS (`NSApp.effectiveAppearance`, observed), Windows (`AppsUseLightTheme` under `Personalize`, watched with `WM_SETTINGCHANGE`) and GNOME (`org.freedesktop.appearance color-scheme` through the settings portal, its `SettingChanged` signal); -1 elsewhere. `Rhost_set_system_dark` still overrides it, for embedders and tests.
- [ ] `Rtheme_follow_system` working on those desktops, still off by default.
- [ ] `Rdialog_set_dismiss_on_click_outside`, with the XML attribute `dismissOnClickOutside`.
- [ ] C tests: the callback through `Rhost_set_system_dark`; a scrim click dismissing only when enabled, a click inside never. The platform reads checked by hand on each desktop, noted in the ticket.
- [ ] The bindings regenerated, and the reference's entries.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 44.
- [ ] [Propose the desktop's dark mode and dialogs dismissed from outside upstream](on-hold/0476-propose-the-desktops-dark-mode-and-dialogs-dismissed-from-outside-upstream.md) stays on hold.
