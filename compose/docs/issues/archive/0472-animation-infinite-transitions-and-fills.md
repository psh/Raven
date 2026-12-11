---
status: closed
---

# Animation: infinite transitions and fills

Build `rememberInfiniteTransition` and the small animation fills as [Animation](../../spec.md#animation-compose-parity) designs them, all on compose-raven's frame clock. The yardstick finds `infiniteRepeatable`, `RepeatMode` and `animateFloat` in 0.8% of files, `rememberInfiniteTransition` 0.5%, the named easings up to 0.7%. Pure Kotlin. From [Compose parity: animation](0437-compose-parity-animation.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `rememberInfiniteTransition(label)`, `InfiniteTransition.animateFloat`, `animateColor` and `animateValue`; `infiniteRepeatable(animation, repeatMode, initialStartOffset)`, `repeatable(iterations, …)`, `RepeatMode` and `StartOffset`.
- [x] Compose's named easings and `CubicBezierEasing`, with Compose's control points; `AnimationConstants`; the `VisibilityThreshold`s; `animateIntAsState`, `animateIntOffsetAsState`, `animateSizeAsState` and `animateRectAsState`.
- [x] Tests on the test clock: a repeat's restart and reverse, a start offset, an infinite animation stopping when it leaves the composition, and idle-waiting (`waitForIdle`) not hanging on an infinite one.
- [x] Spec section 12: the row "No `AnimatedContent`, … `rememberInfiniteTransition`; `animate*AsState` for `Float`, `Dp`, `Color` and `Offset` only" rewritten to what stays out: `updateTransition`, `MutableTransitionState`, `animateEnterExit`, and shared elements.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

Built on 2026-12-10: `DurationBasedAnimationSpec` (tweens), `RepeatableSpec`/`repeatable`,
`InfiniteRepeatableSpec`/`infiniteRepeatable`, `RepeatMode`, `StartOffset` and `StartOffsetType`,
played by `VectorAnimation`; `InfiniteTransition`, `rememberInfiniteTransition`, `animateFloat`, and
`animateColor` in `raven.compose.animation`; Compose's thirty-four named easings (Béziers, and
elastic and bounce as functions); `AnimationConstants`; the visibility thresholds as companion
extensions; `animateIntAsState`, `animateIntOffsetAsState`, `animateSizeAsState` and
`animateRectAsState`. `InfiniteTransition.animateValue` is left out: it needs Compose's
`TwoWayConverter`, which compose-raven doesn't have, and no corpus calls it. `waitForIdle` now
holds infinite animations while it waits (`RavenAnimation.holdInfiniteAnimations`), as Compose's
test rule does. Tests: `RepeatableTest` (ui, 6) and `InfiniteTransitionTest` (foundation, 2);
every module's suite passes. The yardstick's rerun: animation from 8.3% of files to 6.5%.
