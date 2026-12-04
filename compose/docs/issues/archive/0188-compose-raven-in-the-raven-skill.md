---
status: closed
---

# compose-raven in the raven skill: compose.md, and renderPreview

The `raven` skill ([The raven agent skill](0181-the-raven-agent-skill.md)) covers C and main Raven's
12 bindings. Kotlin/Native reaches Raven only through compose-raven, which the design left for later
("a `compose.md` can join later", [Guidance for agents](../../agent-skills.md#guidance-for-agents)).
This ticket adds it. Asked for on 2026-11-24, and kept apart from 0181.

**Depends on:** [The raven agent skill](0181-the-raven-agent-skill.md).

## Deliverables

- [x] `skills/raven/languages/compose.md`, hand-written, since bindgen doesn't generate compose-raven.
  It covers: `runRavenTest` and `FoundNode` (compose-raven-ui-test); `McpTool` and compose-raven's
  `ui.*` tools; XML variants through `raven_preview`, then folded in by `raven-xml2compose`; and
  `tag=` in selectors.
- [x] `renderPreview` in `compose-raven-test`, as [Previews](../../agent-skills.md#compose-raven)
  designs it. It needs `RavenHost` to offer headless Vulkan, and skips with a message without it.
- [x] `SKILL.md`'s list of language files names `compose.md`.

Verifying the skills on compose-raven's samples stays deferred, as
[0157](../maps/0157-raven-works-with-the-matt-pocock-skills.md) decided.

## Resolution

Done on 2026-12-03.

- **`RavenHost` offers headless Vulkan**: `headlessVulkan = true` with `headless = true` starts Raven
  on `R_BACKEND_VULKAN` with no window system, and `uiScale` sets `RInitDesc.ui_scale`. Both default
  to what was there before, so every other host is unchanged.
- **`renderPreview`** (`compose-raven-test`, `Preview.kt`) is as designed:
  - **What it does**: it hosts the content in a `Window` of the size given, under an
    application-level `RavenTheme(dark = darkTheme)`, waits for idle, and calls
    `Rwindow_save_preview` at the scale Raven started at. It makes the folders the path needs, and
    returns whether it wrote the file.
  - **When it skips**: it prints a message and returns false where Raven can't start on headless
    Vulkan, or where the capture is refused with `R_ERROR_BACKEND`.
  - **When it fails**: an exception from the content, an error from Raven, or any other reason the
    file can't be written fails the test.
  - **Checked**: `PreviewTest`'s six tests pass on this machine (MoltenVK). They check a
    420x260 PNG, an 840x520 one at 2x in the dark theme, a write to `/dev/null/…` failing with its
    message, a throwing composable failing, `runRavenTest` working after a preview, and the skip.
    Raven falls back to other copies of MoltenVK, so Vulkan can't be hidden from outside the
    process. The skip is tested instead through an internal overload on the null backend, which
    starts but can't capture. The PNGs were looked at: crisp at 2x, light and dark as asked.
  - **Suites**: the whole of `compose-raven-test` (16 tests) and `compose-raven-ui` (158) still pass.
- **`skills/raven/languages/compose.md`** covers:
  - the harness (`runRavenTest`, finding, acting, checking, idle, what fails a test), with
    `FoundNode` as the layer it shares with the `ui.*` tools;
  - `renderPreview`;
  - XML variants through `raven_preview`, then `raven-xml2compose`. The translation was run on
    `examples/notes/notes.xml`: its warnings name what has no composable yet (`<Shortcut>`,
    `<ListView>`), which the file tells the agent to put back by hand;
  - `McpConfig`, `McpTool` and compose-raven's `ui.*` tools;
  - `tag=` in place of `widget=`.
- **`SKILL.md`** names `compose.md` and compose-raven. Its description, and the plugin's in
  `gen_skill.py` (regenerated, `bindgen.py --check` clean), now say "or Kotlin through
  compose-raven", so a Kotlin app can find the skill. `claude plugin validate .` passes.
- **Docs**: [agent-skills.md](../../agent-skills.md#compose-raven) records what was built, and
  [api-coverage.md](../../api-coverage.md) counts `Rwindow_save_preview`: `raven_window.h` 53 of
  110, 994 functions in all.
- **Not run**: the `compose.md` test snippet is the sample's own pattern, not compiled as written.
  The skills on compose-raven's samples stay deferred (0157).
