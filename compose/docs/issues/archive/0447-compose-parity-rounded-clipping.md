---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: paul
---

# Compose parity: rounded clipping

## Question

Whether compose-raven's `Modifier.clip(shape)` clips to a rounded rectangle, and what Raven change
it takes. Raven clips only to axis-aligned boxes: the painter's clip is four floats intersected box
by box (`src/render/draw.c`, `src/widget/paint.c`), a `Border` never clips its child, and the only
rounded corners that cut content are an image's own (`Rimage_set_corner_radius`). Until then
`clip(shape)` clips to the bounds and the corners are drawn by the `background` and `border` beside
it, so only content bleeding into a corner shows the difference. Decide whether a subtree clip to a
rounded rectangle (a corner radius on the clip, tested in each backend's shaders) is worth it, how
it composes with nested clips and the render transform, and section 12's row if not. Shapes beyond
rounded rectangles stay with [Compose parity: drawing and colour](0438-compose-parity-drawing-and-colour.md).
From [Compose parity: modifiers that draw](0434-compose-parity-modifiers-that-draw.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Rounded clipping](../../spec.md#rounded-clipping-compose-parity) with
[section 11, change 46](../../spec.md#11-required-raven-changes), and filed as
[Raven: rounded clipping](../0483-raven-rounded-clipping.md) (its upstream proposal
[on hold](../on-hold/0484-propose-rounded-clipping-upstream.md)) and
[Rounded clipping: clip(shape) and Surface](../0485-rounded-clipping-clip-and-surface.md).

- **Worth it**: with `clip` in 12.6% of files, content past a card's corners was the one visible
  difference left. The Raven change: four clip radii in the draw instance, an anti-aliased rounded
  test in each backend's shader, and `Rwidget_set_clip_radii`; 0 by default, so nothing changes.
- **Nesting**: one rounded clip at a time, the innermost, intersected with the box clips; exact
  nesting (a stencil, or a list of clips per shader) wasn't worth it. The render transform scales
  the radii.
- **`Surface(shape)`** clips its content, as Compose's does.
- **Four corners**, start and end mirrored under right-to-left.
