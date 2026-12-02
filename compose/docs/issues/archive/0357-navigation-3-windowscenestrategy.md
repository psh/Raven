---
status: closed
---

# Navigation 3: WindowSceneStrategy

Navigation 3 entries in windows of their own. Spec: [8: Navigation 3](../spec.md#navigation-3-phase-3-compose-raven-navigation3). Planned in [Windows: Navigation 3 scenes](archive/0299-windows-navigation-3-scenes.md).

**Depends on:** [Docking: floating panels](archive/0356-docking-floating-panels.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `WindowSceneStrategy` and `WindowSceneStrategy.window(title, size)` metadata: such an entry in its own compose `Window`, an overlay scene, the windows stacking.
- [x] Closing a window (`onCloseRequest`) calling `onBack` until its entry is gone, so the windows opened after it close too.
- [x] Tests: an entry opened in a window found by `onWindow(title)`, closed with `performClose()`, an older window closed taking the newer with it.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`WindowSceneStrategy`** and **`WindowSceneStrategy.window(title, size)`** (`WindowScene.kt`): an entry with that metadata is a `WindowScene`, an overlay scene whose content is a `Window` titled `title`, `size` at first; windows stack over the scene under them.
- **Closing**: the window's `onCloseRequest` calls `onBack` as many times as the back stack (its live size, given to the strategy through `SceneStrategyScope`) reaches past the entry's place, so the entry and the windows opened after it go.
- **Tests**: `WindowSceneTest` (2): an entry opened in a window found by `onWindow("Inspector")`, not in the main window, closed with `performClose()`; an older of two windows closed taking the newer with it. Every module's `macosArm64Test` passes.
