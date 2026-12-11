---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: paul
---

# Compose parity: drawing and colour

## Question

How compose-raven offers Compose's drawing and content colour: `Path` in `Canvas` and `DrawScope` (today Raven's cubic curves and triangles), `ImageVector` (today an SVG file is rasterised), any `Shape` beyond rounded rectangles (`CutCornerShape`, `GenericShape`), and `LocalContentColor`, which `Icon` and `Text` follow in Compose. The yardstick puts icons first: `ImageVector`, `Icon(imageVector)`, a way to the material-icons sets and `vectorResource`, with `LocalContentColor`; then `Brush` and gradients and `Path`; "any `Shape`" can wait (`GenericShape` and `CutCornerShape` reached nowhere). Settled after the modifiers that draw, as `clip(shape)` and `background(shape)` take the same shapes. From [Compose parity](../maps/0431-compose-parity.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Drawing and colour](../../spec.md#drawing-and-colour-compose-parity), with
**content colour** added to `compose/GLOSSARY.md`, and filed as
[Drawing and colour: ImageVector](../0450-drawing-and-colour-imagevector.md),
[Drawing and colour: LocalContentColor](../0451-drawing-and-colour-localcontentcolor.md),
[Drawing and colour: Path and Brush](../0452-drawing-and-colour-path-and-brush.md) and
[Drawing and colour: RoundedCornerShape's forms](../0453-drawing-and-colour-roundedcornershape-forms.md),
in that order.

- **`ImageVector`**, Compose's type and builders (`materialIcon` and `materialPath` included),
  drawn by writing it out as SVG text for `Rtexture_create_from_svg`: anti-aliased, sharp at any
  scale, and for `Icon` in `currentColor`, so it takes the content colour with Raven's hover,
  pressed and disabled states. Chosen over splitting shapes into triangles, which gives no
  anti-aliasing and no tint that follows the states. No Raven change. No `vectorResource`.
- **No bundled icons**: the user ruled `Icons.*` out for now with Material 3, though it reaches
  10.9%; [Compose parity: Material Icons](../on-hold/0449-compose-parity-material-icons.md) is
  on hold beside [Compose parity: Material 3](../on-hold/0439-compose-parity-material-3.md),
  and can be built apart from it. Icons and resources' "no bundled icons" stands.
- **`LocalContentColor`** always reads as a real colour (provided, else the theme's text colour),
  and colours `Text` and `Icon` only when provided; otherwise they follow Raven's text colour
  where they sit, as now.
- **`Path` and `drawPath`**, filled and stroked, by the same SVG route; `PathEffect`,
  `PathOperation`, `clipPath` and `drawIntoCanvas` stay out.
- **`Brush`**: `SolidColor` and the linear gradients only; radial, sweep and shader brushes stay
  out.
- **Shapes**: only `RoundedCornerShape`'s size and percent forms; `GenericShape`, `CutCornerShape`
  and an app's own `Shape` stay out, `Shape` sealed, as no corpus reaches them.
