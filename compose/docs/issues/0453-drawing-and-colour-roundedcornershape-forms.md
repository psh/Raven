---
status: open
---

# Drawing and colour: RoundedCornerShape's forms

Add `RoundedCornerShape`'s size and percent forms as [Drawing and colour](../spec.md#drawing-and-colour-compose-parity) designs them, a percentage of the shorter side resolved when the shape is drawn at its size. The yardstick finds them in 1.7% of files. From [Compose parity: drawing and colour](archive/0438-compose-parity-drawing-and-colour.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `RoundedCornerShape(size: Dp)`, `RoundedCornerShape(percent: Int)` and `RoundedCornerShape(topStartPercent, topEndPercent, bottomEndPercent, bottomStartPercent)`, with Compose's defaults.
- [ ] Percentages resolved against the shorter side wherever a shape is drawn (`Surface`, `background`, `border`, `shadow`, `clip` on `Image`), again when the size changes; 50 percent matching `CircleShape`.
- [ ] Spec section 12: a row for `GenericShape`, `CutCornerShape` and an app's own `Shape` being absent (`Shape` stays sealed).
- [ ] Proved by the yardstick: `RoundedCornerShape`'s restricted uses out of the gaps.
