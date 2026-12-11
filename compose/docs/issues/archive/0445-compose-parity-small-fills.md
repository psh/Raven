---
status: closed
---

# Compose parity: small fills

Values and helpers with Compose's own definitions that compose-raven lacks: `Dp.Hairline`, the
named colours (`Color.Magenta`, `Cyan`, `LightGray` and the rest), `lerp` (colour, `Dp`, `Offset`)
and `Color.luminance`, `Size.Unspecified`, `Dp.coerceIn` and `coerceAtMost`, `toSize`,
`CornerRadius` and `RoundRect`, and `PaddingValues`' arithmetic (`calculateStartPadding`,
`calculateEndPadding`, `plus`, `minus`, `copy`, `coerceAtMost`), moved here by
[Compose parity: layout, arrangements and sizes](0433-compose-parity-layout-arrangements-and-sizes.md). The yardstick finds them in 12% of files. Nothing to design. From
[Compose parity](../maps/0431-compose-parity.md), proposed by
[Compose parity: a yardstick](0432-compose-parity-a-yardstick.md).

## Deliverables

- [x] Each, with Compose's definition, where Compose puts it; `CornerRadius` and `RoundRect` only
      as values (nothing draws them until [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md)).
- [x] Tests of the arithmetic (`lerp`, `luminance`, the `coerce` helpers, `PaddingValues`' arithmetic under right-to-left); the yardstick rerun.

## As built

Built on 2026-12-10, each with Compose's definition where Compose puts it (in compose-raven's
mirror of the package): `Dp.Hairline`, `coerceIn`/`coerceAtLeast`/`coerceAtMost`, `max`, `min`
and `lerp` on `Dp`; `TextUnit`'s `times`, `div`, `unaryMinus` and `lerp`; `IntSize.toSize`;
`Density(density, fontScale)` with `fontScale` (1 unless given); the colours `DarkGray`,
`LightGray`, `Cyan` and `Magenta`, `Color.copy`, `Color.hsl` and `hsv`, `lerp` (in Oklab, as
Compose's), `luminance` and `compositeOver`; `Size.Unspecified`, `Offset.Unspecified` with
`isSpecified`/`isUnspecified`, `lerp` on both; `CornerRadius` and `RoundRect` (with Compose's
`cornerRadius` and `radiusX`/`radiusY` factories) as values; `PaddingValues`' `calculateLeft`/
`Right`/`Top`/`BottomPadding` and Foundation's `calculateStartPadding`/`calculateEndPadding`.
`Color.copy` (154 uses) was found missing by hand: the scan sees members only on a known receiver.
Left out as the apps' own extensions, not Compose's: `PaddingValues.copy`, `plus`, `minus` and
`coerceAtMost`, `TextUnit.minus`, `Offset.toPt`, `distanceTo` and `asSvgOffset`, `Dp.asEm`,
`Color.toArgbHex` and `Size.isInfinite`. `Dp.VisibilityThreshold` is
[Animation: infinite transitions and fills](../0472-animation-infinite-transitions-and-fills.md)'s;
`Constraints.constrainWidth`/`constrainHeight` (0.1%) are left. Tests: `SmallFillsTest` (ui, 7)
and `PaddingValuesTest` (foundation). The yardstick's rerun: small fills from 11.5% of files to
2.0%, files with any gap from 61.7% to 60.9%. How the corpora use them is in
[the sample requirements](../../compose-parity-sample-requirements.md).
