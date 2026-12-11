---
status: closed
---

# Drawing and colour: Path and Brush

Build `Path`, `DrawScope.drawPath` and `Brush` as [Drawing and colour](../../spec.md#drawing-and-colour-compose-parity) designs them: paths filled and stroked through the same SVG route as `ImageVector`, and solid and linear-gradient brushes for drawing and for `Modifier.background`. The yardstick finds `SolidColor` in 1.3% of files, `Path` in 1.2%, `Brush` in 1.1%. Built after [Drawing and colour: ImageVector](0450-drawing-and-colour-imagevector.md), whose SVG writer it reuses. From [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Path` in Compose's package: `moveTo`, `lineTo`, `quadraticTo`, `cubicTo`, `arcTo`, the `relative*` forms, `close`, `addRect`, `addOval`, `addRoundRect`, `reset`, `fillType` and `getBounds`.
- [x] `DrawScope.drawPath(path, color, alpha, style)` and `drawPath(path, brush, alpha, style)`, `Fill` or `Stroke(width, miter, cap, join)` (`StrokeJoin` added beside `StrokeCap`), through the SVG writer; the texture cached until the path, the paint or the scale changes, and freed with the canvas.
- [x] `Brush`: `SolidColor`, `Brush.verticalGradient`, `horizontalGradient` and `linearGradient` (colours or colour stops, their start and end, `TileMode.Clamp`). Drawn by the SVG route or a shader: compare the two for sharpness and banding, and record the choice in the spec.
- [x] `drawRect`, `drawRoundRect`, `drawCircle` and `drawPath` take a `Brush`; `Modifier.background(brush, shape)` draws in a decoration as `drawBehind` does, in the chain's order.
- [x] Spec section 12: the row "`Canvas` has no `Path`…" replaced by one for what stays out (`PathEffect`, `PathOperation`, `clipPath`, `drawIntoCanvas`, `nativeCanvas`), and a row for `radialGradient`, `sweepGradient` and `ShaderBrush`.
- [x] Proved by the yardstick: `Path`, `Brush`, `SolidColor` and `verticalGradient` out of the gaps, and how the corpora use it (a corpus file drawing a path or a gradient, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

Built on 2026-12-10; [spec section 6](../../spec.md#drawing-and-colour-compose-parity) has the
*As built* note. *The comparison*: the SVG route was built and the shader route wasn't, so the two
were not compared by eye for sharpness and banding (the tests run headless); the spec says so.
Beside the ticket, `clipRect` became an extension, as Compose's, since an import of it by name
didn't compile. `translate`, `inset` and `withTransform` wait with
[Rotation: images, icons and DrawScope](../0482-rotation-images-icons-and-drawscope.md), as they
need the same transform under every draw. Tests: `PathTest` (ui, 4) and `PathDrawingTest`
(foundation, 2: shapes kept and freed, a brush background). Every module's suite passes but
`TouchSettingsTest`'s flick under the full parallel run. The yardstick's rerun: drawing and colour
from 20.6% of files (14.2% after this stage, the rest mostly the bundled icons), files with any
gap to 59.3%. How the corpora use them is in [the sample requirements](../../compose-parity-sample-requirements.md).
