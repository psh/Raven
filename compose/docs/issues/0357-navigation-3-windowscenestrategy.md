---
status: open
---

# Navigation 3: WindowSceneStrategy

Navigation 3 entries in windows of their own. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Docking: floating panels](archive/0356-docking-floating-panels.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `WindowSceneStrategy` and `WindowSceneStrategy.window(title, size)` metadata: such an entry in its own compose `Window`, an overlay scene, the windows stacking.
- [ ] Closing a window (`onCloseRequest`) calling `onBack` until its entry is gone, so the windows opened after it close too.
- [ ] Tests: an entry opened in a window found by `onWindow(title)`, closed with `performClose()`, an older window closed taking the newer with it.
- [ ] The spec's sections checked against what was built.
