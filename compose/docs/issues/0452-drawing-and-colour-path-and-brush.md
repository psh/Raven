---
status: open
---

# Drawing and colour: Path and Brush

Build `Path`, `DrawScope.drawPath` and `Brush` as [Drawing and colour](../spec.md#drawing-and-colour-compose-parity) designs them: paths filled and stroked through the same SVG route as `ImageVector`, and solid and linear-gradient brushes for drawing and for `Modifier.background`. The yardstick finds `SolidColor` in 1.3% of files, `Path` in 1.2%, `Brush` in 1.1%. Built after [Drawing and colour: ImageVector](archive/0450-drawing-and-colour-imagevector.md), whose SVG writer it reuses. From [Compose parity: drawing and colour](archive/0438-compose-parity-drawing-and-colour.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Path` in Compose's package: `moveTo`, `lineTo`, `quadraticTo`, `cubicTo`, `arcTo`, the `relative*` forms, `close`, `addRect`, `addOval`, `addRoundRect`, `reset`, `fillType` and `getBounds`.
- [ ] `DrawScope.drawPath(path, color, alpha, style)` and `drawPath(path, brush, alpha, style)`, `Fill` or `Stroke(width, miter, cap, join)` (`StrokeJoin` added beside `StrokeCap`), through the SVG writer; the texture cached until the path, the paint or the scale changes, and freed with the canvas.
- [ ] `Brush`: `SolidColor`, `Brush.verticalGradient`, `horizontalGradient` and `linearGradient` (colours or colour stops, their start and end, `TileMode.Clamp`). Drawn by the SVG route or a shader: compare the two for sharpness and banding, and record the choice in the spec.
- [ ] `drawRect`, `drawRoundRect`, `drawCircle` and `drawPath` take a `Brush`; `Modifier.background(brush, shape)` draws in a decoration as `drawBehind` does, in the chain's order.
- [ ] Spec section 12: the row "`Canvas` has no `Path`…" replaced by one for what stays out (`PathEffect`, `PathOperation`, `clipPath`, `drawIntoCanvas`, `nativeCanvas`), and a row for `radialGradient`, `sweepGradient` and `ShaderBrush`.
- [ ] Proved by the yardstick: `Path`, `Brush`, `SolidColor` and `verticalGradient` out of the gaps, and how the corpora use it (a corpus file drawing a path or a gradient, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
