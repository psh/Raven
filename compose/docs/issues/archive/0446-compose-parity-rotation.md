---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: paul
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
[Compose parity: modifiers that draw](0434-compose-parity-modifiers-that-draw.md), which maps
`scale` onto the render transform and leaves rotation here.

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Rotation](../../spec.md#rotation-compose-parity) with
[section 11, change 45](../../spec.md#11-required-raven-changes), and filed as
[Raven: image rotation](../0480-raven-image-rotation.md) (its upstream proposal
[on hold](../on-hold/0481-propose-image-rotation-upstream.md)) and
[Rotation: images, icons and DrawScope](../0482-rotation-images-icons-and-drawscope.md).

- **Images and icons turn, nothing else**: a small Raven change, an image widget's rotation drawn
  with the existing rotated image draw. Chosen over turning every primitive in every backend's
  shaders, with rotated clipping, which costs far more than 0.9% of files justify. Elsewhere
  `rotate` is ignored with a warning, and can grow if real code turns more.
- **`DrawScope.rotate`** with no Raven change: rotated image and text draws, paths turned in their
  SVG, rects and lines as paths.
- **Layout and input unturned**; 3-D rotation out.
