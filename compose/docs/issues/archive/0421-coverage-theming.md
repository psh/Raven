---
status: closed
---

# Coverage: theming

`RavenTheme` sets the look, the theme, the accent, the material, the font and metrics; these nine
reach further: overrides for one style, style classes on a widget, the wallpaper, following the
system. Filed from the [ceiling count](../../api-coverage.md#ceiling).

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

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08, as proposed. 7 functions bound and 2 written off: `Rwidget_add_class` and
`_remove_class` are bound in place of `Rwidget_set_class`, since they let several `styleClass`
modifiers add up. Raw coverage 1,108 to 1,115 (63%); of the usable API, 1,115 of 1,155 (97%).

**Bound** (compose-raven-ui):

- **`RavenTheme(styles: List<ThemeStyle>)`**, app-wide:
  - A `ThemeStyle(widgetType, styleClass, colors, metrics, material)` is for Raven's widget type
    ("Button"), a class, or both.
  - Its `colors` are keyed by the new `ColorRole` enum, Raven's 43 roles. Its `metrics` are by
    `ThemeMetric`.
  - The styles are written whole (`Rtheme_clear_styles`, then each in order). They replace a theme
    file's `<Style>`s once given.
  - A look or theme change clears Raven's styles, so they are written again after one, and after a
    theme file reloads.
- **`RavenTheme(wallpaper: Painter?)`**, app-wide: null keeps the look's. Raven can't give the
  look's wallpaper back once another is set, so taking it away sets the look again, and the rest
  the app set is applied again after it.
- **Window-level `RavenTheme`**: `styles` and `wallpaper` there log the app-wide error, as `look`
  does.
- **`Modifier.styleClass(vararg classes)`**: adds the classes to the widget, and takes them away
  when it leaves the chain. Several in a chain add up.
- **Sample**: themes' Delete button and Danger switch take `Modifier.styleClass("danger")`, as the
  C example's `Class="danger"`. Ocean and Paper colour them through their `<Style Class="danger">`;
  a theme without one leaves them the accent.

**Written off**, each counted in [Ceiling](../../api-coverage.md#ceiling):

- **`Rtheme_follow_system`**: it does nothing on desktop, where the platform doesn't tell, and the
  mobile targets have none yet. `RavenTheme(dark)` follows what the app gives it.
- **`Rwidget_set_class`**: `styleClass` adds and removes classes one by one, so a widget's classes
  set at once are never needed.

**Tests**:

- **`ThemeStylesTest`**: 5.
  - Classes adding up, and going with the modifier.
  - Styles by type, class, and both: their order of precedence, a material, a metric, and cleared.
  - Styles written again after a look change.
  - The wallpaper set, and the look's back.
  - A style that names neither a type nor a class.
- **`ThemesTest`**: the Delete button and the Danger switch take Ocean's and Paper's danger
  accents, and the theme's accent without one.
- **Suites**: compose-raven-ui 165, foundation 609 and xml 77, all passing; the themes sample's 9.
