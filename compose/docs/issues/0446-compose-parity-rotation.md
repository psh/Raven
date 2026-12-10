---
status: open
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: null
---

# Compose parity: rotation

## Question

Whether compose-raven offers `Modifier.rotate` and `graphicsLayer`'s `rotationZ`, and what Raven
change it takes. Raven's render transform has no rotation: `rvn_drawlist_transform` rewrites each
primitive's axis-aligned rect, radii, line widths and clip box with a scale and an offset
(`src/render/draw.c`, `src/widget/paint.c`), with no matrix, and only glyphs carry a rotation flag.
An angle needs a per-instance rotation or matrix in the instance format, the shaders of every
backend (Metal, Vulkan, WebGL) and rotated clipping; hit-testing could stay unrotated, as Compose's
`graphicsLayer` keeps layout. Decide whether it is worth that (the yardstick reaches `rotate`
mostly to spin a chevron or a refresh icon; would rotating an image or an icon alone do?), the
shape of the Raven change if so, and section 12's row if not. From
[Compose parity: modifiers that draw](archive/0434-compose-parity-modifiers-that-draw.md), which maps
`scale` onto the render transform and leaves rotation here.
