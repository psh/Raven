---
status: open
---

# Raven: a widget's render rotation

Give Raven's render transform a turn, so any widget and its subtree can be drawn rotated: a planned
spec section 11 change (the next free number, 51). It would give compose-raven `Modifier.rotate`
and `graphicsLayer { rotationZ }` on every composable, not only on `Image` and `Icon` as
[Raven: image rotation](archive/0480-raven-image-rotation.md) and
[Rotation: images, icons and DrawScope](archive/0482-rotation-images-icons-and-drawscope.md) built
them. **Nothing changes by default** (0 degrees). From
[Rotation: images, icons and DrawScope](archive/0482-rotation-images-icons-and-drawscope.md), on
[Compose parity](maps/0431-compose-parity.md).

## Why

0482 found that most of `Modifier.rotate`'s uses in the corpora turn a `Box` (about nine) or a
`Text` (three), against two files that turn an `Icon` or an `Image`. The uses include diamond
markers on a timeline, a rotated label, a loading indicator, and decorative shapes. compose-raven
leaves all of those upright, with a one-time warning, and the yardstick can't see it: `rotate`
counts as present.

## What Raven does now

- `Rwidget_set_render_transform` is a scale and a move about an origin. Painting a widget with one
  applies it afterwards to every instance its subtree drew (`rvn_drawlist_transform` in `draw.c`,
  called from `paint.c`).
- The shaders evaluate rectangles, rounded rectangles, borders, shadows, lines, curves and clips as
  upright shapes, analytically in pixels. Only a glyph quad can turn (`R_INSTANCE_ROTATED`, its
  turn in `radii`), which is what `Rdraw_image_rotated`, `Rdraw_text_rotated` and the image rotation
  of 0480 use.
- Layout and hit-testing ignore the render transform.

## The API

```c
/**
 * @brief Turns what the widget and its subtree draw `degrees` clockwise about the render
 * transform's origin (Rwidget_set_render_transform), after its scale and before its move. Its
 * layout and hit-testing stay unturned, as the render transform's do. Default 0.
 */
RAVEN_API void Rwidget_set_render_rotation(Rid widget, float degrees);
```

## Design, to settle when it is built

- **A turn on every instance**. `RDrawInstance` gains a turn after `clip_radii`: its cosine, its sine
  and its pivot (`turn[4]`). That makes 128 bytes; all 0 means none, so nothing else changes. Each
  backend's vertex shader turns the quad about the pivot and hands the fragment shader the
  position in the primitive's own frame. The shapes, borders, texture coordinates and the
  anti-aliasing are then evaluated there, unchanged. Glyphs' own turn (`R_INSTANCE_ROTATED`)
  composes with it, or moves to it.
- **Composing**. `rvn_drawlist_transform` takes the turn and composes it with an instance's
  turn already there, so nested turned widgets add up. Its scale, move and turn are kept in one
  rigid-plus-scale form, as `paint.c` already composes the class's, the transition's and the
  application's transforms.
- **Clips**. A clip from outside the turned widget stays upright on screen. A clip inside the
  turned subtree (a child's `Rwidget_set_clipping`, a rounded clip) turns with the content, as in
  Compose. An instance would carry both, the inner one in its own frame. Whether the rounded-clip
  slot of change 46 can hold the outer one, or the instance needs a second box, is open.
- **What can't turn cheaply**:
  - glass and blur, whose backdrop is sampled in screen space;
  - shader effects;
  - native viewports and web views, which are separate surfaces.

  These are either drawn upright with a warning, or sampled through the turn; to decide.
- **Hit-testing stays unturned**, as the render transform's does. Compose's graphics layer turns its
  pointer input too, so this goes in section 12. Turning hit-testing would be a separate change.
- **The IME's caret rectangle** becomes the box around the turned caret, as `paint.c` already does
  for a scale.
- **Backends**: Vulkan (`ui.vert`, `ui.frag`), Metal (`ui.metal`, the generated header), WebGL
  (`shaders.h`) and the null backend (which ignores it). The instance size is checked by each
  backend's `_Static_assert`, as for change 46.

## Deliverables

- [ ] `Rwidget_set_render_rotation`, with the XML attribute `RenderRotation`, composing with the
      render transform, transitions and the class transforms in `paint.c`.
- [ ] The instance turn in every backend, the clip question settled, and what can't turn decided and
      documented.
- [ ] C tests, as headless pixels on Vulkan and Metal:
  - a turned rectangle, a rounded rectangle with a border, a shadow, text and an image;
  - a clip inside the turned subtree turning with it, and one outside staying upright;
  - nested turns adding up;
  - 0 drawing exactly as before (the goldens unchanged).
- [ ] The bindings regenerated, and the reference's and the XML docs' entries.
- [ ] One commit on `compose-raven`; its hash in spec section 11.
- [ ] compose-raven:
  - `rotationZ` and `Modifier.rotate` turn every layer through it;
  - the image-only path of 0482 kept or folded into it;
  - the warning and its section 12 row gone, and a row in for hit-testing staying unturned;
  - a pixel test of a turned `Box` and `Text`.
- [ ] [Propose a widget's render rotation upstream](on-hold/0508-propose-a-widgets-render-rotation-upstream.md)
      stays on hold.
