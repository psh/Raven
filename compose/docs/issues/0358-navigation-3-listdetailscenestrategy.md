---
status: open
---

# Navigation 3: ListDetailSceneStrategy

A two-pane list-detail scene of compose-raven's own. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: WindowSceneStrategy](archive/0357-navigation-3-windowscenestrategy.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `ListDetailSceneStrategy(minWidthForTwoPanes = 600.dp, listPaneWidth = 300.dp)` with `listPane()` and `detailPane()` metadata: the last list entry and the detail after it side by side when the window is wide enough, single panes otherwise.
- [ ] Tests: two panes at a wide window, one at a narrow one, a resize crossing the breakpoint, back from a detail.
- [ ] The spec's sections checked against what was built.
