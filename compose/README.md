# Compose Bindings

Compose runtime sits below UI, Foundation and Material.  Projects like "mosaic" build on Compose runtime
to provide a custom rendering (mosaic offers text in a terminal).

## Compose UI

Today, compose-ui is tightly bound to the Skia rendering engine, and that means the standard "foundation"
components are also tightly bound to Skia

## Raven

See: https://github.com/oscar-soirey/Raven

Today, Raven allows code (in C) or XML to define the UI.  It would be natural to add a "compose-raven"
layer that maps between the core compose runtime and the Raven widgets and rendering, mimicing the 
current compose-ui layer, using mosaic as a template / role-model to follow.

## Building

compose-raven is a standalone Gradle build in this directory. It needs a JDK 17 or newer and CMake,
and it builds only the target of the host it runs on: `macosArm64` on an Apple silicon Mac,
`linuxX64` on Linux (with the X11 development package). Gradle builds libraven itself, with Raven's
CMake build, into `build/raven/<target>`.

```sh
./gradlew build        # libraven, the modules and the samples
./gradlew allTests     # the headless tests
```

From the repository root, use `./compose/gradlew -p compose allTests`.

`:compose-raven-native:checkRavenLinkerOpts`, part of every build, fails when the linker options in
`compose-raven-native/src/nativeInterop/cinterop/raven.def` drift from `RAVEN_LIBRARIES` in Raven's
`CMakeLists.txt`.

## Testing an app

`compose-raven-test` runs an app's UI headless, with no display or GPU, the way compose-raven's own
tests do. Add it to the app's test source set, and write tests as with Compose's `ComposeUiTest`:

```kotlin
kotlin {
    sourceSets.nativeTest.dependencies { implementation(project(":compose-raven-test")) }
}
```

```kotlin
import raven.compose.ui.test.runRavenTest

class CounterTest {
    @Test
    fun itCounts() = runRavenTest {
        setContent { Counter() }
        onNodeWithText("Add").performClick()
        onNodeWithText("Count: 1").assertExists()
    }
}
```

`setApplicationContent { }` hosts the app's own `Window` instead. Each test starts a fresh Raven,
and fails if Raven reports an error or a widget outlives the test. The finders, actions and
assertions are listed in [the spec](docs/spec.md#public-test-module-phase-4); each sample's tests
show them in use.

The matchers, the finding and the actions live underneath, in `compose-raven-ui-test`, which
`compose-raven-test` brings with it. They have no `kotlin.test` in them, so Raven MCP's UI tools can
use them in a running app too. Apps don't need to depend on that module themselves.

## Running the samples

Each sample folder has a launch script that builds the sample for this machine and runs it, from
any directory, passing its arguments on:

```sh
samples/hello/launch-hello
samples/notepad/launch-notepad README.md
```

The scripts are `launch-hello`, `launch-components`, `launch-notepad`, `launch-notes`, `launch-overlay`,
`launch-themes`, `launch-animations`, `launch-glass`, `launch-editor`, `launch-workspace`,
`launch-music`, `launch-resources`, `launch-effects`, `launch-carousel`, `launch-plot`, `launch-charts`, `launch-icons`, `launch-diff-view`, `launch-web-view`, `launch-map`, `launch-pdf`, `launch-git-history`, `launch-studio`, `launch-blocks`, `launch-board`, `launch-sketch`, `launch-lottie`, `launch-navigation`, `launch-sqlite-browser`, `launch-viewport-opengl`, `launch-viewport-vulkan` and `launch-xml-translator`; they share `samples/launch-sample`, which picks the target (`macosArm64` on
an Apple silicon Mac, `linuxX64` on Linux), links the release executable with Gradle and starts it.

`samples/notes` is the list of notes every language's samples have. Started with `RAVEN_MCP=1`, it
serves `notes.add`, `notes.list` and `notes.delete` to agents through `compose-raven-mcp`, and the
UI tools too with `RAVEN_MCP_UI=1` (see [`docs/mcp.md`](docs/mcp.md)).

Each sample is an executable. Kotlin/Native's run tasks also build and start it:

```sh
./gradlew :samples:hello:runReleaseExecutableMacosArm64   # macOS (Apple silicon)
./gradlew :samples:hello:runReleaseExecutableLinuxX64     # Linux (x64)
```

The linked program is `samples/hello/build/bin/<target>/releaseExecutable/hello.kexe`, which can
be started directly. `runDebugExecutable...` and `debugExecutable/` are the debug build.

`samples/components`, the port of Raven's `examples/components` (cards of your own, added from
code), runs the same way: `./gradlew :samples:components:runReleaseExecutableMacosArm64`, or
`samples/components/build/bin/<target>/releaseExecutable/components.kexe`.

