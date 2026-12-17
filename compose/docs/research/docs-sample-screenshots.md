# Research: screenshots of the samples

For [Docs: screenshots of the samples](../issues/0540-docs-screenshots-of-the-samples.md) (map
[0528](../issues/0528-compose-raven-documentation.md)). Checked 2026-12-16 on `compose-raven` at
`ab235a2c`, on an Apple M1 Max (macOS, arm64), MoltenVK 1.4.2 from Homebrew. Spike:
[`spikes/sample-screenshots/capture-samples.sh`](../../spikes/sample-screenshots/capture-samples.sh).

## The answer

**Every sample can be photographed headless, with no code change, by running its own executable
under Raven's environment variables**:

```sh
RAVEN_HEADLESS=1 RAVEN_BACKEND=metal RAVEN_SCALE=2 RAVEN_SNAP=out/hello.png \
    samples/hello/build/bin/macosArm64/releaseExecutable/hello.kexe
```

Raven reads these in `Rinit_ex` (`src/widget/headless.c`, `rvn_headless_configure`), so compose-raven's
`application {}` gets them for free: no window on screen, the window drawn offscreen by Metal, the
app left to settle on a fixed 1/60 s clock, a PNG of each window written, and the process ended by
`Rquit` with exit code 0. All 32 samples with a `launch-*` script came out this way, at 2x, in
**15.5 s for the lot once linked (0.1 to 0.4 s for most, 4 s at most)**.

- **Backend**: Metal, offscreen (`src/render/metal/metal_frame.m`, the `R_WINDOW_SYSTEM_NONE` case).
  Vulkan through MoltenVK works as well and gave byte-identical PNGs for `hello` and `components`;
  `glass` differed by at most 1 per channel. Metal needs nothing installed, so it is the one to use.
- **Scale**: `RAVEN_SCALE=2` lays out and draws at 2x (`Rset_ui_scale`), not resampled: `hello`'s
  420x220 window comes out 840x440 with crisp text.
- **Fonts**: the same as on screen. Raven draws with its embedded default font
  (`src/render/font.c`, "the embedded default font"), not the system's, so a headless run and a CI
  runner render the same glyphs. System fonts only come in for scripts and emoji the embedded font
  lacks (`src/render/font_system.c`).
- **Glass**: Raven's in-window glass renders headless (the backdrop is captured inside the frame,
  `rvn_mtl_glass_capture`), as the `glass` and `music` pictures show. What can't be captured is
  anything the window system composites: a transparent window's desktop backdrop, native child
  views (OpenGL, WKWebView), native dialogs.
- **On a GitHub macOS runner**: Metal renders there. Upstream's `tests (macos)` and
  `tests (macos, metal)` jobs on `macos-latest` pass `test_render_metal` and `test_golden`, which
  compares against `tests/goldens/form.macos-metal.png` (run 49030280853, 2026-12-12), while the
  Vulkan `test_render` is skipped because the runner has no MoltenVK. So a runner needs only what
  building compose-raven already needs (Xcode's toolchain, CMake, a JDK and Kotlin/Native's
  download): no MoltenVK, no display, no screen-recording permission.
- **`renderPreview` and `ui.screenshot` are not the route**. `renderPreview`
  (`compose-raven-test/src/nativeMain/kotlin/raven/compose/ui/test/Preview.kt`) renders one
  composable, not a sample's `main`, and only on Vulkan (`RavenHost(headlessVulkan = true)`), so it
  skips on a runner without MoltenVK. Raven MCP's `ui.screenshot` returns a live app's window as a
  PNG an agent can see (`docs/mcp.md`, "The tools"), but needs the app running with MCP on: useful to
  an agent, not to a docs build. `runRavenTest` itself is on the null backend and has no capture
  (spec section 9: "no screenshot tests, because the null renderer draws nothing").
- **Cost**: linking is the cost, not the capture. A cold build of libraven and three samples took
  2 min 29 s; the other 29 samples another 5 min 39 s. Capturing all 32 took 15 to 25 s and wrote
  9.9 MB of PNGs at 2x.
