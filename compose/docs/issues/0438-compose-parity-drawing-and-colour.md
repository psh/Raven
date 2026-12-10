---
status: open
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: null
---

# Compose parity: drawing and colour

## Question

How compose-raven offers Compose's drawing and content colour: `Path` in `Canvas` and `DrawScope` (today Raven's cubic curves and triangles), `ImageVector` (today an SVG file is rasterised), any `Shape` beyond rounded rectangles (`CutCornerShape`, `GenericShape`), and `LocalContentColor`, which `Icon` and `Text` follow in Compose. The yardstick puts icons first: `ImageVector`, `Icon(imageVector)`, a way to the material-icons sets and `vectorResource`, with `LocalContentColor`; then `Brush` and gradients and `Path`; "any `Shape`" can wait (`GenericShape` and `CutCornerShape` reached nowhere). Settled after the modifiers that draw, as `clip(shape)` and `background(shape)` take the same shapes. From [Compose parity](0431-compose-parity.md).
