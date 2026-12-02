---
status: closed
---

# Motion: AnimatedVisibility's enter and exit on compose-raven's animations

`AnimatedVisibility`'s enter and exit on compose-raven's own animations, with their specs. Spec: [8: Enter and exit transitions](../spec.md#enter-and-exit-transitions-phase-5) and section 12. Planned in [Popups and motion: exit transitions](archive/0292-popups-and-motion-exit-transitions.md).

**Depends on:** [Raven: render transform](archive/0338-raven-render-transform.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `fadeIn`/`fadeOut`, `slideIn`/`slideOut` and their horizontal and vertical variants, `scaleIn`/`scaleOut` with `transformOrigin`, over the render transform (change 25) and `Rwidget_set_opacity`, animated with `Animatable` and the specs given (Compose's defaults otherwise).
- [x] `expandIn`/`shrinkOut` and their horizontal and vertical variants, animating the laid-out size every frame with clipping on.
- [x] `+` and `EnterTransition.None` / `ExitTransition.None`.
- [x] The content kept composed and laid out while it exits, and removed when the exit ends; a flip of `visible` turning the animations round from where they are; leaving the composition mid-exit removing it at once; no input while exiting.
- [x] Headless tests with `mainClock.autoAdvance` off: values partway through each transition, a flip mid-exit, removal mid-exit, no input while exiting, siblings moving with `shrinkOut`.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **Transitions as data** (`EnterExitTransition.kt`): fade, slide, scale (with `transformOrigin`) and size (expand/shrink, with alignment and `clip`), each with its spec; `fadeIn`/`fadeOut`, `slideIn`/`slideOut` and their horizontal and vertical forms, `scaleIn`/`scaleOut`, `expandIn`/`shrinkOut` and their horizontal and vertical forms, `+` (the first given of each kind counts), `EnterTransition.None` and `ExitTransition.None`. The defaults of `AnimatedVisibility` are now Compose's: `fadeIn() + expandIn()` and `shrinkOut() + fadeOut()`.
- **`AnimatedVisibility`**: alpha, offset, scale, width and height are `Animatable`s, animated together with their parts' specs (a slide's or size's spec drives each axis as a float); only values not at their target animate, so `ExitTransition.None` removes at once. Entering content waits up to four frames, hidden, for its measured size. The offset and scale go to Raven through a new internal `RenderTransformElement` (`Rwidget_set_render_transform`, change 25), the alpha through `Rwidget_set_opacity`; the size through an explicit size with clipping, so siblings move with it; an inner box measures the content once a frame (a follower that keeps the host from idle until read). Exiting content stays composed and laid out under a hit-testable shield, so it takes no input; it is removed when the exit ends, or at once when it leaves the composition.
- **`TransformOrigin`** joins `raven.compose.ui.graphics`. `RavenNode.appliedAlpha` and `appliedRenderTransform` (`@InternalComposeRavenApi`) let tests read what Raven has no getters for.
- **Tests**: `AnimatedVisibilityTest` rewritten (7): fade, slide and scale partway through an enter with `autoAdvance` off, an expand and a shrink moving a sibling, the fade before removal, a flip mid-exit turning round from where it is, removal mid-exit, no input while exiting, and `None` or disabled animations removing at once. Every module's `macosArm64Test` passes.
- Spec section 8 (as built).
