---
status: open
---

# Coverage: theming

`RavenTheme` sets the look, the theme, the accent, the material, the font and metrics; these nine
reach further: overrides for one style, style classes on a widget, the wallpaper, following the
system. Filed from the [ceiling count](../api-coverage.md#ceiling).

9 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Theme

- `Rtheme_set_style_color`: Gives a color to the widgets of a type and / or of a class, instead of the color of the theme. @param widget Tag of a type of widget ("Button"), or NULL for every type. @param style_class A class (Rwidget_set_class, Clas.
- `Rtheme_set_style_material`: R_MATERIAL_DEFAULT removes the material of the style.
- `Rtheme_set_style_metric`
- `Rtheme_clear_styles`: Removes every style of the theme. Rtheme_apply and Rtheme_use do it too.
- `Rtheme_set_wallpaper`: Image drawn behind the content of the windows that have no background of their own, or R_INVALID_ID for none (the window color).
- `Rtheme_follow_system`: Follows the dark or light mode of the system with the Raven look (R_LOOK_RAVEN_DARK / R_LOOK_RAVEN_LIGHT), now and when it changes. Off by default. Does nothing where the platform does not tell (desktop today). * A switc.

Proposed: Per-style overrides as a map in `RavenTheme`; the wallpaper; `followSystem` for dark and light.

## Style classes

- `Rwidget_set_class`: Classes of the widget, separated by spaces ("danger large"): the styles of the theme made for these classes apply to it (Rtheme_set_style_color, <Style Class="danger" .../> in a theme file). In XML: Class="...". NULL or .
- `Rwidget_add_class`
- `Rwidget_remove_class`

Proposed: `Modifier.styleClass("…")`, so a theme file can style a group of widgets.

## Deliverables

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
