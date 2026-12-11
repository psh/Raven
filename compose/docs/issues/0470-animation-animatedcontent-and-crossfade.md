---
status: open
---

# Animation: AnimatedContent and Crossfade

Build `AnimatedContent` and `Crossfade` as [Animation](../spec.md#animation-compose-parity) designs them, on `AnimatedVisibility`'s machinery. The yardstick finds `AnimatedContent` in 3.2% of files, the area's largest gap, `togetherWith` 2.3%, `Crossfade` 1.2%, `AnimatedVisibilityScope` 0.6%. No Raven change. From [Compose parity: animation](archive/0437-compose-parity-animation.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `AnimatedContent(targetState, modifier, transitionSpec, contentAlignment, label, contentKey) { }` in Compose's package: each target still showing composed in its own keyed child of one `Box`, entering and exiting on `AnimatedVisibility`'s values, interruption and input shield; a target that comes back mid-exit turns round.
- [ ] `ContentTransform`, `togetherWith`, `using`, `SizeTransform(clip, sizeAnimationSpec)` (on by default, animating the laid-out size), `AnimatedContentTransitionScope` (`initialState`, `targetState`, `slideIntoContainer`, `slideOutOfContainer`, `SlideDirection`), and `AnimatedContentScope`/`AnimatedVisibilityScope` as the content's receiver (`AnimatedVisibility`'s too). `targetContentZIndex` taken and ignored.
- [ ] `Crossfade(targetState, modifier, animationSpec, label) { }`.
- [ ] Headless tests with `mainClock.autoAdvance` off: values partway, a size transform, an interruption, rapid target changes, and a test tag inside the content found only while it shows.
- [ ] Spec section 12: `AnimatedContent` and `Crossfade` out of the missing-animations row; a row in for `targetContentZIndex` ignored.
- [ ] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, these out of the gaps, and how the corpora use it (a corpus file with `AnimatedContent` and `togetherWith`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
