---
status: open
---

# samples/notes: localised, right to left, and staggered

Prove batch 15 in `samples/notes`. Spec: [6: Right-to-left](../spec.md#right-to-left-phase-5). Planned in [Layout and direction: right-to-left and localisation](archive/0301-layout-and-direction-right-to-left-and-localisation.md).

**Depends on:** [Localisation: strings and RavenLocale](archive/0366-localisation-strings-and-ravenlocale.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Its texts in `strings.xml` in English, French and Arabic, through `stringResource` and `pluralStringResource` (the count of notes).
- [ ] A language picker; Arabic laying the window out from right to left.
- [ ] Its notes in a custom `Layout`, a staggered grid, placed with `placeRelative`.
- [ ] Headless tests in English and Arabic: the texts, the direction, the staggered grid's order in both directions.
