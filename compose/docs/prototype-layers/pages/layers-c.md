# The layers

You already have a Compose Multiplatform app, or know how one is built. This page shows what
compose-raven keeps, what it swaps and what it drops, one dependency at a time.

## Your build file

=== "Compose Multiplatform"

    ```kotlin
    plugins {
        kotlin("multiplatform")
        id("org.jetbrains.kotlin.plugin.compose")
        id("org.jetbrains.compose")
    }

    kotlin {
        jvm("desktop")
        sourceSets.commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.components.resources)
        }
    }
    ```

=== "compose-raven"

    ```kotlin
    plugins {
        kotlin("multiplatform")
        id("org.jetbrains.kotlin.plugin.compose")
        // no org.jetbrains.compose
    }

    kotlin {
        macosArm64()
        linuxX64()
        sourceSets.nativeMain.dependencies {
            // Planned coordinates; until they're published, see Getting started.
            implementation("io.github.psh:compose-raven-foundation:<version>")
        }
    }
    ```

`compose-raven-foundation` brings `compose-raven-ui` and the Compose runtime with it.

## Dependency by dependency

| You use today | With compose-raven | |
|---|---|---|
| Kotlin Multiplatform plugin | the same | **Keep** |
| Compose compiler plugin | the same | **Keep** |
| `org.jetbrains.compose` plugin | not used | **Drop** |
| `compose.runtime` | `androidx.compose.runtime`, the same code | **Keep** |
| `lifecycle`, `savedstate`, ViewModel | the same artifacts | **Keep** |
| Navigation 3, Decompose, Circuit, Voyager | the same runtimes plus an adapter module | **Keep** + adapter |
| `compose.ui` | `compose-raven-ui` | **Swap** |
| `compose.foundation` | `compose-raven-foundation` | **Swap** |
| `compose.material3` | none yet | **Drop** |
| `material-icons-core`, `-extended` | `compose-raven-material-icons-core`, `-extended` | **Swap** |
| `compose.components.resources` | the `raven.compose-resources` plugin, same `composeResources/` layout | **Swap** |
| `compose.uiTest` | `compose-raven-test` | **Swap** |
| JVM, Android, iOS, web targets | `macosArm64`, `linuxX64` | **Swap** |

New things you can add, with no Compose Multiplatform equivalent: Raven MCP (let an AI agent drive
your app), a translator from Raven XML to Compose, Vulkan and OpenGL viewports, maps and Lottie.

## Why the swap: who draws

```mermaid
flowchart LR
    subgraph cmp["Compose Multiplatform"]
        direction TB
        a1[your composables] --> a2[compose-ui<br/>measures and draws] --> a3[Skia]
    end
    subgraph cr["compose-raven"]
        direction TB
        b1[your composables] --> b2[compose-raven-ui<br/>one node per widget] --> b3[Raven<br/>measures and draws] --> b4[Vulkan]
    end
```

compose-ui draws every pixel itself. compose-raven hands each composable to a **Raven widget**, and
Raven lays it out and paints it. That is why the composables are replaced and the runtime isn't.

## What you give up, and what you get

| You give up | You get |
|---|---|
| Material 3 | native-looking widgets with Raven's themes and glass |
| Android, iOS and web | a small native executable, with no JVM |
| compose-ui's custom drawing and layout, in full | Raven's own widgets: code editor, tree table, date pickers, charts, maps |

## Further reading

- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html): targets and source sets.
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/): what you're coming from.
- [Raven](https://github.com/oscar-soirey/Raven): the C library underneath.
