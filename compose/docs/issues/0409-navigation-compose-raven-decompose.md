---
status: open
---

# Navigation: compose-raven-decompose

Decompose's core (`com.arkivanov.decompose:decompose` 3.6.2, Essenty 2.7.1) has no Compose dependency and runs under compose-raven; only `extensions-compose`, which needs foundation and animation, has to be replaced. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md), proved by `spikes/decompose`. Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

**Depends on:** [Navigation: move compose-raven-navigation3 into compose/navigation](archive/0408-navigation-move-navigation3-into-compose-navigation.md).

## Deliverables

- [ ] The module `compose/navigation/compose-raven-decompose` (package `raven.compose.decompose`), with `decompose` as an `api` dependency, on `macosArm64` and `linuxX64` (Decompose publishes no `mingwX64`: noted).
- [ ] `Value<T>.subscribeAsState()`; `Children(stack, modifier, transition)` showing the active child, each child's saveable state kept while it is in the stack, with compose-raven's appear transitions as `NavDisplay` has them (no predictive back, no pages).
- [ ] The window's back given to Essenty: a `NavigationEventHandler` on the window's `NavigationEventDispatcher` calling `BackDispatcher.back()`, enabled as `BackDispatcher.isEnabled`.
- [ ] A root `ComponentContext` for a window (`rememberRootComponentContext()` or a `defaultComponentContext` like Decompose's own): Essenty's lifecycle following the window's lifecycle, StateKeeper over saved state, a `BackDispatcher` bridged as above.
- [ ] Headless tests: forward and back, `rememberSaveable` and StateKeeper kept, the back keys, child lifecycles. A small sample, or a screen in an existing one, and a spec section.
