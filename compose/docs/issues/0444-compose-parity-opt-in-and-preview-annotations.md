---
status: open
---

# Compose parity: opt-in and preview annotations

Compose code marks its use of experimental API with opt-in annotations and its previews with
`@Preview`; the yardstick finds them in 18% of files, the fourth-largest blocker. compose-raven
ships them as annotations that do nothing, so that code compiles unedited. No design: Compose's own
names and packages' counterparts. From [Compose parity](maps/0431-compose-parity.md), proposed by
[Compose parity: a yardstick](archive/0432-compose-parity-a-yardstick.md).

## Deliverables

- [ ] `@ExperimentalMaterial3Api`, `@ExperimentalFoundationApi`, `@ExperimentalLayoutApi`,
      `@ExperimentalMaterialApi`, `@ExperimentalComposeUiApi` and `@ExperimentalSharedTransitionApi`
      as `@RequiresOptIn` markers nothing requires, in the packages that mirror Compose's.
- [ ] `@Preview`, `@PreviewParameter` and `PreviewParameterProvider`, doing nothing (a preview that
      renders is the raven skill's `renderPreview`, not this).
- [ ] A test that code using each compiles; the yardstick rerun, the annotations' reach gone.
- [ ] Spec section 12: a row saying the annotations are accepted and do nothing.
