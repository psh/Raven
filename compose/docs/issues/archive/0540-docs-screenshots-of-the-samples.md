---
status: closed
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: screenshots of the samples

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

How the guide's **Samples** page, and later the component catalogue, get pictures of compose-raven
apps that stay current:

- Can the headless host (`compose-raven-test`, `runRavenTest`) render a frame to an image, the way
  Raven's own golden-image tests do (`tests/`, `docs/images/golden_diff.png`)? With which backend,
  at what scale, and with real fonts and glass?
- If not, can a real window be captured on this Mac and on a GitHub macOS runner, and how?
- Raven MCP's UI tools: does any already return a screenshot an agent can use?
- What a capture would cost per sample, and whether pictures should be built in CI or checked in.

## Resolution

Resolved 2026-12-16 by research and a spike on macOS (M1 Max). Findings, pictures of every sample and
the spike's `capture-samples.sh` are on the branch `research/docs-sample-screenshots`
(`compose/docs/research/docs-sample-screenshots.md`, `compose/spikes/sample-screenshots/`).

- **Every sample captures headless, with no code change**: run its own executable with
  `RAVEN_HEADLESS=1 RAVEN_BACKEND=metal RAVEN_SCALE=2 RAVEN_SNAP=out.png`. Raven reads them in
  `Rinit_ex` (`src/widget/headless.c`), so compose-raven's `application {}` picks them up: it draws
  offscreen on Metal on a fixed 1/60 s clock, writes a PNG per window (`out.2.png` …) and exits 0.
- **Measured**: all 32 samples with a `launch-*` script exited 0 with a 2× PNG; 15.5 s for the set once
  linked (most 0.1–0.4 s; `glass` 1.6 s, `music` 1.4 s, `lottie` 4 s as it never settles); 9.9 MB of
  PNGs. **Linking is the cost**: about 8 minutes cold for libraven and all samples.
- **Metal** needs nothing installed; Vulkan through MoltenVK gave byte-identical pictures.
  `RAVEN_SCALE=2` renders at 2×, so text is sharp. Fonts match the screen (Raven's embedded font).
- **Glass inside the window renders.** Not capturable: what macOS draws itself (a transparent
  window's desktop backdrop, native child views such as OpenGL and WKWebView, native dialogs).
- **A GitHub macOS runner can do it**: upstream's `macos-latest` jobs already pass `test_render_metal`
  and `test_golden` against Metal goldens. No MoltenVK, display or Screen Recording permission needed.
- **Not the route**: `renderPreview` in `compose-raven-test` (one composable, headless Vulkan only, so
  it skips on a runner; a Metal option could come later for the catalogue); Raven MCP's
  `ui.screenshot` (live apps only); `runRavenTest` (the null backend draws nothing).
- **Samples needing care**: `pdf` needs `RAVEN_PDFIUM`; `viewport-vulkan` needs Vulkan (MoltenVK);
  `map` draws markers but no tiles headless (cause not found); `viewport-opengl` and `web-view` can't
  be captured by Raven. Some samples show compiled-in local paths (`web-view`'s address bar).
- **Options**: `RAVEN_THEME=Light` forces the light look (per sample: it suits `hello` and `glass`,
  not `music`). `RAVEN_SCRIPT` drives a state other than the first (`click`, `type`, `settle`,
  `snap NAME`), useful for the catalogue; `RAVEN_FRAMES=N` caps how long an animation gets to settle.
- **Recommendation**: build the pictures in the docs CI job on the macOS runner, Metal at 2×, not
  checked in, from a per-sample list of settings (PDFium, scripts, exclusions).
- **Decided with the user** (2026-12-16): the pictures are **built in the docs CI job** on the macOS
  runner, from a per-sample list of settings, never checked in, with the samples' build cached;
  `viewport-opengl` and `web-view` get hand-taken pictures, checked in. Build ticket:
  [Docs: sample screenshots in the docs build](../0553-docs-sample-screenshots-in-the-docs-build.md).
  The headless map's missing tiles are a bug of their own:
  [Map: no tiles when headless](../0554-map-no-tiles-when-headless.md).
