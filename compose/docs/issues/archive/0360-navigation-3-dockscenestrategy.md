---
status: closed
---

# Navigation 3: DockSceneStrategy

Back-stack entries as DockArea panels. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: ViewModels](archive/0359-navigation-3-viewmodels.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `DockSceneStrategy(…the DockArea's parameters, onPanelShown, onPanelClosed)` with `dockPanel(initialDock)` metadata: every docked entry a panel, the topmost shown.
- [x] A tab the user picks calling `onPanelShown` (by default moving its key to the top of a mutable back stack); a panel closed calling `onPanelClosed` (by default removing its key); the shown panel read after Raven's changed callback.
- [x] Tests: entries pushed as panels, a tab picked moving the stack, a panel closed popping it, back showing the panel below.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`DockSceneStrategy(movable, tearable, floatMode, onPanelShown, onPanelClosed)`** with **`dockPanel(initialDock, title)`** (`DockScene.kt`): the run of docked entries at the top of the back stack is one `DockScene` (a fixed key), each entry a `Panel` named by its content key, the top entry's tab shown (and the one below when going back).
- **The user's tabs**: a tab picked is the panel newly shown after Raven's changed callback (`DockAreaState.onUserChange`, internal, and `isPanelShown(name)`, public) that isn't the top: `onPanelShown(key)`, by default moving the key to the top of a mutable back stack; a panel closed calls `onPanelClosed(key)`, by default removing it. The strategy scope reads the live back stack for the keys.
- **Tests**: `DockSceneTest` (3): entries pushed as panels with the top shown, back showing the one below; a tab picked moving its key to the top; a panel closed (middle click) leaving the stack. Every module's `macosArm64Test` passes.
