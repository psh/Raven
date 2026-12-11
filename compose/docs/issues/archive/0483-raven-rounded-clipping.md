---
status: closed
---

# Raven: rounded clipping

Make [spec section 11, change 46](../../spec.md#11-required-raven-changes) on `compose-raven`: a clip with four corner radii in the draw instance and every backend's shader, and `Rwidget_set_clip_radii` so a clipping widget cuts its subtree to its rounded bounds. It gives compose-raven `Modifier.clip(RoundedCornerShape | CircleShape)` and `Surface(shape)` clipping their content ([Rounded clipping](../../spec.md#rounded-clipping-compose-parity)). **Nothing changes by default** (radii 0). From [Compose parity: rounded clipping](0447-compose-parity-rounded-clipping.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
/* raven_backend.h, RDrawInstance */
float clip_radii[4];   /* top-left, top-right, bottom-right, bottom-left of `clip`; 0: square, as now */

/** @brief A clipping widget (Rwidget_set_clipping) cuts its subtree to its bounds rounded by these radii. Default 0. */
RAVEN_API void Rwidget_set_clip_radii(Rid widget, float tl, float tr, float br, float bl);
```

## Deliverables

- [x] `clip_radii` in `RDrawInstance`, the painter's clip stack keeping one rounded clip (the innermost) intersected with the box clips, its radii scaled by the render transform, in `src/render/draw.c` and `src/widget/paint.c`.
- [x] The rounded test in the fragment shaders of Metal, Vulkan and WebGL, anti-aliased like the primitives' own corners, for every primitive kind (glass, blur and shaders included); the null backend ignores it.
- [x] `Rwidget_set_clip_radii`, its XML attribute `clipRadius` (one or four values), and the inspector showing it.
- [x] C tests: headless pixels of a rounded clip over an image and a coloured child, nested rounded clips (the inner cutting), a scaled render transform, and radii 0 drawing exactly as before; `RAVEN_GPU_TESTS=1` runs on each backend there is hardware for.
- [x] The bindings regenerated, and the reference's entries; the backend struct's change noted for third-party backends.
- [x] One commit on `compose-raven` (`9eeb0d20`); its hash in spec section 11, change 46.
- [x] [Propose rounded clipping upstream](../on-hold/0484-propose-rounded-clipping-upstream.md) stays on hold.

## As built

- `RDrawInstance` gains two fields after `flags`, so the old ones keep their offsets: `round_clip[4]`, the innermost rounded clip's box in pixels, and `clip_radii[4]`. The instance is 112 bytes now, not 80. A separate box was needed because the box clip (`clip`) is the intersection of every clip around, which is smaller than the rounded one whenever an outer clip cuts into it, so its corners would be in the wrong place. `docs/ARCHITECTURE.md` says what a backend of its own must do: take the new stride, and ignore the fields or honour them.
- The painter keeps `round_clip` and `round_radii` beside `clip`; a clipping widget with radii sets them for its children (radii capped at half its shorter side), and children copy the painter, so the innermost rounded clip wins. A square clip inside a rounded one leaves the rounded one cutting. `rvn_paint_clip_instance` copies both clips into an instance; every instance writer uses it. The glyphs of text, which `font.c` writes, are zeroed there and given the painter's rounded clip by `rvn_paint_text` (the first Vulkan run showed text lost to uninitialised fields).
- The render transform moves `round_clip` and scales `clip_radii` by the smaller scale, as other lengths.
- Shaders: `ui.vert` passes locations 11 and 12; `ui.frag`, the effects' `raven_effect.glsl` and Metal's `rvn_ui_fragment`, `rvn_shader_fallback_fragment` and `rvn_effect_fragment` multiply the coverage by `clamp(0.5 - d, 0, 1)` of the rounded box, and discard at 0. This covers every primitive kind, glass and blur included, since each fragment function has one exit. All radii 0 skips the test. The SPIR-V headers, Metal's `generated/shaders.h` and WebGL's `shaders.h` and `effects.h` were regenerated. Custom effects compiled against the old `raven_effect.glsl` still link; they just aren't cut round.
- XML `ClipRadius` takes one or four numbers. A `Timeline` already had a `ClipRadius` (the corners of its clips), and its own handler runs first, so on a Timeline the attribute keeps that meaning; `Rwidget_set_clip_radii` still works on one. The inspector shows `ClipRadius`, noting when there's no `Clip`.
- Tests: `test_rounded_clipping` in `test_render` covers a coloured child, an image with one rounded corner, nested clips (the inner cutting), radii 0 as before, an effect under a circle with a square clip inside it, and a render transform doubling the corners. It passes on Metal (`test_render_metal`) and on Vulkan through MoltenVK (`test_render`), as part of all 108 C tests. There is no `RAVEN_GPU_TESTS` variable; `test_render` already runs per backend and skips (77) without a GPU. The WebGL backend can't be built on this Mac (no Emscripten), so its generated shaders and attribute binding were checked by reading only.
