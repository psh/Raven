# The layers

compose-raven is Compose for [Raven](https://github.com/oscar-soirey/Raven): the same Compose runtime
you already know, driving Raven's native widgets instead of compose-ui's Skia canvas. If you know
Compose Multiplatform, most of what you write carries over. What changes is **who lays out and draws
the UI**.

<div class="legend">
  <span class="layer shared">Shared: the same artifact</span>
  <span class="layer replaced">Replaced: same API shape, new implementation</span>
  <span class="layer raven">Raven: does the work compose-ui does</span>
  <span class="layer platform">Platform</span>
  <span class="layer missing">Not in compose-raven</span>
</div>

<div class="stacks">
  <div class="stack">
    <h4>Compose Multiplatform</h4>
    <div class="layer replaced"><b>Material 3</b><code>androidx.compose.material3</code></div>
    <div class="layer replaced"><b>Foundation</b>Row, Column, LazyColumn, BasicTextField, gestures</div>
    <div class="layer replaced"><b>Compose UI</b>Modifier, layout, measuring, drawing, input, semantics</div>
    <div class="layer platform"><b>Skia</b>through Skiko; the platform's graphics on Android</div>
    <div class="layer shared"><b>Compose runtime</b>composition, recomposition, snapshot state</div>
    <div class="layer platform"><b>Android · iOS · desktop (JVM) · web</b></div>
  </div>
  <div class="stack">
    <h4>compose-raven</h4>
    <div class="layer missing"><b>Material 3</b>not yet: on hold</div>
    <div class="layer replaced"><b><code>compose-raven-foundation</code></b>the composables, each a thin wrapper over one Raven widget</div>
    <div class="layer replaced"><b><code>compose-raven-ui</code></b>the host and windows, Modifier, Dp, the Applier that turns nodes into widgets</div>
    <div class="layer raven"><b>Raven</b>native widgets: layout, painting, text, input, accessibility (C, linked statically)</div>
    <div class="layer shared"><b>Compose runtime</b>the very same <code>androidx.compose.runtime</code></div>
    <div class="layer platform"><b>macOS (Apple silicon) · Linux</b>Vulkan, through MoltenVK on macOS</div>
  </div>
</div>
<div class="stacks-base">
  <div class="layer base"><b>Kotlin Multiplatform</b>the Gradle plugin and toolchain both build with; compose-raven uses Kotlin/Native only, no JVM</div>
</div>

## Layer by layer

| Layer | Compose Multiplatform | compose-raven | Same artifact? |
|---|---|---|---|
| Build | Kotlin Multiplatform, `org.jetbrains.compose` plugin | Kotlin Multiplatform, the Compose compiler plugin only | Compiler plugin: yes |
| State and composition | `androidx.compose.runtime` | `androidx.compose.runtime` 1.12.1 | **Yes** |
| Lifecycle, saved state, ViewModel | `androidx.lifecycle`, `androidx.savedstate` | the same, hosted by each `Window` | **Yes** |
| Navigation | Navigation 3, Decompose, Circuit, Voyager | the same runtimes, with small adapter modules | Runtime: **yes**; UI layer: replaced |
| UI core | `compose-ui` | `compose-raven-ui` | No: replaced |
| Composables | `compose-foundation` | `compose-raven-foundation` | No: replaced |
| Material | `material3`, `material-icons-*` | the icons only (`compose-raven-material-icons-*`) | No: replaced |
| Resources | `compose-resources` (`Res`) | `raven.compose-resources` (`Res`, same layout) | No: replaced |
| Testing | `compose-ui-test` | `compose-raven-test` | No: replaced |
| Layout and drawing | compose-ui measures and draws every pixel | **Raven** lays out and paints its widgets | — |
| Targets | Android, iOS, desktop JVM, web | macOS arm64, Linux x64 (Windows planned) | — |

## What this means for your code

- **Your state code doesn't change.** `remember`, `mutableStateOf`, `LaunchedEffect`, `derivedStateOf`
  and ViewModels are the same classes from the same artifacts.
- **Your UI code mostly carries over.** Names, parameters and defaults follow Compose. The places
  they differ are listed in [Differences from Compose](concepts.md).
- **A composable is a widget.** Each node in the tree stands for exactly one Raven widget. Raven,
  not Compose, measures and paints it, so a custom `Layout` or `Canvas` works differently from
  compose-ui.
- **Imports change.** `androidx.compose.foundation.*` becomes `raven.compose.foundation.*`.

## Further reading

- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html): setting up a project.
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/): the stack compose-raven sits beside.
- [Thinking in Compose](https://developer.android.com/develop/ui/compose/mental-model): the runtime's model, which compose-raven keeps.
- [Raven](https://github.com/oscar-soirey/Raven): the C library underneath.
