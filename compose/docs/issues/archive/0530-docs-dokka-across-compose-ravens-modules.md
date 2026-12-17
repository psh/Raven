---
status: closed
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: Dokka across compose-raven's modules

From [compose-raven documentation](../0528-compose-raven-documentation.md).

## Question

How Dokka produces one API reference for compose-raven, and what the KDoc already gives it:

- **Setup.** Dokka 2 (the Gradle plugin's current form) on this multi-module, Kotlin/Native-only
  build (`macosArm64`, `linuxX64`): aggregating every public module into one reference, whether it
  runs on a Linux CI runner without the macOS target, and how long it takes.
- **Which modules are public**: which of `compose/`'s modules an app depends on, and which are
  internal (e.g. `compose-raven-native`, which apps never see) and should be left out or hidden.
- **Coverage.** How much of each public module's API has KDoc, and what is missing, measured (Dokka's
  undocumented-declaration report, or a count) on a throwaway spike, not guessed.
- **Linking.** Linking from markdown pages into Dokka's pages, and from Dokka out to the Compose
  runtime's and kotlinx's own API docs.
- **Module and package docs**: where Dokka takes a module's overview page from, and whether the
  existing `README.md`s can serve.

The answer feeds [Docs: pick the site generator](../0532-docs-pick-the-site-generator.md) and the fog's
"KDoc gaps".

## Resolution

Resolved 2026-12-16 by research and a spike on macOS arm64. The findings, a coverage script and the
Dokka setup as a patch (`compose/spikes/dokka/dokka.patch`, not applied) are on the branch
`research/docs-dokka-modules` (`compose/docs/research/docs-dokka-modules.md`). Linux was not run.

- **Setup**: Dokka 2.3.1 works on the Kotlin 2.4.21 Kotlin/Native build with no workarounds. It is
  applied to each public module and aggregated at the root (`dependencies { dokka(project(...)) }`);
  `./gradlew :dokkaGenerate` writes one reference to `compose/build/dokka/html/`, with shared search
  and navigation. The real build should use a `raven.dokka` convention plugin in `build-logic` (an
  init script fails quietly: Dokka can't see the Kotlin plugin across classloaders).
- **Run time** (10-core Mac): 2 min 51 s from an empty build, since Dokka needs the compiled klibs
  (libraven, ThorVG, the icon downloads), so the docs job is a compile job. Dokka alone: 1 min 11 s,
  or 46 s without the extended icons.
- **Public modules (17)**: ui, foundation, material-icons-core, material-icons-extended, vulkan,
  opengl, map, lottie, navigation3, decompose, circuit, voyager (macOS only), xml, ui-test, test,
  compose-raven-mcp and raven-mcp (exposed through compose-raven-mcp's `api`).
- **Left out**: compose-raven-native, `tools/raven-xml2compose`, the samples, the spikes and
  build-logic. **Hidden inside public modules**: `@InternalComposeRavenApi` declarations (326, by
  `suppressAnnotatedWith`), raven-mcp's 13 `@CName` C exports (`suppressedFiles`). Cinterop bindings
  never appear.
- **Coverage** (`reportUndocumented`, icons aside): 2,811 of 4,238 public declarations, 66%. ui 62%
  (758 gaps), foundation 74% (428), test 85%, compose-raven-mcp 86%, ui-test 88%, raven-mcp 54%,
  lottie 54%, circuit 50%, vulkan 48%, xml 46%, map 39%, navigation3 36%. The 11,385 icon getters
  have none, as upstream's icons have none.
- **What the gaps are**: every top-level composable and function is documented. The 1,427 gaps are
  1,008 properties (mostly constructor properties described in the class's prose, without
  `@property`), 183 overrides, 112 types (companions, sealed subclasses, six `*Defaults` objects) and
  124 functions. 190 KDoc links don't resolve and render as plain text.
- **Linking out**: the standard library by default; AndroidX by hand (developer.android.com's
  `package-list`) covers the Compose runtime, lifecycle, savedstate, navigationevent and
  Navigation 3; kotlinx from kotlinlang.org/api. Decompose, Circuit, Voyager, Ktor and the MCP SDK
  stay plain text unless configured.
- **Linking in**: no tooling; the guide links by URL. Paths are predictable (module, package, page in
  kebab case, e.g. `compose-raven-foundation/raven.compose.foundation/-button.html`), so a link
  checker on the built site is the guard. Cross-module links and source links to GitHub work.
  `raven.compose.ui.test` gets two package pages (ui-test and test share it).
- **Module docs**: an `includes` markdown file per module, headed exactly `# Module <name>`, with
  optional `# Package` sections, and fully qualified link names. No module has one yet, and the
  READMEs are for contributors, so each public module needs a short `Module.md`.
- **Linux CI** (from the build files): a Linux runner builds the same reference except
  `compose-raven-voyager` (2 declarations); it needs CMake, the X11 headers and network for ThorVG
  and the icons. On a 16 GB `ubuntu-latest`, cap `org.gradle.workers.max` or the daemon heap.
- **Site size**: with the extended icons, 314 MB in 15,947 files, with an 8.1 MB `navigation.html`
  copied into all 17 module folders and loaded by every page. Without them, 89 MB, 4,830 files and a
  1.3 MB navigation file. Leaving the extended icons out of the reference, or giving them a page of
  their own, is for [Docs: pick the site generator](../0532-docs-pick-the-site-generator.md).
