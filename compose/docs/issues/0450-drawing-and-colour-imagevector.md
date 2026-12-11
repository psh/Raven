---
status: open
---

# Drawing and colour: ImageVector

Build `ImageVector` as [Drawing and colour](../spec.md#drawing-and-colour-compose-parity) designs it: Compose's type and builders, drawn by writing the vector out as SVG text for Raven's SVG reader, and taken by `Icon` and `Image`. The yardstick finds `Icon(imageVector)` in 5.9% of files and `ImageVector` in 4.5%. No Raven change. From [Compose parity: drawing and colour](archive/0438-compose-parity-drawing-and-colour.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `ImageVector` in Compose's package: `ImageVector.Builder` (`name`, `defaultWidth`, `defaultHeight`, `viewportWidth`, `viewportHeight`, `autoMirror`), `addPath`, `addGroup`/`clearGroup` (rotation, pivot, scale, translation, clip path data), the `path { }` builder with every `PathBuilder` command (absolute and relative), `PathNode`, `PathFillType`, `StrokeCap`/`StrokeJoin`, and `materialIcon(name, autoMirror) { }` / `materialPath { }`.
- [ ] An SVG writer: vector to SVG text, groups as `<g transform>`, fills and strokes with their alpha, `fill-rule` from the fill type. Tested against fixtures, including an icon lifted from a corpus.
- [ ] `rememberVectorPainter(imageVector)`: a `Painter` whose texture comes from `Rtexture_create_from_svg` at the window's scale, drawn again when the scale changes (`RavenUiScale`, a move to another screen), and freed with the painter.
- [ ] `Icon(imageVector, contentDescription, modifier, tint)`: every fill and stroke written as `currentColor`, so the icon takes the content colour and follows hover, pressing and the disabled fade as a `painterResource` icon does; a given `tint` as now. `Image(imageVector, …)` keeps the vector's own colours.
- [ ] `autoMirror` mirrors the vector under right-to-left.
- [ ] Spec section 12: the rows "No `ImageVector` and no bundled icons…" and "No `ImageVector` or vector drawing…" replaced by a row for bundled icons being absent ([Compose parity: Material Icons](on-hold/0449-compose-parity-material-icons.md)) and one for `vectorResource`.
- [ ] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, `ImageVector` and `Icon(imageVector)` out of the gaps, and how the corpora use it (a corpus file that builds its own `ImageVector`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
