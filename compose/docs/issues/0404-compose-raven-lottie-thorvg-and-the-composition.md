---
status: open
---

# compose-raven-lottie: ThorVG and the composition

Start the opt-in `compose-raven-lottie` module: ThorVG built from source and linked statically, and Lottie JSON parsed into a `LottieComposition`. Spec: [2: Modules and build](../spec.md#2-modules-and-build) and [8: Lottie animations](../spec.md#lottie-animations-phase-5-compose-raven-lottie). Planned in [Opt-in modules: compose-raven-lottie](archive/0308-opt-in-modules-compose-raven-lottie.md), from the spike in [A compose-raven-lottie module](archive/0111-compose-raven-lottie-module.md).

**Depends on:** [Printing: PrintResult](archive/0403-printing-printresult.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] ThorVG pinned at one version and built from source by the Gradle native-build step that builds libraven, into `compose/build/thorvg/<target>`: the CPU engine and the Lottie loader only, no other loaders, GPU engines, threads or OpenMP. Whichever build system the pinned version supports (CMake or Meson) is noted in the build script.
- [ ] The module `compose-raven-lottie` (package `raven.compose.lottie`, `raven.native-target`), with an internal cinterop over `thorvg_capi.h` (`thorvg.cinterop`) bundling the static library, on `macosArm64` and `linuxX64`; `mingwX64` checked to build where the Windows host is available, or noted on the Windows ticket.
- [ ] `LottieCompositionSpec.JsonString(json)` and `.File(path)` (through `Rfile_read`); `rememberLottieComposition(spec): LottieCompositionResult` (`State<LottieComposition?>`, `isLoading`, `isComplete`, `isFailure`, `error`, `suspend await()`), parsing off the UI thread, remembered per spec and freed on leaving the composition or when the host ends.
- [ ] `LottieComposition` with `durationFrames`, `frameRate`, `duration` and its size.
- [ ] Headless tests with a hand-made animation: a composition loads and reports its frames, rate and size; JSON that isn't Lottie fails with an error; nothing leaks after the host ends.
- [ ] Spec section 2 checked against what was built.
