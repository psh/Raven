---
status: closed
---

# Navigation 3: ListDetailSceneStrategy

A two-pane list-detail scene of compose-raven's own. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Navigation 3: WindowSceneStrategy](archive/0357-navigation-3-windowscenestrategy.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `ListDetailSceneStrategy(minWidthForTwoPanes = 600.dp, listPaneWidth = 300.dp)` with `listPane()` and `detailPane()` metadata: the last list entry and the detail after it side by side when the window is wide enough, single panes otherwise.
- [x] Tests: two panes at a wide window, one at a narrow one, a resize crossing the breakpoint, back from a detail.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`ListDetailSceneStrategy(minWidthForTwoPanes = 600.dp, listPaneWidth = 300.dp)`** with **`listPane()`** and **`detailPane()`** (`ListDetailScene.kt`): at least that wide, the last list entry and the detail after it side by side (a divider between), a list alone with an empty detail pane; narrower, or for other entries, it declines.
- **The window's width**: `WindowInfo.containerSize` (compose-raven-ui, in dp, from the `WindowState` resizes write) read by `NavDisplay`, given to strategies as `SceneStrategyScope.windowWidth`.
- **Tests**: `ListDetailSceneTest` (2): both panes at 900 dp, back from the detail to the list alone; one pane at 500 dp, a resize to 800 dp showing both and to 400 dp one again. Every module's `macosArm64Test` passes.
