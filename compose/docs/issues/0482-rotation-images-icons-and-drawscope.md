---
status: open
---

# Rotation: images, icons and DrawScope

Build `Modifier.rotate` and `graphicsLayer { rotationZ }` on `Image` and `Icon`, and `DrawScope.rotate` in `Canvas`, as [Rotation](../spec.md#rotation-compose-parity) designs them. The yardstick finds `Modifier.rotate` in 0.9% of files and `DrawScope.rotate` in 0.3%. Built after [Raven: image rotation](archive/0480-raven-image-rotation.md), and after [Drawing and colour: Path and Brush](archive/0452-drawing-and-colour-path-and-brush.md), whose paths a turned drawing becomes. From [Compose parity: rotation](archive/0446-compose-parity-rotation.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.rotate(degrees)` in Compose's package and `GraphicsLayerScope.rotationZ`: on `Image` and `Icon`, `Rimage_set_rotation` with the layer's `transformOrigin`, read in the frame so an animated angle doesn't recompose; on any other composable ignored with a one-time warning naming it.
- [ ] `DrawScope.rotate(degrees, pivot) { }` and `withTransform { rotate(…) }`: images and text through Raven's rotated draws, paths with the turn baked into their SVG, rects, rounded rects and lines as paths while turned; the Raven extensions drawn unturned with a one-time warning.
- [ ] Tests: a chevron turned by `animateFloatAsState`, a spinner on an infinite transition, a turned rect and text in a `Canvas` (headless pixels), the warning on a `Box`.
- [ ] Spec section 12: `rotate` out of the missing-modifiers row; rows in for other composables not turning, and for `rotationX`, `rotationY` and `cameraDistance`.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
