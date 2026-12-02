---
status: open
---

# Navigation 3: ViewModels

ViewModels in Navigation 3 entries, through AndroidX's decorator. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: ListDetailSceneStrategy](archive/0358-navigation-3-listdetailscenestrategy.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Lifecycle moved from 2.10.0 to 2.11.1 in `libs.versions.toml`, every module building on it.
- [ ] Every `Window` providing `LocalViewModelStoreOwner`, its store cleared when the window closes.
- [ ] `lifecycle-viewmodel-navigation3` a dependency of `compose-raven-navigation3`; `rememberViewModelStoreNavEntryDecorator()` working in `NavDisplay(entryDecorators)`.
- [ ] Tests: a ViewModel kept across recompositions of its entry, cleared when its entry is popped, and one per window.
- [ ] The spec's sections checked against what was built.