`samples/notepad` runs the same way (`:samples:notepad:runReleaseExecutable...`). Its linked
program opens a file given on its command line:

```sh
samples/notepad/build/bin/macosArm64/releaseExecutable/notepad.kexe README.md
```

`samples/overlay` (`./gradlew :samples:overlay:runReleaseExecutableMacosArm64`, `overlay.kexe`)
is a borderless window that is seen through, with an opacity slider, a backdrop to choose, and the
four `BlurStyle`s over coloured stripes. What shows through is up to the window system, and the
panel says what it obtained: Windows 10 and 11 blur the desktop, and Mica and Acrylic need Windows
11; X11 needs a compositor (and KWin for the blur), and without one the window is opaque and says
so; on macOS the desktop shows as it is, unblurred. Close it with its Close button.

`samples/themes`, the port of Raven's `examples/themes` (looks, theme files, an accent, a card with
a theme of its own, Markdown), runs the same way: `./gradlew :samples:themes:runReleaseExecutableMacosArm64`,
or `samples/themes/build/bin/<target>/releaseExecutable/themes.kexe`. It reads the theme files and
`notes.md` from Raven's `examples/themes`, whose path the build writes into it; give another folder
as its first argument. Edit those files while it runs and the window follows.

`samples/carousel`, the port of Raven's `examples/carousel` (an onboarding in five pages over
`HorizontalPager`, with switches for loop, autoplay and vertical pages, and Back and Next), runs
the same way: `./gradlew :samples:carousel:runReleaseExecutableMacosArm64`, or `carousel.kexe`.

`samples/plot`, the port of Raven's `examples/plot` (four plots: readings with markers and a
scatter, a live signal on two Y axes, a Bode plot whose cutoff is dragged, and a million points on
a symmetric logarithm), runs the same way: `./gradlew :samples:plot:runReleaseExecutableMacosArm64`,
or `plot.kexe`.

`samples/charts`, the port of Raven's `examples/charts` (a store dashboard: KPI tiles with
sparklines, a pie, a donut, two gauges with bands and a heatmap, the data moving every second),
runs the same way: `./gradlew :samples:charts:runReleaseExecutableMacosArm64`, or `charts.kexe`.

`samples/icons` is a gallery of the bundled Material icons (`compose-raven-material-icons-core` and
`-extended`): every icon in a lazy grid, core and extended each shown or not, found by name, in any
of the five styles, at 18 to 96 dp, and right to left. `./gradlew :samples:icons:runReleaseExecutableMacosArm64`, or `icons.kexe`. Its tests also
write nine previews to `samples/icons/build/previews/`.

`samples/diff-view`, the port of Raven's `examples/diff_view` (two versions of `server.c`, read from
that example where it is, side by side or in one column, with the spaces, the case and the context
switched, Previous and Next, a review note, and a note added on a clicked line), runs the same way:
`./gradlew :samples:diff-view:runReleaseExecutableMacosArm64`, or `diff-view.kexe`.

`samples/web-view`, the port of Raven's `examples/web_view` (Raven's `welcome.html`, read from that
example where it is, in the system's web engine, with Back, Forward, Reload, Home and an address
bar, a colour picker tinting the page, "Ask the page for its size", and the page's messages;
without an engine, Raven's message in its place), runs the same way:
`./gradlew :samples:web-view:runReleaseExecutableMacosArm64`, or `web-view.kexe`.

