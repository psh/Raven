---
status: closed
---

# Dividers and Surface: thickness and clickable surfaces

Build `HorizontalDivider(thickness)` and `VerticalDivider(thickness)`, and `Surface`'s `onClick`, `selected` and `checked` overloads, as [Dividers and Surface](../../spec.md#dividers-and-surface-compose-parity) designs them. The yardstick finds `thickness` in 3.8% of files and `Surface(onClick, tonalElevation)` in 1.3%. Built after [Raven: separator thickness](0489-raven-separator-thickness.md) and [Interaction: selectable, toggleable and semantics](0468-interaction-selectable-toggleable-and-semantics.md), whose modifiers the overloads use. From [Compose parity: dividers and Surface](0486-compose-parity-dividers-and-surface.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `HorizontalDivider(modifier, thickness = 1.dp, color)` and `VerticalDivider(…)` through `Rseparator_set_thickness`; `DividerDefaults.Thickness` and `DividerDefaults.color`.
- [x] `Surface(onClick, modifier, enabled, shape, color, contentColor, tonalElevation, shadowElevation, border, interactionSource) { }`, `Surface(selected, onClick, …)` and `Surface(checked, onCheckedChange, …)`: clickable, selectable or toggleable with their roles, the default indication and the source; `tonalElevation` taken and ignored on every `Surface`.
- [x] Tests: a thick divider's size, a clickable `Surface` clicked through the test API with its role and its hover shade, a selected and a checked one.
- [x] Spec section 12: a row for `tonalElevation` ignored.
- [x] Proved by the yardstick: `HorizontalDivider`'s and `Surface`'s restricted uses out of the gaps.

## As built

- **Dividers**:
  - `HorizontalDivider(modifier, thickness = DividerDefaults.Thickness, color)` and `VerticalDivider` go through `Rseparator_set_thickness`. Every existing caller passed `color` by name, so inserting `thickness` broke none.
  - `Dp.Hairline` (0), the corpora's most common thickness (99 uses, against 22 of `1.dp`), is Raven's one-unit line (section 12). A negative thickness throws.
  - `DividerDefaults.color` is the theme's separator colour as read. The default stays `Color.Unspecified`, which follows a change of theme.
- **`Surface`**:
  - Parameters reordered to Compose's (`tonalElevation`, `shadowElevation`, `border`), ahead of the `effect` ones. Every caller names them, so none changed.
  - `tonalElevation` is taken and ignored on every `Surface` (section 12).
  - The `onClick`, `selected` and `checked` overloads are a `Surface` with a clickable (button, tab and checkbox roles) and the selected or toggleable semantics, emitting into `interactionSource`.
- **The shade's shape**: `IndicationShadeElement` gained a `shape`, applied to the shade's corners with `applyShapeCorners`. Through an internal `clickableShaped`, a clickable `Surface`'s hover and press shade has the `Surface`'s corners instead of a rectangle over them.
- **Tests**: `SurfaceAndDividerTest` has 4:
  - thin, 4-unit, hairline and vertical dividers;
  - a clickable `Surface`: clicked, its button role, its shade's 12-unit corners and its hover shade;
  - selected `Surface` tabs;
  - a checked `Surface`, toggled, then disabled.

  The full compose run: 1,272 tests, none failing.
- **Yardstick**: `HorizontalDivider`, `VerticalDivider` and `Surface` (Material 3's and Material's) are present with all their uses; files with any gap 49.4% → 48.9%.
