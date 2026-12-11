---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: animation

## Question

How compose-raven offers the rest of Compose's animation: `AnimatedContent` and `Crossfade` (one content leaving as another arrives), `animateContentSize`, `updateTransition` and `rememberInfiniteTransition`, and `animateEnterExit` inside `AnimatedVisibility`. Built on compose-raven's own animations and the render transform `AnimatedVisibility` uses (spec section 11's render transform), and how a size animation reaches Raven's layout. By reach: `AnimatedContent` with `togetherWith`, `animateContentSize`, `Crossfade`, infinite transitions; `updateTransition` and shared elements last. From [Compose parity](../maps/0431-compose-parity.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 8, Animation](../../spec.md#animation-compose-parity), and filed as
[Animation: AnimatedContent and Crossfade](../0470-animation-animatedcontent-and-crossfade.md),
[Animation: animateContentSize](../0471-animation-animatecontentsize.md) and
[Animation: infinite transitions and fills](../0472-animation-infinite-transitions-and-fills.md).
No Raven change.

- **`AnimatedContent`** on `AnimatedVisibility`'s machinery: each target still showing in its own
  keyed child, `togetherWith`/`using`, `SizeTransform` on by default animating the laid-out size,
  the slide helpers and the content scopes; `targetContentZIndex` ignored.
- **`Crossfade`** is an `AnimatedContent` fading both ways with no size transform.
- **`animateContentSize`** is a size layer following its content's desired size through an
  animation, clipping while it moves.
- **Infinite transitions** and the fills (named easings, `AnimationConstants`, thresholds, the
  other `animate*AsState`) in pure Kotlin.
- **Left out for now**, each a section 12 row: `updateTransition`, `MutableTransitionState` and
  `animateEnterExit` (rebuilding `AnimatedVisibility` on a `Transition` costs more than their
  0.1% reach). **Ruled out**: shared elements.
