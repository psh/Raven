---
status: closed
---

# Drawing and colour: LocalContentColor

Build `LocalContentColor` as [Drawing and colour](../../spec.md#drawing-and-colour-compose-parity) designs it: a composition local that always reads as a real colour, and that colours the `Text`s and `Icon`s below only when an ancestor provides it, leaving Raven's own text colour (with hover, pressing and the disabled fade) where none does. The yardstick finds it in about 3.5% of files. From [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `LocalContentColor` in Compose's package. Reading it gives the provided colour, else `RavenTheme.colors.text`, recomposing when the theme changes.
- [x] Providing it, by `CompositionLocalProvider`, `Surface(contentColor)` or a button's content (its `contentColor`), colours the `Text`s and `Icon`s below that have no colour of their own. Where none is provided they follow Raven's text colour as now. Tests for both, and for a nested provider winning.
- [x] A disabled button's provided content colour still fades: check it, and make it so if it doesn't.
- [x] Spec section 12: the row "`ColorFilter.textColor()`… there is no `LocalContentColor`" replaced by one for the difference kept (no content colour provided means Raven's text colour, with its states); the `Icon` tint row checked against what is built.
- [x] Proved by the yardstick: `LocalContentColor` out of the gaps, and how the corpora use it (a corpus file that reads it, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

Built on 2026-12-10; [spec section 6](../../spec.md#drawing-and-colour-compose-parity) has the
*As built* note. A disabled button's content colour fades because it is left to Raven, which
fades it (checked: a disabled button's content reads its colour, and a `Text` there is given none).
Tests: `ContentColorTest` (foundation, 2). Every module's suite passes but `TouchSettingsTest`'s
flick under the full parallel run, as before. The yardstick's rerun finds `LocalContentColor` in
Material's packages; it still lists `LocalContentColor.current`, whose `current` is the Compose
runtime's, which it doesn't index.
