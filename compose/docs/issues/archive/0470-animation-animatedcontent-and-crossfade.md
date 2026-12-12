---
status: closed
---

# Animation: AnimatedContent and Crossfade

Build `AnimatedContent` and `Crossfade` as [Animation](../../spec.md#animation-compose-parity) designs them, on `AnimatedVisibility`'s machinery. The yardstick finds `AnimatedContent` in 3.2% of files, the area's largest gap, `togetherWith` 2.3%, `Crossfade` 1.2%, `AnimatedVisibilityScope` 0.6%. No Raven change. From [Compose parity: animation](0437-compose-parity-animation.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `AnimatedContent(targetState, modifier, transitionSpec, contentAlignment, label, contentKey) { }` in Compose's package: each target still showing composed in its own keyed child of one `Box`, entering and exiting on `AnimatedVisibility`'s values, interruption and input shield; a target that comes back mid-exit turns round.
- [x] `ContentTransform`, `togetherWith`, `using`, `SizeTransform(clip, sizeAnimationSpec)` (on by default, animating the laid-out size), `AnimatedContentTransitionScope` (`initialState`, `targetState`, `slideIntoContainer`, `slideOutOfContainer`, `SlideDirection`), and `AnimatedContentScope`/`AnimatedVisibilityScope` as the content's receiver (`AnimatedVisibility`'s too). `targetContentZIndex` taken and ignored.
- [x] `Crossfade(targetState, modifier, animationSpec, label) { }`.
- [x] Headless tests with `mainClock.autoAdvance` off: values partway, a size transform, an interruption, rapid target changes, and a test tag inside the content found only while it shows.
- [x] Spec section 12: `AnimatedContent` and `Crossfade` out of the missing-animations row; a row in for `targetContentZIndex` ignored.
- [x] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, these out of the gaps, and how the corpora use it (a corpus file with `AnimatedContent` and `togetherWith`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **On `AnimatedVisibility`'s machinery**: its body is now `AnimatedVisibilitySlot`, with:
  - `animateFirst`: a new target enters even though it is visible from its first composition, hidden until its starting values are set;
  - `onSize`;
  - `onExited`.

  `AnimatedVisibility` is that slot with neither, its content now an `AnimatedVisibilityScope`.
- **`AnimatedContent`**:
  - Keyed slots in one `Box`, which is `contentAlignment`-aligned.
  - On a new key, `transitionSpec` runs in an `AnimatedContentTransitionScope`. The new slot enters, the others exit, and each slot is removed once its exit ends. A key that returns finds its slot mid-exit and turns round.
  - A new state under the same key shows at once.
  - Compose's default transform: a 220 ms fade and a scale from 0.92 after 90 ms, against a 90 ms fade out, with a size transform.
- **Size transform**: the size shown at the change is held, then animated (both axes, the transform's spec as a float spec) to the new content's measured size, clipped while it moves.
- **Transforms**: `ContentTransform`, `togetherWith`, `using` and `SizeTransform(clip, sizeAnimationSpec)`.
- **Slides**: `slideIntoContainer` and `slideOutOfContainer` with `SlideDirection` slide by the content's size, not the container's (section 12).
- **`targetContentZIndex`** is taken and ignored (section 12).
- **`Crossfade`** is `AnimatedContent` with a fade each way and no size transform.
- **Tests**:
  - `RavenNode.parentNode` (internal API) lets them read a slot's opacity.
  - `AnimatedContentTest` has 6, with the clock driven by hand:
    - the old and new contents partway through, then the old one gone (its tag found only while it shows);
    - the size transform partway and at its end;
    - a target returning mid-exit and turning round;
    - five rapid changes ending on the last;
    - a slide into the container partway;
    - `Crossfade`.
  - The animation suites all pass; the full compose run: 1,278 tests, none failing.
- **Yardstick**: `AnimatedContent`, `togetherWith`, `Crossfade`, `AnimatedVisibilityScope`, `SlideDirection` and `SizeTransform` are present; files with any gap 48.9% → 47.7%.
