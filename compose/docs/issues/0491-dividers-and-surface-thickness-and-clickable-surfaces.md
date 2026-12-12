---
status: open
---

# Dividers and Surface: thickness and clickable surfaces

Build `HorizontalDivider(thickness)` and `VerticalDivider(thickness)`, and `Surface`'s `onClick`, `selected` and `checked` overloads, as [Dividers and Surface](../spec.md#dividers-and-surface-compose-parity) designs them. The yardstick finds `thickness` in 3.8% of files and `Surface(onClick, tonalElevation)` in 1.3%. Built after [Raven: separator thickness](archive/0489-raven-separator-thickness.md) and [Interaction: selectable, toggleable and semantics](archive/0468-interaction-selectable-toggleable-and-semantics.md), whose modifiers the overloads use. From [Compose parity: dividers and Surface](archive/0486-compose-parity-dividers-and-surface.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `HorizontalDivider(modifier, thickness = 1.dp, color)` and `VerticalDivider(…)` through `Rseparator_set_thickness`; `DividerDefaults.Thickness` and `DividerDefaults.color`.
- [ ] `Surface(onClick, modifier, enabled, shape, color, contentColor, tonalElevation, shadowElevation, border, interactionSource) { }`, `Surface(selected, onClick, …)` and `Surface(checked, onCheckedChange, …)`: clickable, selectable or toggleable with their roles, the default indication and the source; `tonalElevation` taken and ignored on every `Surface`.
- [ ] Tests: a thick divider's size, a clickable `Surface` clicked through the test API with its role and its hover shade, a selected and a checked one.
- [ ] Spec section 12: a row for `tonalElevation` ignored.
- [ ] Proved by the yardstick: `HorizontalDivider`'s and `Surface`'s restricted uses out of the gaps.
