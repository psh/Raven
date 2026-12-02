---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: paul
---

# Opt-in modules: compose-raven-lottie

## Question

Whether to build the opt-in `compose-raven-lottie` module over ThorVG's C API, with Compose's `rememberLottieComposition` / `animateLottieCompositionAsState` / `LottieAnimation`, and its open questions answered. The spike passes; the findings, design sketch and open questions are in [A compose-raven-lottie module](0111-compose-raven-lottie-module.md), which closes with this ticket. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

Resolved on 2026-12-01, with the user, in one round.

- **Built**, kept slim: the spike passed, the roadmap promised it, and the module is opt-in, so apps without Lottie never link ThorVG.
- **ThorVG is built from source** at a pinned version by the same Gradle native-build step as libraven, with only the CPU engine and the Lottie loader (no SVG loader, no threads or OpenMP), and linked statically into the module's cinterop on all three targets. Nothing to install at run time, no `libomp`, and Windows works the same way. Vector icons aren't this module's: Raven already rasterises SVG (`Rtexture_create_from_svg`).
- **Plain Lottie JSON only.** dotLottie is out of scope.
- **API**, the part lottie-compose and Compottie share: `rememberLottieComposition(spec)` returning `LottieCompositionResult`, with `LottieCompositionSpec.JsonString` and `.File` (resources through `JsonString(Res.readBytes(...).decodeToString())`, as Compottie does); `animateLottieCompositionAsState(composition, isPlaying, restartOnPlay, iterations, speed)` with `LottieConstants.IterateForever`; `LottieAnimation(composition, progress, modifier, alignment, contentScale)` and the overload that animates itself. Left out: `clipSpec` and markers (fog, until an app needs them), `LottieAnimatable`, renderer flags, `Url`/`Asset` specs, and images or fonts embedded in a file.
- **Dynamic properties are out of scope**: a feature of their own with its own API, and nothing needs them.
- **Rendering on the UI thread**, at the viewport's pixel size, only when the frame number or size changes; no rendering thread and no frame cache (about 0.07 ms a small frame). A large or slow animation can raise it again.
- **Proved by a new `samples/lottie`**: a hand-made animation looping over a `Canvas`, with play/pause and a speed slider, and headless tests on `mainClock`. The ported samples stay faithful to their C originals.
- Written into the spec: section 2's module row, section 8's [Lottie animations](../../spec.md#lottie-animations-phase-5-compose-raven-lottie), section 10's [samples/lottie](../../spec.md#sampleslottie-phase-5) and a section 12 row. No Raven change, so no section 11 entry and no `api-coverage.md` change. [A compose-raven-lottie module](0111-compose-raven-lottie-module.md) closes with this ticket.
- Filed as [compose-raven-lottie: ThorVG and the composition](../0404-compose-raven-lottie-thorvg-and-the-composition.md), [Lottie: LottieAnimation and animateLottieCompositionAsState](../0405-lottie-lottieanimation-and-animatelottiecompositionasstate.md) and [samples/lottie](../0406-samples-lottie.md), after Printing: PrintResult.
