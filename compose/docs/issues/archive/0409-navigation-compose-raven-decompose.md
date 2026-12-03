---
status: closed
---

# Navigation: compose-raven-decompose

Decompose's core (`com.arkivanov.decompose:decompose` 3.6.2, Essenty 2.7.1) has no Compose dependency and runs under compose-raven; only `extensions-compose`, which needs foundation and animation, has to be replaced. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md), proved by `spikes/decompose`. Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

**Depends on:** [Navigation: move compose-raven-navigation3 into compose/navigation](archive/0408-navigation-move-navigation3-into-compose-navigation.md).

## Deliverables

- [x] The module `compose/navigation/compose-raven-decompose` (package `raven.compose.decompose`), with `decompose` as an `api` dependency, on `macosArm64` and `linuxX64` (Decompose publishes no `mingwX64`: noted).
- [x] `Value<T>.subscribeAsState()`; `Children(stack, modifier, transition)` showing the active child, each child's saveable state kept while it is in the stack, with compose-raven's appear transitions as `NavDisplay` has them (no predictive back, no pages).
- [x] The window's back given to Essenty: a `NavigationEventHandler` on the window's `NavigationEventDispatcher` calling `BackDispatcher.back()`, enabled as `BackDispatcher.isEnabled`.
- [x] A root `ComponentContext` for a window (`rememberRootComponentContext()` or a `defaultComponentContext` like Decompose's own): Essenty's lifecycle following the window's lifecycle, StateKeeper over saved state, a `BackDispatcher` bridged as above.
- [x] Headless tests: forward and back, `rememberSaveable` and StateKeeper kept, the back keys, child lifecycles. A small sample, or a screen in an existing one, and a spec section.

## Resolution

Built on 2026-12-02.

- **The module** `compose/navigation/compose-raven-decompose` (Gradle path `:compose-raven-decompose`, `projectDir` in `settings.gradle.kts`), package `raven.compose.decompose`, with `decompose` 3.6.2 as an `api` dependency (`libs.decompose`). Built and tested on `macosArm64`; Decompose publishes no `mingwX64`.
- **`subscribeAsState`**, **`Children(stack, modifier, transition) { child -> }`** (the content takes Decompose's `Child.Created`, as its own `Children` does; each child's saveable state keyed by its key or configuration, kept while in the stack, removed when it leaves; `StackTransition(push, pop)` over Raven's appear transitions), and **`rememberRootComponentContext()`**: Essenty's `LifecycleRegistry` follows the window's lifecycle and is destroyed (with the `InstanceKeeperDispatcher`) when it leaves the composition; the `StateKeeperDispatcher` is registered with the window's `SavedStateRegistry` (encoded with savedstate's serialization) and restored from it; a `BackDispatcher` bridged to the window's `NavigationEventDispatcher`, enabled as `BackDispatcher.isEnabled`.
- **Tests** (`DecomposeTest`, 5): forward and back; saveable state kept while covered; the back keys through Essenty, nothing taken at the root; the lifecycle (root RESUMED, a covered child CREATED, the active one RESUMED, all DESTROYED and the InstanceKeeper destroyed when the composition leaves); the saved state's provider holding a StateKeeper from which a new root shows the same stack and value.
- **`samples/navigation`** (new): a tab per library, the Decompose tab first; its test goes there and back by button and by Cmd+[.
- **Spec**: a row in section 2, a Decompose section, and the sample in section 10.

**Not checked**: restoring a window's saved state from a previous run (compose-raven's windows don't yet restore across launches); the test checks what is saved and that it restores.
