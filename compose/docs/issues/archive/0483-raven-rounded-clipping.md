---
status: open
---

# Raven: rounded clipping

Make [spec section 11, change 46](../spec.md#11-required-raven-changes) on `compose-raven`: a clip with four corner radii in the draw instance and every backend's shader, and `Rwidget_set_clip_radii` so a clipping widget cuts its subtree to its rounded bounds. It gives compose-raven `Modifier.clip(RoundedCornerShape | CircleShape)` and `Surface(shape)` clipping their content ([Rounded clipping](../spec.md#rounded-clipping-compose-parity)). **Nothing changes by default** (radii 0). From [Compose parity: rounded clipping](archive/0447-compose-parity-rounded-clipping.md), on [Compose parity](maps/0431-compose-parity.md).

## The API

```c
/* raven_backend.h, RDrawInstance */
float clip_radii[4];   /* top-left, top-right, bottom-right, bottom-left of `clip`; 0: square, as now */

/** @brief A clipping widget (Rwidget_set_clipping) cuts its subtree to its bounds rounded by these radii. Default 0. */
RAVEN_API void Rwidget_set_clip_radii(Rid widget, float tl, float tr, float br, float bl);
```

## Deliverables

- [ ] `clip_radii` in `RDrawInstance`, the painter's clip stack keeping one rounded clip (the innermost) intersected with the box clips, its radii scaled by the render transform, in `src/render/draw.c` and `src/widget/paint.c`.
- [ ] The rounded test in the fragment shaders of Metal, Vulkan and WebGL, anti-aliased like the primitives' own corners, for every primitive kind (glass, blur and shaders included); the null backend ignores it.
- [ ] `Rwidget_set_clip_radii`, its XML attribute `clipRadius` (one or four values), and the inspector showing it.
- [ ] C tests: headless pixels of a rounded clip over an image and a coloured child, nested rounded clips (the inner cutting), a scaled render transform, and radii 0 drawing exactly as before; `RAVEN_GPU_TESTS=1` runs on each backend there is hardware for.
- [ ] The bindings regenerated, and the reference's entries; the backend struct's change noted for third-party backends.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 46.
- [ ] [Propose rounded clipping upstream](on-hold/0484-propose-rounded-clipping-upstream.md) stays on hold.
