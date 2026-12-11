---
status: closed
---

# Compose parity: opt-in and preview annotations

Compose code marks its use of experimental API with opt-in annotations and its previews with
`@Preview`; the yardstick finds them in 18% of files, the fourth-largest blocker. compose-raven
ships them as annotations that do nothing, so that code compiles unedited. No design: Compose's own
names and packages' counterparts. From [Compose parity](../maps/0431-compose-parity.md), proposed by
[Compose parity: a yardstick](0432-compose-parity-a-yardstick.md).

## Deliverables

- [x] `@ExperimentalMaterial3Api`, `@ExperimentalFoundationApi`, `@ExperimentalLayoutApi`,
      `@ExperimentalMaterialApi`, `@ExperimentalComposeUiApi` and `@ExperimentalSharedTransitionApi`
      as `@RequiresOptIn` markers nothing requires, in the packages that mirror Compose's.
- [x] `@Preview`, `@PreviewParameter` and `PreviewParameterProvider`, doing nothing (a preview that
      renders is the raven skill's `renderPreview`, not this).
- [x] A test that code using each compiles; the yardstick rerun, the annotations' reach gone.
- [x] Spec section 12: a row saying the annotations are accepted and do nothing.

## As built

Built on 2026-12-10. The markers are `@RequiresOptIn` with Compose's messages and default (error)
level, in the packages mirroring Compose's: `raven.compose.ui` (`ExperimentalComposeUiApi`,
`InternalComposeUiApi`), `raven.compose.ui.res` (`ExperimentalResourceApi`), `raven.compose.foundation`,
`raven.compose.foundation.layout`, `raven.compose.animation`, and `raven.compose.material3` and
`raven.compose.material`, which hold nothing else. `@Preview` takes Compose's Android parameters
and is repeatable; `PreviewParameterProvider` has Compose's `count`. `AnnotationsTest` compiles
each use and runs a previewed composable. The yardstick's rerun: housekeeping from 18.4% of files
to 0.5% (`AndroidUiModes`, `PreviewWrapper`, `ExperimentalMaterial3WindowSizeClassApi` and
`LayoutScopeMarker`, 0.2% or less), files with any gap from 64.2% to 61.7%. How the corpora use
them is in [the sample requirements](../../compose-parity-sample-requirements.md).
