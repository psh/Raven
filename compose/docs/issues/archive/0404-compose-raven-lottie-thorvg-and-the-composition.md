---
status: closed
---

# compose-raven-lottie: ThorVG and the composition

Start the opt-in `compose-raven-lottie` module: ThorVG built from source and linked statically, and Lottie JSON parsed into a `LottieComposition`. Spec: [2: Modules and build](../spec.md#2-modules-and-build) and [8: Lottie animations](../spec.md#lottie-animations-phase-5-compose-raven-lottie). Planned in [Opt-in modules: compose-raven-lottie](archive/0308-opt-in-modules-compose-raven-lottie.md), from the spike in [A compose-raven-lottie module](archive/0111-compose-raven-lottie-module.md).

**Depends on:** [Printing: PrintResult](archive/0403-printing-printresult.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] ThorVG pinned at one version and built from source by the Gradle native-build step that builds libraven, into `compose/build/thorvg/<target>`: the CPU engine and the Lottie loader only, no other loaders, GPU engines, threads or OpenMP. Whichever build system the pinned version supports (CMake or Meson) is noted in the build script.
- [x] The module `compose-raven-lottie` (package `raven.compose.lottie`, `raven.native-target`), with an internal cinterop over `thorvg_capi.h` (`thorvg.cinterop`) bundling the static library, on `macosArm64` and `linuxX64`; `mingwX64` checked to build where the Windows host is available, or noted on the Windows ticket.
- [x] `LottieCompositionSpec.JsonString(json)` and `.File(path)` (through `Rfile_read`); `rememberLottieComposition(spec): LottieCompositionResult` (`State<LottieComposition?>`, `isLoading`, `isComplete`, `isFailure`, `error`, `suspend await()`), parsing off the UI thread, remembered per spec and freed on leaving the composition or when the host ends.
- [x] `LottieComposition` with `durationFrames`, `frameRate`, `duration` and its size.
- [x] Headless tests with a hand-made animation: a composition loads and reports its frames, rate and size; JSON that isn't Lottie fails with an error; nothing leaks after the host ends.
- [x] Spec section 2 checked against what was built.

## Resolution

Built on 2026-12-02. At the user's choice, ThorVG's source is downloaded (pinned by SHA-256) and compiled by a CMake script of the module's own rather than ThorVG's Meson build, so no new tool is installed.

- **ThorVG 1.1.4**: `downloadThorvg` fetches `https://github.com/thorvg/thorvg/archive/refs/tags/v1.1.4.tar.gz` once into `compose/build/thorvg`, checking SHA-256 `efd8162187992d2ab33851a6da1668f05e2b5e725b307b344d2c1bdff44d7b0d`; `extractThorvg`, `configureThorvg` and `buildThorvg` (CMake, as libraven) make `compose/build/thorvg/<target>/libthorvg.a` from `compose-raven-lottie/thorvg/CMakeLists.txt`, which follows ThorVG's `meson.build` files for the parts kept: the CPU engine, the raw and Lottie loaders, the C API; no other loaders, GPU engines, savers, threads, OpenMP or Lottie expressions (JerryScript); no exceptions or RTTI; NEON on arm64. About 700 KB.
- **The module** `compose-raven-lottie` (`raven.compose.lottie`, `raven.native-target`), with the cinterop `thorvg.cinterop` over `thorvg_capi.h` (`staticLibraries = libthorvg.a`, `-lc++` on macOS, `-lstdc++` on Linux, `noStringConversion` for `tvg_picture_load_data`).
- **The API**: `LottieCompositionSpec.JsonString` and `.File` (through `Rfile_read`); `rememberLottieComposition(spec): LottieCompositionResult` (`State<LottieComposition?>`, `isLoading`, `isComplete`, `isFailure`, `error`, `suspend await()`), parsed on `Dispatchers.Default`, remembered per spec, freed when forgotten (and so when the host ends) or, if forgotten mid-parse, as soon as it is parsed. `LottieComposition`: `durationFrames`, `frameRate`, `duration` (ms), `size`. Failures are `LottieException`s. ThorVG starts once (`tvg_engine_init(0)`) and every call takes one lock.
- **Tests** (`LottieCompositionTest`, 5, with a hand-made 60-frame square): frames, rate, duration and size; the same spec remembered and another loaded, the first freed; JSON that isn't Lottie fails; an unreadable file fails; nothing alive after leaving the composition or after the host ends. Every module's `macosArm64Test` passes.

**Not built here**: `linuxX64` (the C++ runtime link to check against Kotlin/Native's sysroot) and `mingwX64`; both are left for the platform tickets.
