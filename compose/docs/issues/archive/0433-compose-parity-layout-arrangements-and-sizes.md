---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: layout, arrangements and sizes

## Question

How compose-raven offers Compose's arrangements and sizing modifiers: `Arrangement.Center`, `End`, `Bottom`, `SpaceBetween`, `SpaceAround` and `SpaceEvenly` on `Row`, `Column`, `FlowRow` and the lazy layouts; `fillMaxWidth(fraction)` and its kin; `aspectRatio`, `wrapContentSize`, `requiredSize` and its kin; `zIndex`; and, from the yardstick, `weight(fill)`, `matchParentSize` and `FlowRow`'s second arrangement. By reach, `aspectRatio`, `fillMax*(fraction)`, the missing arrangements, `weight(fill)` and `matchParentSize` come first; `required*`, `zIndex`, `SpaceAround` and `Bottom` are barely reached (candidates to rule out). What Raven's panels already do (alignment, justification, spacing), what needs a Raven change, and how section 12's rows on `fillMax*` along a main axis behaving as `weight(1f)` resolve. From [Compose parity](../maps/0431-compose-parity.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Layout, arrangements and sizes](../../spec.md#layout-arrangements-and-sizes-compose-parity)
with [section 11, change 41](../../spec.md#11-required-raven-changes), with **size layer** added to
`compose/GLOSSARY.md`, and filed as
[Raven: justify, line spacing and slot sizes](../0454-raven-justify-line-spacing-and-slot-sizes.md)
(its upstream proposal [on hold](../on-hold/0455-propose-justify-line-spacing-and-slot-sizes-upstream.md)),
[Layout: arrangements, fractions and weights](../0456-layout-arrangements-fractions-and-weights.md)
and [Layout: size layers](../0457-layout-size-layers.md).

- **Raven changes default to what Raven does now** (the user's rule): every new setting's default
  leaves existing layouts, XML and bindings as they are.
- **Arrangements**: all of Compose's, as a Raven **justify** on VBox, HBox and each WrapBox line,
  placing the room the fill slots leave. Chosen over hidden spacer widgets, which would be more
  children for tests and screen readers to skip. `SpaceAround` and `Bottom` come along at no cost.
- **`FlowRow`**: a Raven line spacing and line alignment, for `verticalArrangement` and
  `itemVerticalAlignment`.
- **`fillMax*(fraction)`**: a Raven slot fraction of the panel. On a main axis, 1 stays
  `weight(1f)`, so section 12's row on that stays, and a smaller fraction is a share of the panel,
  not of the space left.
- **`weight(fill = false)`**: a Raven loose fill slot, so the siblings after it sit where Compose
  puts them.
- **`matchParentSize`**: a Raven overlay slot left out of measuring, so it never grows the `Box`.
- **`wrapContentSize` and `aspectRatio`**: size layers in the chain, as decorations are, the
  latter Raven's SizeBox. No Raven change.
- **Ruled out**, each a section 12 row (none passes 0.2%): `requiredSize` and kin, `zIndex`,
  `Box(propagateMinConstraints)`, `alignBy`/`FirstBaseline`, `defaultMinSize`.
- **Moved**: `PaddingValues`' arithmetic to
  [Compose parity: small fills](../0445-compose-parity-small-fills.md), `asPaddingValues` to
  [Compose parity: a zero-insets WindowInsets](0442-compose-parity-a-zero-insets-windowinsets.md).
