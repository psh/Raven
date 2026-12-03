---
status: open
---

# Navigation: compose-raven-circuit

Circuit's runtime (`circuit-runtime`, `-runtime-presenter`, `circuit-retained` 0.39.0) is runtime-only, matches compose-raven's Compose runtime (1.12.1) and publishes `macosArm64`, `linuxX64` and `mingwX64`. Its UI layer (`circuit-runtime-ui`'s `Ui.Content(state, modifier: Modifier)`, `circuit-foundation`) needs Compose UI, and `circuit-backstack` pulls it in too. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md), proved by `spikes/circuit`. Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

**Depends on:** [Navigation: move compose-raven-navigation3 into compose/navigation](archive/0408-navigation-move-navigation3-into-compose-navigation.md).

## Deliverables

- [ ] The module `compose/navigation/compose-raven-circuit` (package `raven.compose.circuit`), with Circuit's runtime modules as `api` dependencies and no `circuit-backstack`, `circuit-runtime-ui` or `circuit-foundation`.
- [ ] A back stack of its own and `rememberCircuitNavigator(backStack, onRootPop)`, implementing Circuit's `Navigator` (`goTo`, `pop` with results, `resetRoot`, 0.39's `forward`/`backward`/`peekNavStack`), saveable.
- [ ] A `Ui<UiState>` of compose-raven's own (`Content(state, modifier)` with compose-raven's `Modifier`), a `Circuit` builder of presenter and UI factories, `CircuitContent(screen)` and `NavigableCircuitContent(navigator, backStack)`: an outer retained registry, saveable and retained holders per screen, compose-raven's appear transitions.
- [ ] The window's back through `navigationevent` (Circuit's own foundation takes it from there too).
- [ ] Headless tests: forward and back, pop results, `rememberSaveable` and `rememberRetained` kept while covered, the back keys. A small sample, or a screen in an existing one, and a spec section.
