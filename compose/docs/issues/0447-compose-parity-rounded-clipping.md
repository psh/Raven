---
status: open
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: null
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
rounded rectangles stay with [Compose parity: drawing and colour](archive/0438-compose-parity-drawing-and-colour.md).
From [Compose parity: modifiers that draw](archive/0434-compose-parity-modifiers-that-draw.md).
