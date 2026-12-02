---
status: open
---

# Motion: graphicsLayer

A small `Modifier.graphicsLayer` over the render transform. Spec: [8: Enter and exit transitions](../spec.md#enter-and-exit-transitions-phase-5) and section 12. Planned in [Popups and motion: exit transitions](archive/0292-popups-and-motion-exit-transitions.md).

**Depends on:** [Motion: AnimatedVisibility's enter and exit on compose-raven's animations](archive/0340-motion-animatedvisibility-enter-and-exit.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Modifier.graphicsLayer(alpha, translationX, translationY, scaleX, scaleY, transformOrigin)` and its lambda form `graphicsLayer { }`, read in the frame so animated values don't recompose; over change 25 and `Rwidget_set_opacity`.
- [ ] Headless tests: each property, the lambda form following an animated value, and layout and hit-testing unchanged.
- [ ] The spec's sections checked against what was built.
