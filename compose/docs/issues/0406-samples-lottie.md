---
status: open
---

# samples/lottie

Prove `compose-raven-lottie` with a sample of compose-raven's own. Spec: section 10's [samples/lottie](../spec.md#sampleslottie-phase-5). Planned in [Opt-in modules: compose-raven-lottie](archive/0308-opt-in-modules-compose-raven-lottie.md).

**Depends on:** [Lottie: LottieAnimation and animateLottieCompositionAsState](archive/0405-lottie-lottieanimation-and-animatelottiecompositionasstate.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `samples/lottie` (applies `raven.compose-resources`): a hand-made animation in `composeResources/files/`, loaded with `JsonString(Res.readBytes(...).decodeToString())`, looping in a `LottieAnimation` over a `Canvas` that paints behind it, with a play/pause button and a speed slider.
- [ ] Headless tests driving it with `mainClock`: it plays, pauses and changes speed.
- [ ] Run live on macOS and checked by eye: sharp edges on a Retina screen, the canvas showing through.
- [ ] Spec section 10 and the roadmap checked; `compose-raven-lottie` checked as proved by `samples/lottie`.
