---
status: closed
---

# Rotation: images, icons and DrawScope

Build `Modifier.rotate` and `graphicsLayer { rotationZ }` on `Image` and `Icon`, and `DrawScope.rotate` in `Canvas`, as [Rotation](../../spec.md#rotation-compose-parity) designs them. The yardstick finds `Modifier.rotate` in 0.9% of files and `DrawScope.rotate` in 0.3%. Built after [Raven: image rotation](0480-raven-image-rotation.md), and after [Drawing and colour: Path and Brush](0452-drawing-and-colour-path-and-brush.md), whose paths a turned drawing becomes. From [Compose parity: rotation](0446-compose-parity-rotation.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.rotate(degrees)` in Compose's package and `GraphicsLayerScope.rotationZ`: on `Image` and `Icon`, `Rimage_set_rotation` with the layer's `transformOrigin`, read in the frame so an animated angle doesn't recompose; on any other composable ignored with a one-time warning naming it.
- [x] `DrawScope.rotate(degrees, pivot) { }` and `withTransform { rotate(…) }`: images and text through Raven's rotated draws, paths with the turn baked into their SVG, rects, rounded rects and lines as paths while turned; the Raven extensions drawn unturned with a one-time warning.
- [x] Tests: a chevron turned by `animateFloatAsState`, a spinner on an infinite transition, a turned rect and text in a `Canvas` (headless pixels), the warning on a `Box`.
- [x] Spec section 12: `rotate` out of the missing-modifiers row; rows in for other composables not turning, and for `rotationX`, `rotationY` and `cameraDistance`.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **`Modifier.rotate(degrees)`** is `graphicsLayer { rotationZ = degrees }`, as Compose's. `GraphicsLayerScope.rotationZ` and `graphicsLayer(rotationZ = …)` are new.
  - `applyDrawing`, run once a frame for a node with a layer, sums the turn and takes the layer's `transformOrigin`.
  - An image widget's node (`Image`, and `Icon`, which is one) gives it to `Rimage_set_rotation` and its origin, through a new `DrawCalls.setImageRotation`. Raven has no getter, so the tests see it there.
  - Any other node warns once, naming it.
- **`DrawScope`** keeps a `DrawTurn`, an angle and a move. `rotate(degrees, pivot)`, `rotateRad`, `translate` and `withTransform` compose it, and restore it after their block. Within `withTransform`, a `DrawTransform` offers `rotate` and `translate`; `scale` and `inset` are ignored with a warning.
  - **Exact**:
    - lines, polylines, cubics, triangles and triangle meshes map their points (a polyline's NaN breaks kept);
    - filled circles map their centre;
    - text maps its corner and turns with it (`Rdraw_text_rotated`);
    - images map their centre and turn (`Rdraw_image_rotated`, which 0480 made work on Metal).
  - **As paths**: `drawPath`, and the brush forms of `drawRect`, `drawRoundRect` and `drawCircle`, are made absolute and turned (`DrawTurn.map`: horizontal and vertical lines become lines, reflected curves explicit, arcs keep their radii, their angle turned), into an SVG over the turned bounds. The colour `drawRect` and `drawRoundRect`, and outlined circles, become such paths while turned; moved only, they stay Raven's rectangles.
  - **Moved but unturned, with a warning**: shadows, glass, shader effects and clips (a clip as the box around its turned rectangle). A path's gradient stays in the canvas's coordinates.
- **Tests**:
  - `RotationTest` (ui) has 7:
    - an image's turn and the layer's origin, and back upright;
    - an angle read each frame without recomposing;
    - a chevron on `animateFloatAsState`, partway and at its end;
    - a spinner on an infinite transition still turning;
    - a `Box` staying upright with its warning;
    - the transform's arithmetic, turns composed with a move;
    - a turned path made absolute, with an arc's angle turned.
  - `RotatedCanvasTest` (foundation, headless Vulkan pixels) has 2: a turned rectangle drawn as a diamond, and turned text running down the canvas.
  - The full run: 1,341 tests, none failing.
- **Yardstick**: `Modifier.rotate`, `DrawScope.rotate`, `translate` and `withTransform` are present; files with any gap 43.7% → 43.2%.
  - **But most of `Modifier.rotate`'s uses in the corpora turn a `Box` (about nine) or a `Text` (three), not an `Icon` or `Image` (two files)**, by the composable nearest each call. Those stay upright here, with the warning, which the yardstick can't see. Turning any widget needs Raven's render transform to rotate, a change to every backend that the design ruled out; it is planned in [Raven: a widget's render rotation](../0507-raven-a-widgets-render-rotation.md).
