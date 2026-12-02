---
status: open
---

# Navigation 3: DockSceneStrategy

Back-stack entries as DockArea panels. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: ViewModels](archive/0359-navigation-3-viewmodels.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `DockSceneStrategy(…the DockArea's parameters, onPanelShown, onPanelClosed)` with `dockPanel(initialDock)` metadata: every docked entry a panel, the topmost shown.
- [ ] A tab the user picks calling `onPanelShown` (by default moving its key to the top of a mutable back stack); a panel closed calling `onPanelClosed` (by default removing its key); the shown panel read after Raven's changed callback.
- [ ] Tests: entries pushed as panels, a tab picked moving the stack, a panel closed popping it, back showing the panel below.
- [ ] The spec's sections checked against what was built.
