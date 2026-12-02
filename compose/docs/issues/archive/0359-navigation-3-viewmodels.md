---
status: closed
---

# Navigation 3: ViewModels

ViewModels in Navigation 3 entries, through AndroidX's decorator. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: ListDetailSceneStrategy](archive/0358-navigation-3-listdetailscenestrategy.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Lifecycle moved from 2.10.0 to 2.11.1 in `libs.versions.toml`, every module building on it.
- [x] Every `Window` providing `LocalViewModelStoreOwner`, its store cleared when the window closes.
- [x] `lifecycle-viewmodel-navigation3` a dependency of `compose-raven-navigation3`; `rememberViewModelStoreNavEntryDecorator()` working in `NavDisplay(entryDecorators)`.
- [x] Tests: a ViewModel kept across recompositions of its entry, cleared when its entry is popped, and one per window.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **Lifecycle 2.11.1** in `libs.versions.toml` (from 2.10.0), with `lifecycle-viewmodel-compose` (`compose-raven-ui`, `api`) and `lifecycle-viewmodel-navigation3` (`compose-raven-navigation3`, `api`); every module builds and its tests pass on it.
- **`LocalViewModelStoreOwner`** provided by every `Window`: `WindowOwners` is a `ViewModelStoreOwner`, its store cleared when the window leaves the composition.
- **`rememberViewModelStoreNavEntryDecorator()`** works in `NavDisplay(entryDecorators)` as AndroidX ships it.
- **Tests**: `ViewModelTest` (2): an entry's ViewModel kept across recompositions, cleared when the entry is popped, a new one when pushed again; one ViewModel per window, cleared when its window closes. Every module's `macosArm64Test` passes.