`samples/map`, the port of Raven's `examples/map` (a raster `MapView` that works offline: tiles of
the world drawn by the sample from that example's `world.h`, sixteen cities whose markers fly to
them, World, Europe, Americas, Asia and the zoom buttons; `RAVEN_MAP_TILE_DIR` reads real tiles from
files instead), runs the same way: `./gradlew :samples:map:runReleaseExecutableMacosArm64`, or
`map.kexe`.

`samples/pdf`, the port of Raven's `examples/pdf` (a PDF viewer over `PdfView`: the invoice of three
pages it writes with `buildPdf`, or the file given as its argument, with Open..., Save..., Print...,
Previous and Next, the zoom and the fit; the pages need PDFium, see `RAVEN_PDFIUM`), runs the same
way: `./gradlew :samples:pdf:runReleaseExecutableMacosArm64`, or `pdf.kexe`.

`samples/git-history`, a sample of compose-raven's own (a small git history viewer: the commits of
a repository beside the selected one's changes in a `DiffView`, over libgit2, which must be
installed: see [its README](samples/git-history/README.md)), runs the same way:
`launch-git-history [folder]`.

`samples/studio`, the port of Raven's `examples/studio` (a node graph whose links refuse a loop, its
selection coloured from a `ColorPicker`, over a timeline of clips, keys and markers played by a
`TimelineState`, with the looks of both and the theme picked from boxes), runs the same way:
`launch-studio`.

`samples/blocks`, a sample of compose-raven's own (a turtle: a `BlockEditor` of move, turn, pen,
repeat and if blocks; Run steps through the script clicked last, each block glowing as it runs, and
a `Canvas` draws the path), runs the same way: `launch-blocks`.

`samples/board`, a sample of compose-raven's own for gestures and drag (cards in columns, dragged
within and between them; a tap selects, a double tap renames, a long press opens a card's menu;
notes' text dragged between cards; a header that collapses as a column scrolls; handles that
resize the columns), runs the same way: `launch-board`.

`samples/sketch`, a sample of compose-raven's own for touch and the pen (a drawing page: a pen's
strokes as wide as it presses and as dark as it stands upright, its eraser, a finger drawing too, two
fingers, a trackpad's pinch or Ctrl with the wheel zooming the page, and a long press on a stroke
offering Delete), runs the same way: `launch-sketch`.

`samples/effects`, the port of Raven's `examples/effects` (Raven's eight built-in effects as cards,
and two shaders of the application, one reading what is behind it), runs the same way:
`./gradlew :samples:effects:runReleaseExecutableMacosArm64`, or `effects.kexe`. It reads `wave.spv`
and `liquid.spv` from Raven's `examples/effects`, whose path the build writes into it.

`samples/viewport-opengl`, the port of Raven's `examples/viewport_opengl` (a cube drawn with
OpenGL on a native child window over the viewport, a speed slider, a wireframe switch and the GL
renderer), runs the same way on macOS: `./gradlew :samples:viewport-opengl:runReleaseExecutableMacosArm64`,
or `viewport-opengl.kexe`. It draws in OpenGL 3.2 core, as `compose-raven-opengl`'s context is, where
the C example uses OpenGL 1.1. Linux waits for GLX.

`samples/viewport-vulkan`, the port of Raven's `examples/viewport_vulkan` (a Vulkan scene in the UI
two ways: the app's own image shown as a texture, and drawn in Raven's render pass), runs the same
way: `./gradlew :samples:viewport-vulkan:runReleaseExecutableMacosArm64`, or `viewport-vulkan.kexe`.
It compiles against the Vulkan headers Raven's build found or fetched; `-PravenVulkanInclude=<folder>`
names others.

`samples/resources` isn't a port: it checks Compose's `composeResources/` (a drawable, a font and a
file, read through the generated `Res`) with the `raven.compose-resources` plugin of `build-logic`,
which an app of this repository applies to get `Res` and the folder copied beside its executables. `samples/resources-embedded` builds the same code and files with `ravenResources { embed = true }`:
one executable with every file inside it.

