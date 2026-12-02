---
status: open
---

# Motion: AnimatedVisibility's enter and exit on compose-raven's animations

`AnimatedVisibility`'s enter and exit on compose-raven's own animations, with their specs. Spec: [8: Enter and exit transitions](../spec.md#enter-and-exit-transitions-phase-5) and section 12. Planned in [Popups and motion: exit transitions](archive/0292-popups-and-motion-exit-transitions.md).

**Depends on:** [Raven: render transform](archive/0338-raven-render-transform.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `fadeIn`/`fadeOut`, `slideIn`/`slideOut` and their horizontal and vertical variants, `scaleIn`/`scaleOut` with `transformOrigin`, over the render transform (change 25) and `Rwidget_set_opacity`, animated with `Animatable` and the specs given (Compose's defaults otherwise).
- [ ] `expandIn`/`shrinkOut` and their horizontal and vertical variants, animating the laid-out size every frame with clipping on.
- [ ] `+` and `EnterTransition.None` / `ExitTransition.None`.
- [ ] The content kept composed and laid out while it exits, and removed when the exit ends; a flip of `visible` turning the animations round from where they are; leaving the composition mid-exit removing it at once; no input while exiting.
- [ ] Headless tests with `mainClock.autoAdvance` off: values partway through each transition, a flip mid-exit, removal mid-exit, no input while exiting, siblings moving with `shrinkOut`.
- [ ] The spec's sections checked against what was built.
