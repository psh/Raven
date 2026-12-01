---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: [0297, 0298]
assignee: Paul Hawke
---

# Windows: Navigation 3 scenes

## Question

Which Navigation 3 scenes compose-raven ships: a `WindowSceneStrategy` that opens entries as separate `Window`s (closing calls `onBack`), list-detail scenes, the ViewModel entry decorator (`lifecycle-viewmodel-navigation3`), and a docking scene that shows back-stack entries as `DockArea` panels (showing a panel pushes its key; a tab picked or a panel closed reports back so the stack follows). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **`WindowSceneStrategy`**: an entry with `metadata = WindowSceneStrategy.window(title, size)` opens in its own compose `Window`, as an overlay scene the way a dialog entry is, and such windows stack. Closing a window (`onCloseRequest`) calls `onBack` until its entry is gone, so closing an older window closes the ones opened after it too, as a back stack would. In tests, `onWindow(title)` reaches it ([Windows: tests of several windows](0297-windows-tests-of-several-windows.md)).
- **`ListDetailSceneStrategy(minWidthForTwoPanes = 600.dp, listPaneWidth = 300.dp)`**, compose-raven's own, since Compose's lives in `material3-adaptive-navigation3`, which needs Compose UI. With `listPane()` and `detailPane()` metadata, the last list entry and the detail entry after it show side by side when the window is wide enough, and as single panes when it isn't. There is no extra pane.
- **ViewModels**: AndroidX's `rememberViewModelStoreNavEntryDecorator()` from `lifecycle-viewmodel-navigation3`, used as it is. It has macOS, Linux and Windows variants from 2.11.0 and depends only on the Compose runtime, `runtime-saveable`, `navigation3-runtime` (1.0.1 or later), `lifecycle-viewmodel-compose`, `savedstate` and `savedstate-compose`: no Compose UI. compose-raven's lifecycle version goes from 2.10.0 to 2.11.1, the decorator becomes a dependency of `compose-raven-navigation3`, and every `Window` provides `LocalViewModelStoreOwner`, with a store cleared when the window closes.
- **`DockSceneStrategy(…the DockArea's parameters, onPanelShown: (key) -> Unit, onPanelClosed: (key) -> Unit)`**, with `dockPanel(initialDock)` metadata. Every docked entry on the back stack is a `DockArea` panel, and the topmost is the panel shown (`showPanel`). A tab the user picks calls `onPanelShown`, which by default moves its key to the top of a mutable back stack. A panel the user closes calls `onPanelClosed`, which by default removes its key. So the stack follows the user. Which panel is shown is read after Raven's changed callback (`Rdock_area_is_panel_shown`). No Raven change.
- **Batch 14's proof**: `samples/music`, which already navigates with `NavDisplay`, gains a "Now playing" entry opened in its own window through `WindowSceneStrategy`, and a list-detail layout of albums and their tracks. Headless tests cover the docking scene, the ViewModel decorator, [Windows: tests of several windows](0297-windows-tests-of-several-windows.md) and [Windows: torn-off panels as Windows](0298-windows-torn-off-panels-as-windows.md).
- Batch 14 needs no Raven change, only the lifecycle bump.
