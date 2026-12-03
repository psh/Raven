---
status: closed
---

# samples/lottie

Prove `compose-raven-lottie` with a sample of compose-raven's own. Spec: section 10's [samples/lottie](../spec.md#sampleslottie-phase-5). Planned in [Opt-in modules: compose-raven-lottie](archive/0308-opt-in-modules-compose-raven-lottie.md).

**Depends on:** [Lottie: LottieAnimation and animateLottieCompositionAsState](archive/0405-lottie-lottieanimation-and-animatelottiecompositionasstate.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `samples/lottie` (applies `raven.compose-resources`): a hand-made animation in `composeResources/files/`, loaded with `JsonString(Res.readBytes(...).decodeToString())`, looping in a `LottieAnimation` over a `Canvas` that paints behind it, with a play/pause button and a speed slider.
- [x] Headless tests driving it with `mainClock`: it plays, pauses and changes speed.
- [x] Run live on macOS and checked by eye: sharp edges on a Retina screen, the canvas showing through.
- [x] Spec section 10 and the roadmap checked; `compose-raven-lottie` checked as proved by `samples/lottie`.

## Resolution

Built on 2026-12-02.

- **`samples/lottie`** (`raven.compose-resources`, depending on `compose-raven-lottie`): `files/orbit.json`, made by hand (a breathing ring, a planet and a translucent moon turning opposite ways; 240 by 240, 120 frames at 60 a second), read with `Res.readBytes("files/orbit.json").decodeToString()` into `LottieCompositionSpec.JsonString`, looping forever in a `LottieAnimation` over a `Canvas` grid, with a Pause/Play button (`restartOnPlay = false`) and a speed slider (0.25x to 3x, its label beside it).
- **Tests** (`LottieSampleTest`, 3): it plays, pauses and resumes where it was; the slider (focused, End) sets 3x and it runs three times as fast; it loops. The progress is read only in `LottieAnimation`'s lambda (and by the test hook through a `snapshotFlow`): read in composition, a looping animation recomposed the sample every frame and `waitForIdle` never settled.
- **Live, by eye** (macOS, Retina): run and screenshotted; the shapes' edges are clean at the screen's pixel size, and the grid shows through everywhere the animation draws nothing, and through the translucent moon.
- **Docs**: the spec's `samples/lottie` section gains an *As built* note; the roadmap records `compose-raven-lottie` as proved by `samples/lottie`. Section 10 (the samples) holds as written.
