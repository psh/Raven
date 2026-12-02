---
status: closed
---

# Motion: graphicsLayer

A small `Modifier.graphicsLayer` over the render transform. Spec: [8: Enter and exit transitions](../spec.md#enter-and-exit-transitions-phase-5) and section 12. Planned in [Popups and motion: exit transitions](archive/0292-popups-and-motion-exit-transitions.md).

**Depends on:** [Motion: AnimatedVisibility's enter and exit on compose-raven's animations](archive/0340-motion-animatedvisibility-enter-and-exit.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Modifier.graphicsLayer(alpha, translationX, translationY, scaleX, scaleY, transformOrigin)` and its lambda form `graphicsLayer { }`, read in the frame so animated values don't recompose; over change 25 and `Rwidget_set_opacity`.
- [x] Headless tests: each property, the lambda form following an animated value, and layout and hit-testing unchanged.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02, in `compose-raven-ui`'s `raven.compose.ui.graphics` (`GraphicsLayer.kt`): `Modifier.graphicsLayer(scaleX, scaleY, alpha, translationX, translationY, transformOrigin)` and `graphicsLayer { }` with `GraphicsLayerScope`; the value form is the lambda form with constants. A node with a layer joins the host's `layerNodes`, and its block is run once a frame, after the frame's animations have stepped, so animated values move the drawing without recomposing. `RavenNode.applyDrawing` gives Raven the opacity (the chain's alpha times the layer's) and render transform (the layer's, its origin a fraction of the widget's size, else the chain's internal one) when they change. `GraphicsLayerTest` (3): each property, the lambda form following an `Animatable` without recomposing, and layout and hit-testing unchanged. Every module's `macosArm64Test` passes. Batch twelve is built.
