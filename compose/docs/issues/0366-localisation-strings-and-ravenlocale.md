---
status: open
---

# Localisation: strings and RavenLocale

Compose Resources' strings, compiled into Raven's translation tables. Spec: [8: Generated resources](../spec.md#generated-resources-phase-5). Planned in [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md).

**Depends on:** [Direction: LayoutDirection, absolute alignment and padding](archive/0365-direction-layoutdirection-and-absolute-alignment.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] In the `raven.compose-resources` plugin: `composeResources/values/strings.xml` and `values-<language>/strings.xml` with `<string>` and `<plurals>`, `Res.string.<name>` and `Res.plurals.<name>` generated, and every language compiled at build time into one Raven CSV (`%1$s` and `%1$d` as `{0}`, each plural as rows `key.one`, `key.other` …), embedded and loaded at startup (`Rlocale_load_csv_from_memory`).
- [ ] `stringResource(res, vararg args)` over `Rtr` / `Rtr_format` and `pluralStringResource(res, count, vararg args)` over `Rtr_plural`, recomposing when the language changes.
- [ ] `RavenLocale`: `language` (snapshot state, set through `Rlocale_set_language`), `systemLanguage`, `availableLanguages`.
- [ ] Tests: a string and a formatted one in two languages, plural forms, a change of language recomposing, a missing translation falling back, and the generator's CSV from a fixture.
- [ ] The spec's sections checked against what was built.