- **Recommendation**: build the pictures in CI, in the docs job on the macOS runner the site is
  already deployed from (0532), with `RAVEN_BACKEND=metal` and `RAVEN_SCALE=2`, and don't check them
  in. A per-sample list in the docs build (the script's loop, plus a few settings per sample below)
  is all it takes. Four samples need care, listed below.

## What works and what doesn't, sample by sample

Run with [`capture-samples.sh OUT metal 2`](../../spikes/sample-screenshots/capture-samples.sh). Every
sample exited 0 and wrote one PNG; the pictures were looked at one by one.

| Result | Samples |
|---|---|
| **Good as is** | animations, blocks, board, carousel, charts, components, diff-view, editor, effects, git-history, glass, hello, icons, lottie, music, navigation, notepad, notes, overlay, plot, resources, sketch, sqlite-browser, studio, themes, workspace, xml-translator (27) |
| **Good with a setting** | `pdf` shows "the PDFium library was not found" until `RAVEN_PDFIUM` points at libpdfium; then the invoice renders. `viewport-vulkan` says "Raven isn't rendering with Vulkan here" on Metal; with `RAVEN_BACKEND=vulkan` (MoltenVK) both triangles render, so on a runner it needs `brew install molten-vk` or stays out |
| **Wrong headless** | `map`: the markers draw, but no tile does, even after `wait 2s` and `settle` in a script and with `RAVEN_DETERMINISTIC=0`. In a real window (same variables without `RAVEN_HEADLESS`) the tiles draw. Not chased further: a follow-up |
| **Can't be captured by Raven** | `viewport-opengl` (the cube is in a native child view: headless it says it can't create a context; in a real window Raven's capture shows the panel and an empty viewport, since the OS composites the child), `web-view` (no web view headless: "this system has no web view Raven can embed") |

Other things seen:

- **Paths baked into samples show in the pictures**: `web-view`'s address bar reads
  `file:///Users/.../examples/web_view/pages/welcome.html`, as `map` and others compile Raven's
  `examples/` folder into the binary (`samples/map/build.gradle.kts`, `EXAMPLE_DIR`). On a runner it
  would show the runner's checkout path. Pick the frame or leave such samples' address bars out.
- **`RAVEN_THEME=Light` forces a look**: `hello` and `glass` come out right in light; `music`, which
  paints its own dark surfaces, comes out with light text on light panels. Dark is what the samples
  are designed for; a light picture is a per-sample choice.
- **Animated samples** wait for the settle limit: `lottie` takes about 4 s because its animation never
  settles (`RVN_RUN_START_SETTLE`, 5 s of frames at 60 Hz); `RAVEN_FRAMES=N` bounds it and picks the
  frame.
- **A state other than the first** comes from a script: `RAVEN_SCRIPT=file` with `click`, `type`,
  `settle` and `snap NAME` steps (README.md, "Driving any application headlessly"), for the
  component catalogue's "after a click" pictures.
- **Several windows** are written as `out.png`, `out.2.png`... (`rvn_run_numbered`).

## Evidence

### Raven's capture APIs

- `Rwindow_capture` reads the last frame back as RGBA8, NULL when the backend can't
  (`include/raven/raven_window.h`). `Rwindow_save_preview` draws until idle, captures and writes a PNG,
  at a scale drawn rather than resampled, and "Headless Vulkan (RInitDesc.headless) renders it with
  nothing on screen" (same file). `Rimage_save_png` and `Rimage_encode_png` write the pixels
  (`include/raven/raven_resources.h`).
- `RInitDesc.headless` opens no OS window; with the null backend nothing is drawn, with a GPU
  backend "the windows are rendered off screen and can be captured" (`include/raven/raven_core.h`).
  Metal does it (`metal_frame.m`: "a headless run: frames are rendered (and can be captured),
  nothing is presented") and so does Vulkan through `VK_EXT_headless_surface`
  (`src/render/vulkan/vk_surface.c`).
- Golden images: `Rtest_expect_golden` captures a window or widget and compares it with a PNG, per OS
  and backend (`include/raven/raven_testing.h`); `tests/test_golden.c` renders "with the GPU backend
  of the platform ... without a window system when it can" against `tests/goldens/*.macos-metal.png`.
  `docs/images/golden_diff.png` is the diff such a mismatch writes. The same capture path is what
  `RAVEN_SNAP` uses.
- The environment route is documented in the repository's `README.md`, "Driving any application
  headlessly": `RAVEN_HEADLESS`, `RAVEN_SNAP`, `RAVEN_SCRIPT`, `RAVEN_FILM`, `RAVEN_FRAMES`,
  `RAVEN_SIZE`, `RAVEN_SCALE`, `RAVEN_THEME`, `RAVEN_BACKEND`. It says it is meant for "screenshots
  for documentation", and that "Metal renders offscreen on macOS". Without `RAVEN_BACKEND`, a headless
  run whose GPU backend can't start falls back to the null backend and writes no picture, saying so;
  forcing `metal` makes that a failure instead.

### compose-raven's own

- `renderPreview(path, width, height, scale, darkTheme) { content }` in `compose-raven-test` wraps
  `Rwindow_save_preview` and starts its own Raven on headless Vulkan; without Vulkan it prints why and
  returns false (`Preview.kt`). Its tests passed here (`PreviewTest`, first preview 0.32 s) through
  MoltenVK. `samples/icons` and `samples/sqlite-browser` use it in tests for pictures of parts.
  It suits the component catalogue (one composable, a fixed size) once it can take Metal: a
  `RavenHost` option and a one-line change in `Preview.kt`, filed if the catalogue wants it.
- Raven MCP's `ui.screenshot` captures the window's last frame in device pixels, encoded with
  `Rimage_encode_png` (`raven-mcp/src/nativeMain/kotlin/raven/mcp/McpUiSupport.kt`, `docs/mcp.md`).

### The spike

Built with `./gradlew :samples:<name>:linkReleaseExecutableMacosArm64` for every sample with a
`launch-*` script (32: `resources-embedded` and `xml-examples` have none), then
`capture-samples.sh OUT [metal|vulkan] [scale] [theme]`. Timings, warm, Metal, 2x: hello 0.10 s,
components 0.19 s, glass 1.59 s, music 1.41 s, lottie 3.98 s, the rest 0.12 to 0.70 s; 15.5 s in all
(a first run after linking: 25 s). At 1x in light: 7.8 s for all 32.

`hello` at 2x, headless on Metal (840x440, 22 KB):

![hello, headless, Metal, 2x](docs-sample-screenshots/hello@2x.png)

`components` at 1x:

![components, headless, Metal, 1x](docs-sample-screenshots/components.png)

`glass` at 1x, scaled down here: in-window glass renders headless.

![glass, headless, Metal](docs-sample-screenshots/glass-small.png)

`map` headless (no tiles) and in a real window (tiles), both through `RAVEN_SNAP`:

![map headless](docs-sample-screenshots/map-headless-small.png)
![map in a window](docs-sample-screenshots/map-window-small.png)

`viewport-opengl` in a real window: Raven's capture holds no native child view.

![viewport-opengl in a window](docs-sample-screenshots/viewport-opengl-window-small.png)

### A real window, when it's needed

The same variables without `RAVEN_HEADLESS=1` drive the app in a real window and still capture through
Raven (`map` 1.55 s, `viewport-opengl` 3.0 s here). That capture is Raven's frame only. A picture that
includes native child views would need `screencapture -l <window id>`, which needs a logged-in
desktop and the Screen Recording permission: possible on this Mac, not something to count on on a
hosted runner. For `viewport-opengl` and `web-view`, a hand-taken picture checked in is simpler.

## Open

- Why `map`'s tiles don't draw headless (they do in a window).
- Whether `brew install molten-vk` on a hosted runner gives a Vulkan device (only matters for
  `viewport-vulkan` and for `renderPreview` as it is).
