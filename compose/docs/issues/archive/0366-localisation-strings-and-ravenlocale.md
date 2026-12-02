---
status: closed
---

# Localisation: strings and RavenLocale

Compose Resources' strings, compiled into Raven's translation tables. Spec: [8: Generated resources](../spec.md#generated-resources-phase-5). Planned in [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md).

**Depends on:** [Direction: LayoutDirection, absolute alignment and padding](archive/0365-direction-layoutdirection-and-absolute-alignment.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] In the `raven.compose-resources` plugin: `composeResources/values/strings.xml` and `values-<language>/strings.xml` with `<string>` and `<plurals>`, `Res.string.<name>` and `Res.plurals.<name>` generated, and every language compiled at build time into one Raven CSV (`%1$s` and `%1$d` as `{0}`, each plural as rows `key.one`, `key.other` …), embedded and loaded at startup (`Rlocale_load_csv_from_memory`).
- [x] `stringResource(res, vararg args)` over `Rtr` / `Rtr_format` and `pluralStringResource(res, count, vararg args)` over `Rtr_plural`, recomposing when the language changes.
- [x] `RavenLocale`: `language` (snapshot state, set through `Rlocale_set_language`), `systemLanguage`, `availableLanguages`.
- [x] Tests: a string and a formatted one in two languages, plural forms, a change of language recomposing, a missing translation falling back, and the generator's CSV from a fixture.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **The plugin** (`build-logic`): `values/strings.xml` and `values-<language>/strings.xml` (`values-pt-rBR` is `pt-BR`) with `<string>` and `<plurals>` give `Res.string.<name>` (`StringResource`) and `Res.plurals.<name>` (`PluralStringResource`); every language goes into one Raven CSV at build time, the default language (`ravenResources { defaultLanguage }`, "en") first, Android's escapes undone, `%1$s`/`%d` as `{0}`, a literal `{` as `{{`, each plural as rows `key.one`, `key.other` … (their braces escaped once more for `Rtr_plural`). The CSV is a constant of `Res`, registered (`registerStringTable`) when `Res.string` or `Res.plurals` is first used; the generated file opts into the internal API.
- **The runtime** (`compose-raven-ui`, `res/Strings.kt`): the registered tables are loaded with `Rlocale_load_csv_from_memory`, again at each host start; `stringResource(res, vararg args)` over `Rtr` and `pluralStringResource(res, count, vararg args)` over `Rtr_plural`, the placeholders filled in Kotlin, both reading `RavenLocale.language` so a change recomposes them.
- **`RavenLocale`**: `language` (snapshot state, set through `Rlocale_set_language`, refreshed on Raven's locale changed callback), `systemLanguage`, `availableLanguages`, with 0365's `layoutDirection`.
- **Tests**: `RavenStringsTest` in `build-logic` (3: the CSV of three languages from a fixture with formats, quotes, braces and plurals; `Res`'s names and table; the values folders' languages); `ResourcesTest.stringsFollowTheLanguage` in `samples/resources` (a string, a formatted one and plural forms in English and French, the change recomposing, a missing French string falling back to English). Every module's `macosArm64Test` and build-logic's tests pass.
