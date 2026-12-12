---
status: closed
---

# Animation: animateContentSize

Build `Modifier.animateContentSize` as a size layer that follows its content's desired size through an animation, as [Animation](../../spec.md#animation-compose-parity) designs it. The yardstick finds it in 1.4% of files. No Raven change. Built after [Layout: size layers](0457-layout-size-layers.md), whose layers it uses. From [Compose parity: animation](0437-compose-parity-animation.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.animateContentSize(animationSpec = spring(…), finishedListener)` in Compose's package: a size layer at its place in the chain whose size animates to its content's desired size when that changes, clipping while it moves, and with no animation on the first layout.
- [x] Tests: text growing and shrinking, an interruption turning round from where it is, padding before it outside the animation and after it inside, `finishedListener` called with the initial and target sizes.
- [x] Spec section 12: `animateContentSize` out of the missing-animations row.
- [x] Proved by the yardstick: out of the gaps, and how the corpora use it (a corpus file with an expanding card, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **`Modifier.animateContentSize(animationSpec, alignment, finishedListener)`**, in `raven.compose.animation` as Compose's, with the older `(animationSpec, finishedListener)` form. It is `composed`: a remembered state, and an effect animating to each new target (`collectLatest`, so a change mid-way turns round from where the size is).
- **The layer**: `AnimateContentSizeElement` is a decoration, `ContentSizeDecoration`, a clipping `Overlay` registered as a followed layer.
  - Once a frame it reads the inner layer's desired size and tells the state.
  - It fixes its size (`Rwidget_set_size`) to the one shown, or to none at rest.
  - The first size seen doesn't animate.
  - At a change the old size is held until the animation starts, so nothing jumps.
  - With animations off it takes the new size at once.
- **Idleness**: a running animation doesn't keep the host busy (`isSettling`), as no frame awaiter does. The first version counted it, and `waitForIdle` with the clock stopped never returned.
- **Alignment**: the yardstick found Compose 1.8's `alignment` passed (`Alignment.Center`, in a feedback form), so it is taken.
  - At its default the content fills the animated size, so content that fills its parent still does.
  - Any other alignment places the content at its own size, clipped (section 12).
- **Tests**: `AnimateContentSizeTest` has 6:
  - growing and shrinking, partway and at the end, with none on the first layout;
  - text gaining lines moving what is below;
  - a change mid-way turning round;
  - padding before it outside and after it inside;
  - the listener hearing the start and end sizes;
  - an alignment placing the content at its own size.

  The full compose run: 1,284 tests, none failing.
- **Yardstick**: `animateContentSize` is present in all 6 files; files with any gap unchanged at 47.7%, as those files have other gaps.
