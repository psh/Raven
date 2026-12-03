---
status: open
---

# Lottie: LottieAnimation and animateLottieCompositionAsState

Draw and play a composition. Spec: [8: Lottie animations](../spec.md#lottie-animations-phase-5-compose-raven-lottie) and section 12. Planned in [Opt-in modules: compose-raven-lottie](archive/0308-opt-in-modules-compose-raven-lottie.md).

**Depends on:** [compose-raven-lottie: ThorVG and the composition](archive/0404-compose-raven-lottie-thorvg-and-the-composition.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `LottieAnimation(composition, progress: () -> Float, modifier, alignment = Center, contentScale = ContentScale.Fit)`: a `Viewport(image)` over an `ImageBitmap` it owns, rendered on the UI thread by ThorVG's CPU canvas (`TVG_COLORSPACE_ABGR8888S`) into native memory kept for the canvas's life, at the viewport's pixel size (`onSizeChanged`), placed by `contentScale` and `alignment`; `progress` read in the frame, and a frame rendered only when the frame number or the size changes; nothing drawn before the composition loads.
- [ ] `animateLottieCompositionAsState(composition, isPlaying = true, restartOnPlay = true, iterations = 1, speed = 1f): State<Float>` on the frame clock (`withFrameNanos`), obeying `RavenAnimation.speed`/`.enabled` and reduced motion; `LottieConstants.IterateForever`; a negative `speed` plays backwards.
- [ ] The overload `LottieAnimation(composition, modifier, isPlaying, restartOnPlay, iterations, speed, alignment, contentScale)`.
- [ ] Headless tests: pixels at set progress values; `mainClock` driving iterations, `IterateForever`, pause and resume with and without `restartOnPlay`, and speed; no re-render while the frame number holds; a resize re-renders at the new pixel size.
- [ ] Spec section 8 and section 12's Lottie row checked against what was built.
