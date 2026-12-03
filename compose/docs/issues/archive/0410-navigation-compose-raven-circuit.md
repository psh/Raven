---
status: closed
---

# Navigation: compose-raven-circuit

Circuit's runtime (`circuit-runtime`, `-runtime-presenter`, `circuit-retained` 0.39.0) is runtime-only, matches compose-raven's Compose runtime (1.12.1) and publishes `macosArm64`, `linuxX64` and `mingwX64`. Its UI layer (`circuit-runtime-ui`'s `Ui.Content(state, modifier: Modifier)`, `circuit-foundation`) needs Compose UI, and `circuit-backstack` pulls it in too. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md), proved by `spikes/circuit`. Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

**Depends on:** [Navigation: move compose-raven-navigation3 into compose/navigation](archive/0408-navigation-move-navigation3-into-compose-navigation.md).

## Deliverables

- [x] The module `compose/navigation/compose-raven-circuit` (package `raven.compose.circuit`), with Circuit's runtime modules as `api` dependencies and no `circuit-backstack`, `circuit-runtime-ui` or `circuit-foundation`.
- [x] A back stack of its own and `rememberCircuitNavigator(backStack, onRootPop)`, implementing Circuit's `Navigator` (`goTo`, `pop` with results, `resetRoot`, 0.39's `forward`/`backward`/`peekNavStack`), saveable.
- [x] A `Ui<UiState>` of compose-raven's own (`Content(state, modifier)` with compose-raven's `Modifier`), a `Circuit` builder of presenter and UI factories, `CircuitContent(screen)` and `NavigableCircuitContent(navigator, backStack)`: an outer retained registry, saveable and retained holders per screen, compose-raven's appear transitions.
- [x] The window's back through `navigationevent` (Circuit's own foundation takes it from there too).
- [x] Headless tests: forward and back, pop results, `rememberSaveable` and `rememberRetained` kept while covered, the back keys. A small sample, or a screen in an existing one, and a spec section.

## Resolution

Built on 2026-12-02.

- **The module** `compose/navigation/compose-raven-circuit` (`:compose-raven-circuit`, `projectDir` in `settings.gradle.kts`), package `raven.compose.circuit`, with `circuit-runtime`, `circuit-runtime-presenter` and `circuit-retained` 0.39.0 as `api` dependencies (`libs.circuit.*`); no `circuit-backstack`, `circuit-runtime-ui` or `circuit-foundation`.
- **`Circuit.kt`**: `Ui`, `ui { }`, `Ui.Factory`, `Circuit` and its `Builder` (`addScreen<S, State>` besides the factories), `LocalCircuit`, `CircuitCompositionLocals`, `CircuitContent`, `ScreenTransition`. Contexts are the public `CircuitContext.EMPTY`, as its constructor is `@InternalCircuitApi`.
- **`Navigation.kt`**: `CircuitBackStack` of `CircuitRecord`s (a key each, the result popped back to it) and `rememberCircuitBackStack` (saveable); `rememberCircuitNavigator(backStack, onRootPop)` implementing Circuit's `Navigator` (0.39's `forward`/`backward`/`peekNavStack` over a stack with no forward entries); `rememberAnsweringNavigator<R>`; `NavigableCircuitContent` with an outer retained registry, saveable and retained holders per record, appear transitions and the window's back.
- **Tests** (`CircuitTest`, 5): forward and back, the top screen not pushed again, a root pop to `onRootPop`; `rememberSaveable` and `rememberRetained` kept while covered; a result popped back through an answering navigator, none after a plain pop; the back keys (not popping the root); an unknown screen's unavailable content.
- **`samples/navigation`** gains the Circuit tab (`NavigationSample(initialTab)` for the tests), its test going there and back.
- **Spec**: a row in section 2, a Circuit section, the sample's text.

**Not built here**: `linuxX64` and `mingwX64`, which Circuit's runtime publishes.
