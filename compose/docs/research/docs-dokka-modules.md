# Dokka across compose-raven's modules

Research for [Docs: Dokka across compose-raven's modules](../issues/0530-docs-dokka-across-compose-ravens-modules.md)
(map: [compose-raven documentation](../issues/0528-compose-raven-documentation.md)). Checked
2026-12-16 on `compose-raven` at `45eb0a32`, with a throwaway spike on an Apple-silicon Mac
(macosArm64, 10 cores, 32 GB, JDK 17, Gradle 9.8.2, Kotlin 2.4.21) and Dokka **2.3.1**, the
current release ([Gradle Plugin Portal metadata](https://plugins.gradle.org/m2/org/jetbrains/dokka/org.jetbrains.dokka.gradle.plugin/maven-metadata.xml):
`<release>2.3.1</release>`, updated 2026-12-08).

## The answer

- **Dokka 2.3.1 works on this build as it is.** The Dokka Gradle plugin goes on the root project and
  on each public module. The root collects the modules with `dependencies { dokka(project(...)) }`,
  and `./gradlew :dokkaGenerate` writes one HTML reference to `compose/build/dokka/html/`, with a
  folder per module and one search and navigation over all of them. The plugin's v2 mode is the
  default, so no flag is needed. The Kotlin/Native-only, one-target-per-host setup needs nothing
  special: the plugin reads the `nativeMain` source sets from the Kotlin plugin, and Dokka's K2
  analysis reads the Kotlin 2.4.21 klibs. Nothing failed.
- **Run time.** On this Mac, from a fresh `compose/build`, `:dokkaGenerate` took **2 min 51 s**.
  That time includes what Dokka needs first: libraven through CMake, ThorVG, the icon downloads, and
  compiling the klibs of the modules that the documented modules depend on. With those already built,
  Dokka alone took **1 min 10 s**. Without `compose-raven-material-icons-extended`, it took **46 s**.
  Each module runs in its own Dokka worker JVM, and even the smallest module takes 11 s. Running the
  workers in parallel is what keeps the total down.
- **Public modules (17)**: `compose-raven-ui`, `-foundation`, `-material-icons-core`,
  `-material-icons-extended`, `-vulkan`, `-opengl`, `-map`, `-lottie`, `-navigation3`,
  `-decompose`, `-circuit`, `-voyager` (macOS only), `-xml`, `-ui-test`, `-test`,
  `compose-raven-mcp` and `raven-mcp`. `raven-mcp` counts as public because `compose-raven-mcp`
  exposes it with `api`, so its `McpServerConfig`, `McpCall`, `McpToolSpec` and the rest reach apps.
  **Internal**: `compose-raven-native`, which every module takes with `implementation`, and
  `tools/raven-xml2compose` (a command-line program), the samples, the spikes and `build-logic`.
  Within the public modules, `suppressAnnotatedWith("raven.compose.ui.InternalComposeRavenApi")`
  hides the binding layer: 326 uses of the annotation, checked in the spike. `suppressedFiles` hides
  `raven-mcp`'s 13 `@CName` C exports.
- **Coverage (strict, as Dokka's `reportUndocumented` counts it).** Leaving out the icon getters,
  **2,811 of 4,238 public declarations have KDoc (66%)**. `compose-raven-ui` has 62%,
  `-foundation` 74%, `-test` 85%, `-navigation3` 36% and `-map` 39%. **Every top-level composable
  and function is documented.** The 1,427 gaps are almost all members:
  - 1,008 properties, mostly constructor properties that the class's own KDoc describes in prose;
    Dokka counts them as undocumented because the codebase doesn't use `@property`.
  - 183 overrides (`equals`, `hashCode`, `toString`, interface members).
  - 112 types: companion objects, sealed subclasses, and six `*Defaults` objects.
  - 124 functions.

  The 11,385 icon getters have no KDoc, as upstream Compose's icons have none.
- **Linking out works.** The Compose runtime, Navigation 3, navigationevent and savedstate resolve to
  developer.android.com through AndroidX's `package-list`. The Kotlin standard library is linked by
  default, and kotlinx-datetime, -serialization and -coroutines resolve once their kotlinlang.org
  roots are configured. **Linking in** from Markdown pages means using Dokka's stable URL scheme,
  `<module>/<package>/<kebab-name>.html`, for example
  `compose-raven-foundation/raven.compose.foundation/-button.html`. No link checker covers it.
- **Module overview pages come from `includes`**: Markdown files whose top-level heading reads
  exactly `# Module <name>`, with optional `# Package <fqn>` sections. The aggregate's landing page
  takes the root publication's `includes`. No module has such a file today. The only READMEs are
  `compose/README.md` and the icon modules' `icons/README.md`, which are written for contributors and
  have no `# Module` heading, so they can't be used as they are. Each public module needs a short
  `Module.md`.
- **Linux CI: yes, in theory, but not tested here.** No Linux host was available. Docker's daemon
  wasn't running, and `linuxX64` on this arm64 Mac would run under emulation. The build files show
  that a Linux runner builds the same reference except `compose-raven-voyager`, which
  `settings.gradle.kts` includes only on macOS (its 2 declarations). The `appleMain` and `linuxMain`
  source sets hold only `internal actual` functions, so no other public API depends on the host. A
  Linux runner needs the same toolchain as the normal compile, because Dokka depends on the cinterop
  and compiled klibs: CMake and the X11 headers for libraven, `cc` for the glibc shim, and network
  access for ThorVG and the icons.

## Coverage per module

Measured with `reportUndocumented = true`, `documentedVisibilities(Public)`, and
`InternalComposeRavenApi` suppressed:

- **Undocumented**: the number of Dokka `Undocumented:` warnings.
- **Declarations**: the module's entries in the reference's search index
  (`build/dokka/html/scripts/pages.json`), less constructors, which `reportUndocumented` never
  reports.

[`spikes/dokka/coverage.py`](../../spikes/dokka/coverage.py) produces the table from the log and the
index. The `raven-mcp` row leaves out its 13 C exports, measured again with `suppressedFiles`.

| Module | Declarations | Undocumented | Documented | Undoc. types | Undoc. top-level | Undoc. members | of which `equals`/`hashCode`/`toString`/`close` |
|---|---:|---:|---:|---:|---:|---:|---:|
| compose-raven-ui | 1,990 | 758 | 62% | 57 | 51 | 650 | 97 |
| compose-raven-foundation | 1,638 | 428 | 74% | 38 | 7 | 383 | 20 |
| compose-raven-test | 161 | 24 | 85% | 0 | 0 | 24 | 0 |
| raven-mcp | 103 | 47 | 54% | 5 | 0 | 42 | 1 |
| compose-raven-navigation3 | 78 | 50 | 36% | 4 | 0 | 46 | 0 |
| compose-raven-map | 61 | 37 | 39% | 2 | 0 | 35 | 0 |
| compose-raven-vulkan | 42 | 22 | 48% | 1 | 0 | 21 | 0 |
| compose-raven-xml | 39 | 21 | 46% | 1 | 0 | 20 | 2 |
| compose-raven-mcp | 35 | 5 | 86% | 1 | 0 | 4 | 0 |
| compose-raven-circuit | 34 | 17 | 50% | 1 | 0 | 16 | 1 |
| compose-raven-lottie | 24 | 11 | 54% | 0 | 0 | 11 | 1 |
| compose-raven-ui-test | 17 | 2 | 88% | 0 | 0 | 2 | 1 |
| compose-raven-opengl | 8 | 3 | 62% | 0 | 0 | 3 | 1 |
| compose-raven-decompose | 6 | 2 | 67% | 0 | 0 | 2 | 0 |
| compose-raven-voyager | 2 | 0 | 100% | 0 | 0 | 0 | 0 |
| **All but icons** | **4,238** | **1,427** | **66%** | 110 | 58 | 1,259 | 124 |
| compose-raven-material-icons-core | 296 | 285 | 4% | 5 | 280 | 0 | 0 |
| compose-raven-material-icons-extended | 11,105 | 11,105 | 0% | 0 | 11,105 | 0 | 0 |

Undocumented declarations by kind, from each declaration's signature in the search index, all
modules but the icons:

| Kind | Count |
|---|---:|
| Properties (`val`/`var`) | 1,008 |
| Overrides (any `override`) | 183 |
| Functions | 124 |
| Types (classes, objects, companions) | 112 |

**What is missing, in practice:**

- **compose-raven-ui**:
  - 133 in `graphics.vector`: `PathNode`'s 22 subclasses and their coordinates.
  - 74 in `animation.core`: the 35 `Ease*` constants, and the properties of `SpringSpec` and
    `TweenSpec`.
  - Value classes' companions: `Color`, `Offset`, `Dp` and the like.
  - `dp`, `sp`, `em`, `isSpecified` and `isUnspecified` in `unit` and `graphics`.
- **compose-raven-foundation**:
  - `ButtonDefaults`, `TextFieldDefaults`, `SliderDefaults`, `CheckboxDefaults`, `SwitchDefaults`
    and `RadioButtonDefaults`.
  - The interaction classes (`PressInteraction.Press` and the like).
  - Overloads of `padding`, `size`, `width`, `height`, `widthIn` and `heightIn`.
  - Hundreds of state and colour properties.
- **compose-raven-test**: `NodeInteraction`'s `assert…` functions, `onFirst`, `onLast`, and the
  injection scopes' `width`, `height` and `center`.
- **raven-mcp**: `McpAccessible`'s and `McpServerConfig`'s properties, and the `McpHints` and
  `McpAccessibleStates` constants.

Two caveats for whoever sets the bar:

- **Prose versus tags.** Much of the gap is a matter of where the text is, not whether it
  exists. Properties are 1,008 of the 1,427 gaps (about 70%). Many of them are constructor
  properties that the class's KDoc already describes in prose. Each one stays "undocumented" until
  it gets an `@property` tag or its own KDoc. Only 5 files in the `compose-raven-*` modules'
  `nativeMain` use `@property` or `@param` at all.
- **Broken links.** Dokka also logged **190 "Couldn't resolve link"** warnings: 100 in ui, 43 in
  navigation3, 35 in foundation, 10 in circuit and 2 in opengl. Most are `[name]` links to
  parameters (`[current]`, `[index]`), or to types from dependencies that the file doesn't import
  (`[NavigationEventDispatcher]`, `[Composer]`). These links render as plain text.

## Setup that worked

The spike is [`spikes/dokka/dokka.patch`](../../spikes/dokka/dokka.patch). It touches the root
`build.gradle.kts` and `gradle/libs.versions.toml`, and is **not applied on this branch**: the main
build files are unchanged. Two more files go with it:

- [`spikes/dokka/modules/`](../../spikes/dokka/modules/), the module docs that the patch points at.
- [`spikes/dokka/coverage.py`](../../spikes/dokka/coverage.py), the coverage count.

To run it:

```sh
cd compose
git apply spikes/dokka/dokka.patch
./gradlew :dokkaGenerate > dokka.log 2>&1     # writes build/dokka/html/index.html
python3 spikes/dokka/coverage.py dokka.log build/dokka/html/scripts/pages.json
git apply -R spikes/dokka/dokka.patch
```

The essentials of the patch:

```kotlin
// gradle/libs.versions.toml:  dokka = "2.3.1"
//                             dokka = { id = "org.jetbrains.dokka", version.ref = "dokka" }
plugins { alias(libs.plugins.dokka) }                       // root build.gradle.kts

publicModules.forEach { path ->                             // the 17 modules above
    project(path) {
        apply(plugin = "org.jetbrains.dokka")
        extensions.configure<DokkaExtension> {
            dokkaSourceSets.configureEach {
                documentedVisibilities(VisibilityModifier.Public)
                suppressAnnotatedWith.add("raven.compose.ui.InternalComposeRavenApi")
                reportUndocumented.set(true)
                if (path.contains("material-icons")) suppressGeneratedFiles.set(false)
                if (path == ":raven-mcp") suppressedFiles.from("src/nativeMain/kotlin/raven/mcp/Exports.kt")
                includes.from(/* spikes/dokka/modules/<module>.md, when it exists */)
                sourceLink {
                    localDirectory.set(rootDir.resolve(".."))
                    remoteUrl("https://github.com/psh/Raven/blob/compose-raven")
                    remoteLineSuffix.set("#L")
                }
                externalDocumentationLinks.register("androidx") {
                    url("https://developer.android.com/reference/kotlin/")
                    packageListUrl("https://developer.android.com/reference/kotlin/androidx/package-list")
                }
                // and kotlinx-datetime, kotlinx.serialization, kotlinx.coroutines at kotlinlang.org/api/…
            }
        }
    }
}
dokka {
    moduleName.set("compose-raven")
    dokkaPublications.html { includes.from("spikes/dokka/modules/compose-raven.md") }
}
dependencies { publicModules.forEach { dokka(project(it)) } }
```

Notes from the spike:

- **The plugin has to share a classloader with the Kotlin plugin.** In compose-raven, the root
  build script loads the Kotlin plugin (`apply false`), so applying Dokka in the same `plugins {}`
  block works. Loading Dokka from an init script was ruled out without being run. The plugin looks
  up the Kotlin plugin's extension and, if that class isn't visible from its own classloader,
  catches `ClassNotFoundException` and `NoClassDefFoundError` and returns null instead of failing
  ([`findExtensionLenient.kt`](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/internal/findExtensionLenient.kt)).
  Dokka would then run without seeing the source sets.
- **For the real build**, a `raven.dokka` convention plugin in `build-logic` would replace the
  root's `project(path) { … }` block. That means adding the Dokka plugin to `build-logic`'s
  dependencies beside `kotlin-gradle-plugin`, and each public module adding `id("raven.dokka")`, as
  Dokka's docs recommend
  ([dokka-gradle.md, multi-project configuration](https://github.com/Kotlin/dokka/blob/v2.3.1/docs/topics/runners/dokka-gradle.md)).
- **The icons are generated.** They go to `build/generated/ravenIcons/kotlin`, and
  `suppressGeneratedFiles` defaults to true, which suppresses `build/generated`
  ([`DokkaBasePlugin.kt` L187-L195](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/DokkaBasePlugin.kt#L187-L195)).
  Without `suppressGeneratedFiles.set(false)`, the icon modules come out empty.
- **What Dokka builds first.** Dokka's classpath for a Kotlin/Native compilation is
  `compilation.compileDependencyFiles`
  ([`KotlinAdapter.kt` L480-L503](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/adapters/KotlinAdapter.kt#L480-L503)).
  So `dokkaGenerate` builds the cinterop klibs (libraven through CMake, and ThorVG), and compiles the
  klibs of every project dependency (ui, foundation, ui-test, icons-core, native, raven-mcp). In
  practice, the docs job is a compile job.
- **Worker processes.** By default each module's Dokka runs in a separate worker process with a
  2 GB heap and a 1 GB metaspace limit
  ([`DokkaExtension.kt` L298-L325](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/DokkaExtension.kt#L298-L325),
  [`DokkaBasePlugin.kt` L114](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/DokkaBasePlugin.kt#L114)).
  On a GitHub `ubuntu-latest` runner (4 CPUs, 16 GB), 4 workers at 2 GB plus the 8 GB daemon heap
  set in `gradle.properties` fill the memory. A docs job should cap `org.gradle.workers.max` or the
  daemon heap.
- **v2 mode is the default.** It is `V2EnabledWithHelpers`
  ([`PluginFeaturesService.kt` L224](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/internal/PluginFeaturesService.kt#L224)),
  so no `gradle.properties` flag is needed.
- **Dokka's analysis compiler is newer than the build's.** Dokka 2.3.1's K2 analysis is built
  against Kotlin compiler `2.5.0-RC` (`kotlin-compiler-k2` in its
  [`libs.versions.toml`](https://github.com/Kotlin/dokka/blob/v2.3.1/gradle/libs.versions.toml)),
  so the build's Kotlin 2.4.21 metadata is older than what Dokka reads. Nothing went wrong.

## Run time and size

Each run is `./gradlew :dokkaGenerate`. The worker times come from `--profile`, with modules
running in parallel.

| Run | Wall time |
|---|---|
| Fresh `compose/build`: CMake, ThorVG, icons, klib compiles, then Dokka | 2 min 51 s |
| Dokka only: inputs built, `--no-build-cache`, every Dokka task re-run | 1 min 11 s; 1 min 10 s with `--profile` |
| Dokka only, without `compose-raven-material-icons-extended` | 46 s |
| Per-module Dokka workers | ui 41 s, foundation 41 s, icons-extended 37 s, icons-core 23 s, the rest 11–22 s; aggregation 13 s |

**Size:**

- **With the extended icons**: 314 MB and 15,947 files. `navigation.html` is 8.1 MB, and a copy goes
  into the root and into each of the 17 module folders.
- **Without them**: 89 MB, 4,830 files, and a 1.3 MB `navigation.html`.

This is well inside the GitHub Pages limits, but each page loads the navigation tree, so the 11,105
extended icon getters cost every reader. Ticket 0532 may want to leave the extended icons out of the
reference, or give them a page of their own.

## Linking

- **From Dokka out.**
  - **Kotlin standard library**: linked by default (`kotlinStdlib` at `kotlinlang.org/api/core/`);
    3,303 pages in the spike link to it.
  - **AndroidX**: Dokka's built-in AndroidX link is only enabled for Android projects
    ([`DokkaBasePlugin.kt` L233-L247](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/DokkaBasePlugin.kt#L233-L247)),
    so the spike registers it by hand. Its `package-list` (972 packages) includes
    `androidx.compose.runtime`, `.runtime.saveable`, `androidx.lifecycle`, `.lifecycle.compose`,
    `.lifecycle.viewmodel`, `androidx.navigation3.runtime`, `androidx.navigationevent` and
    `androidx.savedstate`. Checked: `@Composable`, `@Immutable` and Navigation 3's types link to
    `developer.android.com/reference/kotlin/androidx/...`.
  - **kotlinx-datetime, kotlinx.serialization and kotlinx.coroutines**: link with just
    `url("https://kotlinlang.org/api/<lib>/")`. Each serves a `package-list` with `module:` lines,
    and `LocalTime` links to `kotlinlang.org/api/kotlinx-datetime/...`.
  - **Not configured**: Decompose, Circuit, Voyager, Ktor and the MCP SDK. Their types, such as
    `ChildStack`, show as plain text. Linking them needs each project's published `package-list`,
    which was not looked up.
- **From Markdown into Dokka.** There is no tool for this: the guide links by URL. Dokka's page
  paths are stable and predictable:
  - a module folder (named by its project path), then the package, then the page;
  - a class is `-kebab-name/index.html`, and a function or property is `kebab-name.html`;
  - capitals become `-` plus the lowercase letter
    ([`DokkaLocationProvider.kt` L168-L190](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-subprojects/plugin-base/src/main/kotlin/org/jetbrains/dokka/base/resolvers/local/DokkaLocationProvider.kt#L168-L190)),
    so `OpenGLViewport` becomes `-open-g-l-viewport.html`.

  Examples from the spike:
  - `compose-raven-foundation/raven.compose.foundation/-button.html`
  - `compose-raven-ui/raven.compose.ui/-window.html`
  - `compose-raven-ui/raven.compose.ui/application.html`

  Overloads share one page. Only a link checker run over the built site catches a rename.
- **Inside Dokka.** Cross-module links work: OpenGL's `Modifier` links to
  `../../compose-raven-ui/raven.compose.ui/-modifier/index.html`. KDoc-style `[fq.Name]` links in a
  module doc resolve, but a short name like `[OpenGLTexture]` did not resolve in the spike, so module
  docs should use fully qualified names.
- **Source links.** Each declaration links to
  `https://github.com/psh/Raven/blob/compose-raven/compose/<path>#L<line>`.
- **Its own `package-list`.** Dokka writes one at the site root, `$dokka.format:html-v1` with
  `module:` sections and 83 lines, so other Dokka sites can link to compose-raven.
- **A package split across modules.** `raven.compose.ui.test` is split between `compose-raven-ui-test`
  (the matchers) and `compose-raven-test` (the harness), so the reference has two package pages of
  that name, one under each module.

## Module and package docs

Dokka takes a module's overview from the Markdown files passed to `includes`. The file's first-level
headings must read exactly **`# Module <module name>`** or **`# Package <qualified name>`**
([dokka-module-and-package-docs.md](https://github.com/Kotlin/dokka/blob/v2.3.1/docs/topics/dokka-module-and-package-docs.md);
`includes` in [dokka-gradle-configuration-options.md](https://github.com/Kotlin/dokka/blob/v2.3.1/docs/topics/dokka-gradle-configuration-options.md)).
In a multi-module build, the module name is the project's name. The aggregated landing page takes the
root publication's `includes`.

In the spike, `spikes/dokka/modules/compose-raven-opengl.md`, with a `# Module` and a `# Package`
section, appeared on the module's page and on its package's page. `compose-raven.md` became the
text of the landing page, above the list of modules.

**The existing READMEs can't serve as they are:**

- No public module has a README or `Module.md`.
- `compose/README.md` is the build's contributor guide.
- The icon modules' `icons/README.md` explain the pin and how to update it.

None of them has a `# Module` heading. A short `Module.md` in each public module, a few lines
for each, is the cheapest route. Ticket 0532 can decide whether the guide's module pages and these
files share text.

## Evidence

- Spike logs, run on this Mac:
  - The fresh run took 2 min 51 s: 75 tasks, 71 executed, 4 from cache. It logged 12,830
    `Undocumented:` warnings and 190 `Couldn't resolve link` warnings.
  - The re-runs took 1 min 11 s and 46 s.
  - The `--profile` report gives the per-task times above.
- Dokka source at [v2.3.1](https://github.com/Kotlin/dokka/tree/v2.3.1) (commit `f2ceafb1`):
  - [`ReportUndocumentedTransformer.kt`](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-subprojects/plugin-base/src/main/kotlin/org/jetbrains/dokka/base/transformers/documentables/ReportUndocumentedTransformer.kt)
    skips parameters, packages, modules, constructors, synthetic declarations and non-public ones.
    It reports the rest when they have no documentation, and doesn't take an overridden member's
    KDoc into account.
  - [`SuppressedByAnnotationsDocumentableFilterTransformer.kt`](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-subprojects/plugin-base/src/main/kotlin/org/jetbrains/dokka/base/transformers/documentables/SuppressedByAnnotationsDocumentableFilterTransformer.kt)
    drops declarations directly annotated with a listed annotation, before merging, and therefore
    before the undocumented report. `InternalComposeRavenApi` targets classes, functions and
    properties only, never files, so it is always on the declaration itself
    (`compose-raven-ui/src/nativeMain/kotlin/raven/compose/ui/InternalComposeRavenApi.kt`).
  - [`DokkaSourceSetSpec.kt`](https://github.com/Kotlin/dokka/blob/v2.3.1/dokka-runners/dokka-gradle-plugin/src/main/kotlin/engine/parameters/DokkaSourceSetSpec.kt)
    exposes `suppressAnnotatedWith`, `suppressedFiles` and `suppressGeneratedFiles` to Gradle.
- Dokka docs:
  - [Gradle](https://kotlinlang.org/docs/dokka-gradle.html): aggregation with `dokka(project(...))`,
    a subfolder per module.
  - [Configuration options](https://kotlinlang.org/docs/dokka-gradle-configuration-options.html).
  - [Module documentation](https://kotlinlang.org/docs/dokka-module-and-package-docs.html).

  The same pages are under `docs/topics/` at the tag.
- compose-raven:
  - [spec section 2](../spec.md#2-modules-and-build) and each module's `build.gradle.kts` give the
    `api` and `implementation` edges behind the public/internal split.
  - `settings.gradle.kts` includes voyager on macOS only.
  - `build-logic/src/main/kotlin/raven.native-target.gradle.kts` sets one target per host.
  - `build-logic/src/main/kotlin/raven.compose-icons.gradle.kts` puts the generated icons in
    `build/generated/ravenIcons/kotlin`.