Raven XML becomes Kotlin with `raven-xml2compose` (`tools/raven-xml2compose`, over the
`compose-raven-xml` module): `raven-xml2compose ui/ --out <dir> --package app.ui [--main main.xml] [--werror]`
writes one Kotlin file per XML file. An app of this repository gets the same during its build with
the `raven.compose-xml` plugin (`ravenXml { packageName = "app.ui"; main = "main.xml" }`, the XML in
`src/nativeMain/xml/`). `samples/xml-examples` is its check: every XML file of Raven's `examples/`
translated through the plugin and compiled.

`samples/animations`, the port of Raven's `examples/animations` (transitions played on demand, cards
that pop in, springs that follow the pointer, the island with the speed and reduce-motion
controls), runs the same way: `./gradlew :samples:animations:runReleaseExecutableMacosArm64`, or
`samples/animations/build/bin/<target>/releaseExecutable/animations.kexe`.

`samples/glass`, the port of Raven's `examples/glass` (the glass look, panels of frosted, tinted and
clear glass floating over a page that scrolls under them, a player whose time moves), runs the same
way: `./gradlew :samples:glass:runReleaseExecutableMacosArm64`, or
`samples/glass/build/bin/<target>/releaseExecutable/glass.kexe`; `glass.kexe light` starts with the
light glass.

`samples/editor`, the port of Raven's `examples/editor` (an outliner, a scene rendered in software on
every core, a profiler, properties and a log), runs the same way:
`./gradlew :samples:editor:runReleaseExecutableMacosArm64`, or
`samples/editor/build/bin/<target>/releaseExecutable/editor.kexe`.

`samples/workspace`, the port of Raven's `examples/workspace` (docked panels whose layout is saved
and restored, a file browser opening files in new panels, materials, an island), runs the same
way: `./gradlew :samples:workspace:runReleaseExecutableMacosArm64`, or
`samples/workspace/build/bin/<target>/releaseExecutable/workspace.kexe`.

`samples/music`, the port of Raven's `examples/music` (a music player with no sound: pages in a
`NavDisplay`, the player's themes or any look of Raven, the accent following the cover, an island
in the notch), runs the same way: `./gradlew :samples:music:runReleaseExecutableMacosArm64`, or
`samples/music/build/bin/<target>/releaseExecutable/music.kexe`. It reads the theme files and the
covers of `examples/music` where they are. As the C example, it takes `RAVEN_MUSIC_LOOK` (a look's
name), `RAVEN_MUSIC_PAGE` (`album`, `playlist`, `search`, `genres`, `library` or `settings`),
`RAVEN_MUSIC_PAUSED` and `RAVEN_MUSIC_ISLAND` from the environment.

Running an app (not the tests) needs a Vulkan driver:

- **macOS**: MoltenVK, from `brew install molten-vk` or the Vulkan SDK. Raven loads it by name,
  and compose-raven apps carry `/opt/homebrew/lib` in their rpath, so Homebrew's copy is found
  with no `DYLD_*` variable.
- **Linux**: the Vulkan loader and a driver for the GPU (`libvulkan1` and Mesa on Debian and
  Ubuntu).

## Writing the docs

The documentation site is the guide in `docs/guide/`, built with [Zensical](https://zensical.org)
from `mkdocs.yml`, and the API reference, built with Dokka from every module that applies
`raven.dokka`. Set up Zensical once, in a virtual environment here (`.venv/` is ignored):

```sh
python3 -m venv .venv && .venv/bin/pip install -r requirements.txt
```

Then:

```sh
.venv/bin/zensical serve      # the guide alone, reloading as you write, at http://127.0.0.1:8000/
./gradlew docsSite            # the whole site, guide and API reference, into build/site/
```

`docsSite` builds in strict mode: a broken link or anchor fails it. The API reference lives under
`api/`, so a guide page links into it by its path, such as
`api/compose-raven-foundation/raven.compose.foundation/-button.html`. A module's overview page is its
`Module.md`, headed exactly `# Module <name>`. Set `SITE_URL` to build for an address other than
`http://127.0.0.1:8000/`, and `ZENSICAL` to use a Zensical from elsewhere.
