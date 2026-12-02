---
status: closed
---

# samples/notes: localised, right to left, and staggered

Prove batch 15 in `samples/notes`. Spec: [6: Right-to-left](../spec.md#right-to-left-phase-5). Planned in [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md).

**Depends on:** [Localisation: strings and RavenLocale](archive/0366-localisation-strings-and-ravenlocale.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Its texts in `strings.xml` in English, French and Arabic, through `stringResource` and `pluralStringResource` (the count of notes).
- [x] A language picker; Arabic laying the window out from right to left.
- [x] Its notes in a custom `Layout`, a staggered grid, placed with `placeRelative`.
- [x] Headless tests in English and Arabic: the texts, the direction, the staggered grid's order in both directions.

## Resolution

Built on 2026-12-02.

- **Strings**: `samples/notes` applies `raven.compose-resources`; `composeResources/values`, `values-fr` and `values-ar` hold the placeholder, Add, Delete, Language and the count's plural forms (Arabic's zero, one, two, few, many and other), read through `stringResource` and `pluralStringResource`.
- **Language**: a `ComboBox` of English, Français and العربية sets `RavenLocale.language`; under the default `LocaleDirection.Auto`, Raven lays the window out from right to left in Arabic, and `LocalLayoutDirection` follows.
- **Staggered grid**: `StaggeredGrid`, a custom `Layout` of two columns, each note in the shorter one, placed with `placeRelative`, so the first column is the right one from right to left.
- **Tests**: `LocalisedNotesTest` (2): English, left to right, the texts, the count and the staggered order; Arabic chosen in the picker, the window right to left, the texts, the count's few and two forms, the first column on the right. `NotesTest` sets English and its UI tree gains the language row. Every module's `macosArm64Test` passes.
