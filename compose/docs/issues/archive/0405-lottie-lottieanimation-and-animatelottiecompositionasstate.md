---
status: closed
---

# Lottie: LottieAnimation and animateLottieCompositionAsState

Draw and play a composition. Spec: [8: Lottie animations](../spec.md#lottie-animations-phase-5-compose-raven-lottie) and section 12. Planned in [Opt-in modules: compose-raven-lottie](archive/0308-opt-in-modules-compose-raven-lottie.md).

**Depends on:** [compose-raven-lottie: ThorVG and the composition](archive/0404-compose-raven-lottie-thorvg-and-the-composition.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `LottieAnimation(composition, progress: () -> Float, modifier, alignment = Center, contentScale = ContentScale.Fit)`: a `Viewport(image)` over an `ImageBitmap` it owns, rendered on the UI thread by ThorVG's CPU canvas (`TVG_COLORSPACE_ABGR8888S`) into native memory kept for the canvas's life, at the viewport's pixel size (`onSizeChanged`), placed by `contentScale` and `alignment`; `progress` read in the frame, and a frame rendered only when the frame number or the size changes; nothing drawn before the composition loads.
- [x] `animateLottieCompositionAsState(composition, isPlaying = true, restartOnPlay = true, iterations = 1, speed = 1f): State<Float>` on the frame clock (`withFrameNanos`), obeying `RavenAnimation.speed`/`.enabled` and reduced motion; `LottieConstants.IterateForever`; a negative `speed` plays backwards.
- [x] The overload `LottieAnimation(composition, modifier, isPlaying, restartOnPlay, iterations, speed, alignment, contentScale)`.
- [x] Headless tests: pixels at set progress values; `mainClock` driving iterations, `IterateForever`, pause and resume with and without `restartOnPlay`, and speed; no re-render while the frame number holds; a resize re-renders at the new pixel size.
- [x] Spec section 8 and section 12's Lottie row checked against what was built.

## Resolution

Built on 2026-12-02.

- **`LottieAnimation(composition, progress, modifier, alignment, contentScale)`** (`LottieAnimation.kt`): a `Viewport` (stretch `FillBounds`) over an `ImageBitmap` the `LottieRenderer` owns, rendered on the UI thread by a ThorVG CPU canvas (`TVG_COLORSPACE_ABGR8888S`) into native memory kept while the size holds, at the viewport's pixel size (`onSizeChanged`), the picture sized by `contentScale` (`None`: its size in dp, through `LocalDensity`) and placed by `alignment` (`Start` and `End` following `LocalLayoutDirection`). `progress` is read through a `snapshotFlow` with the size and placement, and a render happens only when one of them, the frame (`progress * durationFrames`) or the composition changes. Nothing is drawn (a 1 by 1 transparent image) until the composition loads. The canvas, the memory and the image are freed when it leaves the composition.
- **`animateLottieCompositionAsState(composition, isPlaying, restartOnPlay, iterations, speed): State<Float>`**: a `withFrameNanos` loop, its time scaled by `RavenAnimation.speed`; with `RavenAnimation.enabled` false it shows the last frame at once. `LottieConstants.IterateForever`; a negative speed plays from 1 to 0. Restarted by `isPlaying` turning true with `restartOnPlay`, or by a new composition.
- **The overload** `LottieAnimation(composition, modifier, isPlaying, restartOnPlay, iterations, speed, alignment, contentScale)`.
- **Tests** (`LottieAnimationTest`, 10): nothing drawn before loading; pixels of the turning square at progress 0 and at 45 degrees; no render while the frame holds, one when it moves, one at twice the pixel size after a resize; once, twice then stopped, forever; paused and resumed with and without `restartOnPlay`; speed 2 and backwards; `RavenAnimation.speed` 0.5 and reduced motion. With the composition tests, 15 pass; every module's `macosArm64Test` passes.
- **Spec**: section 8's Lottie part gains an *As built* note; section 12's Lottie row holds as it is.
