---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: dividers and Surface

## Question

How compose-raven's own `HorizontalDivider`, `VerticalDivider` and `Surface` take the parameters the Material count found, with Material 3 itself on hold: `HorizontalDivider(thickness)` (3.8% of files, 112 uses, the largest single restricted gap left) and `VerticalDivider(thickness)` (0.3%), and `Surface(onClick)` and `Surface(tonalElevation)` (1.3% together). What Raven's divider widget can draw thicker (a size, a metric, a style), whether a clickable `Surface` is `Surface` with `clickable` and the new default indication ([Interaction and semantics](../../spec.md#interaction-and-semantics-compose-parity)) or Compose's `Surface(onClick, enabled, interactionSource)` overload, and what `tonalElevation` means without Material's tonal palette (ignored, or a raised surface colour). From [Compose parity](../maps/0431-compose-parity.md), graduated from its fog.

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 8, Dividers and Surface](../../spec.md#dividers-and-surface-compose-parity) with
[section 11, change 47](../../spec.md#11-required-raven-changes), and filed as
[Raven: separator thickness](../0489-raven-separator-thickness.md) (its upstream proposal
[on hold](../on-hold/0490-propose-separator-thickness-upstream.md)) and
[Dividers and Surface: thickness and clickable surfaces](../0491-dividers-and-surface-thickness-and-clickable-surfaces.md).

- **Divider thickness**: a tiny Raven change, the separator's thickness, 1 by default. Chosen over
  a filled box in the separator colour, which would lose the role and the subtree theme.
- **`Surface`'s clickable, selectable and checkable overloads** as Compose's, on the interaction
  design's modifiers and default indication. No Raven change.
- **`tonalElevation`** taken and ignored: no tonal palette without Material 3.
