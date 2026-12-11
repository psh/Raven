---
status: open
---

# Compose parity: small fills

Values and helpers with Compose's own definitions that compose-raven lacks: `Dp.Hairline`, the
named colours (`Color.Magenta`, `Cyan`, `LightGray` and the rest), `lerp` (colour, `Dp`, `Offset`)
and `Color.luminance`, `Size.Unspecified`, `Dp.coerceIn` and `coerceAtMost`, `toSize`,
`CornerRadius` and `RoundRect`, and `PaddingValues`' arithmetic (`calculateStartPadding`,
`calculateEndPadding`, `plus`, `minus`, `copy`, `coerceAtMost`), moved here by
[Compose parity: layout, arrangements and sizes](archive/0433-compose-parity-layout-arrangements-and-sizes.md). The yardstick finds them in 12% of files. Nothing to design. From
[Compose parity](maps/0431-compose-parity.md), proposed by
[Compose parity: a yardstick](archive/0432-compose-parity-a-yardstick.md).

## Deliverables

- [ ] Each, with Compose's definition, where Compose puts it; `CornerRadius` and `RoundRect` only
      as values (nothing draws them until [Compose parity: drawing and colour](archive/0438-compose-parity-drawing-and-colour.md)).
- [ ] Tests of the arithmetic (`lerp`, `luminance`, the `coerce` helpers, `PaddingValues`' arithmetic under right-to-left); the yardstick rerun.
