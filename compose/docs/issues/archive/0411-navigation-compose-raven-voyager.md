---
status: closed
---

# Navigation: compose-raven-voyager

Voyager's `voyager-navigator` and `voyager-screenmodel` (2.2.21-1.10.3) run under compose-raven as they are: `Navigator`, `CurrentScreen` and `ScreenModel` need only the runtime. Its macOS `BackHandler` does nothing, so the window's back has to be given to it. Caveats: Voyager publishes no Linux or Windows variants, is built against Kotlin 2.2.21 and Compose 1.10, and isn't actively maintained upstream. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md), proved by `spikes/voyager`. Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

**Depends on:** [Navigation: move compose-raven-navigation3 into compose/navigation](archive/0408-navigation-move-navigation3-into-compose-navigation.md).

## Deliverables

- [x] The thin module `compose/navigation/compose-raven-voyager` (package `raven.compose.voyager`), `macosArm64` only, with `voyager-navigator` and `voyager-screenmodel` as `api` dependencies.
- [x] `VoyagerBackHandler(navigator)` (or the back wired inside a `RavenNavigator` wrapper): a `NavigationEventHandler` on the window's dispatcher calling `navigator.pop()`, enabled while `canPop`.
- [x] Headless tests: forward and back, `ScreenModel` kept while covered and disposed when popped, the back keys. A spec section stating the caveats; `voyager-transitions`, tabs and bottom sheets left out.

## Resolution

Built on 2026-12-02.

- **The module** `compose/navigation/compose-raven-voyager` (`:compose-raven-voyager`), package `raven.compose.voyager`, with `voyager-navigator` and `voyager-screenmodel` as `api` dependencies (`libs.voyager.*`). `settings.gradle.kts` includes it on macOS hosts only, as Voyager has no Linux or Windows variants; for the same reason it isn't in `samples/navigation`, which builds everywhere.
- **`VoyagerBackHandler(navigator)`**: a `NavigationEventHandler` on the window's dispatcher calling `navigator.pop()`, enabled as `canPop` (read in composition, so pushes and pops update it). **`RavenNavigator(screen, content)`**: Voyager's `Navigator` with the handler inside.
- **Tests** (`VoyagerTest`, 4): forward and back; a `ScreenModel` kept while covered and disposed when popped, `rememberSaveable` kept; the back keys popping while they can, not the root; the handler inside Voyager's own `Navigator`.
- **Spec**: a row in section 2 and a Voyager section with the caveats. Every module's `macosArm64Test` passes.
