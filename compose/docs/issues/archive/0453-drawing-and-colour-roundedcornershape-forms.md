---
status: closed
---

# Drawing and colour: RoundedCornerShape's forms

Add `RoundedCornerShape`'s size and percent forms as [Drawing and colour](../../spec.md#drawing-and-colour-compose-parity) designs them, a percentage of the shorter side resolved when the shape is drawn at its size. The yardstick finds them in 1.7% of files. From [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `RoundedCornerShape(size: Dp)`, `RoundedCornerShape(percent: Int)` and `RoundedCornerShape(topStartPercent, topEndPercent, bottomEndPercent, bottomStartPercent)`, with Compose's defaults.
- [x] Percentages resolved against the shorter side wherever a shape is drawn (`Surface`, `background`, `border`, `shadow`, `clip` on `Image`), again when the size changes; 50 percent matching `CircleShape`.
- [x] Spec section 12: a row for `GenericShape`, `CutCornerShape` and an app's own `Shape` being absent (`Shape` stays sealed).
- [x] Proved by the yardstick: `RoundedCornerShape`'s restricted uses out of the gaps.

## As built

Built on 2026-12-10; [spec section 6](../../spec.md#drawing-and-colour-compose-parity) has the
*As built* note. `RoundedCornerShape`'s corner properties are now `CornerSize`s, as Compose's are;
the five places that read them go through `applyShapeCorners`, and a warning prints a corner as
its length or percentage. Tests: `GraphicsTest` (ui: the forms resolved, `CircleShape`) and
`CornerPercentTest` (foundation: a `Surface` and a decoration at their size, and again after a
resize). Every module's suite passes. The yardstick's rerun (its corpora now kept in
`~/.cache/compose-yardstick`): `RoundedCornerShape` no longer restricted, files with any gap from
59.8% to 59.5%. How the corpora use it is in [the sample requirements](../../compose-parity-sample-requirements.md).
