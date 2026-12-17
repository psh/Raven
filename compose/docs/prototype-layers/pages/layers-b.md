# The layers

The quickest way to see how compose-raven is built is to follow one line of your code all the way
down. Here it is:

```kotlin
Button(onClick = { count++ }) { Text("Add") }
```

```mermaid
flowchart TB
    code["Your code<br/><code>Button(onClick = …) { Text(#quot;Add#quot;) }</code>"]
    runtime["Compose runtime<br/>composition and recomposition"]
    foundation["compose-raven-foundation<br/><code>Button</code> → <code>RavenWidget</code>"]
    ui["compose-raven-ui<br/>RavenNode and RavenApplier"]
    raven["Raven (C)<br/>a button widget: layout, paint, input"]
    gpu["Vulkan<br/>MoltenVK on macOS"]
    code --> runtime --> foundation --> ui --> raven --> gpu
    classDef shared fill:#e3ecff,stroke:#9db5f5,color:#111
    classDef replaced fill:#fff1d6,stroke:#e7b24a,color:#111
    classDef raven fill:#dff5e4,stroke:#6cc283,color:#111
    class runtime shared
    class foundation,ui replaced
    class raven,gpu raven
```

## 1. Your code

You write the same composable you would in Compose Multiplatform. The names, parameters and
defaults follow Compose; only the import changes, to `raven.compose.foundation.Button`.

## 2. The Compose runtime

`androidx.compose.runtime`, the very same artifact Compose Multiplatform uses, runs your function,
remembers `count`, and runs it again when `count` changes. Nothing about state, effects or
recomposition is specific to compose-raven.

> [!NOTE]
> **In Compose Multiplatform** this step is identical. Everything above the runtime is where the two
> part ways.

## 3. compose-raven-foundation

`Button` is a thin declaration. It says which Raven widget it stands for (a button), and binds each
parameter to a property of that widget: `enabled`, the colours, the shape, and `onClick` to the
widget's clicked callback. Its `content` becomes the button's children.

> [!NOTE]
> **In Compose Multiplatform**, `Button` is built from smaller pieces of compose-ui: a `Surface`, a
> `Row`, click handling and a ripple, all measured and drawn by Compose itself.

## 4. compose-raven-ui

The runtime asks compose-raven-ui to add a node. Each **node** stands for exactly one Raven widget,
and the `RavenApplier` keeps Raven's widget tree in step with the runtime's: it adds, moves and
removes widgets as your composition changes. When only `enabled` changes, only that one property is
set again.

> [!NOTE]
> **In Compose Multiplatform**, compose-ui's nodes are its own: it measures, places and draws them
> on a Skia canvas.

## 5. Raven

Raven owns the button from here. It measures it, places it in its parent, paints it, handles the
mouse, keyboard focus and accessibility, and calls your `onClick` back on the UI thread. Raven is a
C library, linked into your executable.

## 6. The platform

Raven draws with Vulkan (through MoltenVK on macOS) into a native window. compose-raven builds for
**macOS on Apple silicon** and **Linux**, with Kotlin/Native: there is no JVM.

## The two stacks, side by side

| | Compose Multiplatform | compose-raven |
|---|---|---|
| Build | Kotlin Multiplatform | Kotlin Multiplatform, Kotlin/Native only |
| Runtime | `androidx.compose.runtime` | the same |
| UI core | compose-ui | `compose-raven-ui` |
| Composables | foundation, Material 3 | `compose-raven-foundation` (no Material 3 yet) |
| Layout and painting | compose-ui, on Skia | Raven's native widgets |
| Targets | Android, iOS, desktop JVM, web | macOS arm64, Linux x64 |

## Further reading

- [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html)
- [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/)
- [Raven](https://github.com/oscar-soirey/Raven)
