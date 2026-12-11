---
status: closed
---

# Drawing and colour: ImageVector

Build `ImageVector` as [Drawing and colour](../../spec.md#drawing-and-colour-compose-parity) designs it: Compose's type and builders, drawn by writing the vector out as SVG text for Raven's SVG reader, and taken by `Icon` and `Image`. The yardstick finds `Icon(imageVector)` in 5.9% of files and `ImageVector` in 4.5%. No Raven change. From [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `ImageVector` in Compose's package: `ImageVector.Builder` (`name`, `defaultWidth`, `defaultHeight`, `viewportWidth`, `viewportHeight`, `autoMirror`), `addPath`, `addGroup`/`clearGroup` (rotation, pivot, scale, translation, clip path data), the `path { }` builder with every `PathBuilder` command (absolute and relative), `PathNode`, `PathFillType`, `StrokeCap`/`StrokeJoin`, and `materialIcon(name, autoMirror) { }` / `materialPath { }`.
- [x] An SVG writer: vector to SVG text, groups as `<g transform>`, fills and strokes with their alpha, `fill-rule` from the fill type. Tested against fixtures, including an icon lifted from a corpus. *As done*: an icon of the test's own, written as Material's are (no corpus code comes into the repository).
- [x] `rememberVectorPainter(imageVector)`: a `Painter` whose texture comes from `Rtexture_create_from_svg` at the window's scale, drawn again when the scale changes (`RavenUiScale`, a move to another screen), and freed with the painter.
- [x] `Icon(imageVector, contentDescription, modifier, tint)`: every fill and stroke written as `currentColor`, so the icon takes the content colour and follows hover, pressing and the disabled fade as a `painterResource` icon does; a given `tint` as now. `Image(imageVector, …)` keeps the vector's own colours.
- [x] `autoMirror` mirrors the vector under right-to-left.
- [x] Spec section 12: the rows "No `ImageVector` and no bundled icons…" and "No `ImageVector` or vector drawing…" replaced by a row for bundled icons being absent ([Compose parity: Material Icons](../on-hold/0449-compose-parity-material-icons.md)) and one for `vectorResource`.
- [x] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, `ImageVector` and `Icon(imageVector)` out of the gaps, and how the corpora use it (a corpus file that builds its own `ImageVector`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

Built on 2026-12-10; [spec section 6](../../spec.md#drawing-and-colour-compose-parity) has the
*As built* note. `Rtexture_create_from_svg` at scale 0 already redraws at the size and density
shown, so `rememberVectorPainter` needs no density tracking of its own. Tests: `VectorSvgTest`
(ui, 6: every command, numbers, groups, clips, paints, `currentColor`, tint and mirror) and
`ImageVectorTest` (foundation, 3: sizes, both textures drawn by Raven, the colour one not in
`currentColor` and the mask in it, textures freed, mirrored right to left). Every module's suite
passes but `TouchSettingsTest`'s flick under the full parallel run, as before. The yardstick's
rerun: `ImageVector`, `Icon(imageVector)` and `rememberVectorPainter` are out of the gaps; drawing
and colour from 20.6% of files to the bundled icons, `LocalContentColor`, `Path` and `Brush`, and
files with any gap from 60.9% to 59.8%. `materialIcon` and `materialPath` still show as missing
because the scanner counts every `material.icons` name as a bundled icon. *Found*: `vectorResource`
reaches 2.4% of files, where [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md)
said no corpus used it; corrected in the spec, for a decision of its own.
