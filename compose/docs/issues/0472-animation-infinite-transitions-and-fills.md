---
status: open
---

# Animation: infinite transitions and fills

Build `rememberInfiniteTransition` and the small animation fills as [Animation](../spec.md#animation-compose-parity) designs them, all on compose-raven's frame clock. The yardstick finds `infiniteRepeatable`, `RepeatMode` and `animateFloat` in 0.8% of files, `rememberInfiniteTransition` 0.5%, the named easings up to 0.7%. Pure Kotlin. From [Compose parity: animation](archive/0437-compose-parity-animation.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `rememberInfiniteTransition(label)`, `InfiniteTransition.animateFloat`, `animateColor` and `animateValue`; `infiniteRepeatable(animation, repeatMode, initialStartOffset)`, `repeatable(iterations, …)`, `RepeatMode` and `StartOffset`.
- [ ] Compose's named easings and `CubicBezierEasing`, with Compose's control points; `AnimationConstants`; the `VisibilityThreshold`s; `animateIntAsState`, `animateIntOffsetAsState`, `animateSizeAsState` and `animateRectAsState`.
- [ ] Tests on the test clock: a repeat's restart and reverse, a start offset, an infinite animation stopping when it leaves the composition, and idle-waiting (`waitForIdle`) not hanging on an infinite one.
- [ ] Spec section 12: the row "No `AnimatedContent`, … `rememberInfiniteTransition`; `animate*AsState` for `Float`, `Dp`, `Color` and `Offset` only" rewritten to what stays out: `updateTransition`, `MutableTransitionState`, `animateEnterExit`, and shared elements.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
