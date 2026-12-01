---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Layout and direction: right-to-left and localisation

## Question

The scope and API of right-to-left layout and localisation: `LayoutDirection` / `LocalLayoutDirection` over `Rset_layout_direction` and `Rwidget_set_direction`, direction-aware `Alignment.Start`/`End`, padding and shapes, the spec's "no RTL" lines amended, and whether `Rtr` translation is exposed (as `stringResource`, or left to the app). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **Direction from Raven's mirror.** Under right-to-left, Raven lays a window out as a mirror: each parent places its children at `parentWidth − x − width`, except classes that opt out (canvas, node graph, timeline, text editor, viewport). So what compose-raven sets already behaves as start and end, with nothing more to do: `Alignment.Start`/`End` (Raven's `LEFT`/`RIGHT`), `padding(start, end)`, and the order of Rows and grids. Added:
  - `AbsoluteAlignment.Left`/`Right` and `Modifier.absolutePadding(left, right)`, which compose-raven swaps under right-to-left so they stay absolute;
  - in a custom `Layout` ([Layout and direction: custom Layout](0300-layout-and-direction-custom-layout.md)), `placeRelative` mirrored through Raven, and `place` un-mirrored, as in Compose;
  - `Canvas` drawing isn't mirrored, as in Compose, and `DrawScope.layoutDirection` says which way to draw.

  Shapes have one corner radius, so there is nothing to flip. The spec's "no right-to-left" lines and the rows "No `Layout {}`, and no right-to-left yet" and "Start/End mean left/right" go.
- **`LocalLayoutDirection`** (`LayoutDirection.Ltr`/`Rtl`): each window provides it from Raven's direction (`Rwidget_get_direction` of its root), which follows the language under `R_DIRECTION_AUTO`, as snapshot state updated on the locale's changed callback. Overriding it with `CompositionLocalProvider(LocalLayoutDirection provides …) { }` makes a widget composed inside set `Rwidget_set_direction` where its direction differs from its parent's. App-wide, `RavenLocale.layoutDirection = Auto | Ltr | Rtl` sets `Rset_layout_direction`.
- **Strings, compiled into Raven's tables.** Compose Resources' layout: `composeResources/values/strings.xml` and `values-<language>/strings.xml`, with `<string>` and `<plurals>`. The `raven.compose-resources` plugin generates `Res.string.<name>` and `Res.plurals.<name>`, and compiles every language into one Raven CSV at build time: `%1$s` and `%1$d` become `{0}`, and each plural becomes rows `key.one`, `key.other` and so on, its CLDR categories. The CSV is embedded and loaded at startup (`Rlocale_load_csv_from_memory`). `stringResource(res, vararg args)` uses `Rtr`/`Rtr_format`, and `pluralStringResource(res, count, vararg args)` uses `Rtr_plural`. Both recompose when the language changes. Raven's own keyed widgets share the same tables and language. `stringArrayResource` is left out.
- **`RavenLocale`**: `language`, snapshot state that can be set (`Rlocale_set_language`, which also switches the direction under `Auto`); `systemLanguage`; `availableLanguages` (the tables' columns); and `layoutDirection`. Compose's `Locale.current` belongs to Compose UI. Raven's number and time formatting (`Rlocale_format_number`, `Rlocale_format_time`) is left out: apps format with Kotlin.
- **No Raven change** for this ticket. Batch 15's one fork change is [Layout and direction: custom Layout](0300-layout-and-direction-custom-layout.md)'s.
- **Batch 15's proof**: no C example uses localisation, so `samples/notes` gains its texts in `strings.xml` in English, French and Arabic, a language picker (Arabic laying the window out from right to left), and its notes in a custom `Layout`, a staggered grid, using `placeRelative`. Headless tests cover both languages and both directions.
