---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Windows: torn-off panels as Windows

## Question

Whether DockArea's floating, torn-off panels become real compose-raven `Window`s, with their own window-level settings (title, size, `onCloseRequest`), and how that meets the panel's place in the DockArea ([DockArea and HeaderBar extras](0105-dockarea-and-headerbar-extras.md)). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **Not compose `Window`s.** Torn-off panels stay in Raven's floating windows. Raven makes the window when a tab is dragged out (titled with the panel's title, sized from the panel) and moves the panel's widget into a floating DockArea there. Closing the window, or double-clicking its tab, docks its panels back, so it needs no `onCloseRequest`. The panel's content stays in its home window's composition, with its state, effects and CompositionLocals. A torn-off panel as a real `Window` is ruled out of scope: its nodes would have to move to another composition, which Compose can't do, and Raven makes the window itself.
- **`DockArea(floatMode = DockFloatMode.Window | DockFloatMode.InWindow)`** over `Rdock_area_set_float_mode`: a native floating window, or a card inside the window. Window flags and a custom header for floating windows (`Rdock_area_set_float_window`) are left out, keeping it slim, so Raven's defaults apply.
- **`DockAreaState`** gains `floatPanel(name, position: IntOffset? = null)` (`Rdock_area_float_panel`), `dockPanel(name)` (`Rdock_area_dock_panel`), and `isFloating(name)` (`Rdock_area_get_panel_window`), snapshot state refreshed with `layout` from Raven's changed callback. The saved layout already holds floating panels.
- **Keys reach the home window.** A key nothing in a floating window consumes goes to its home `Window`'s `onKeyEvent`, through Raven's window event hook (`Rwindow_set_event_hook`) on the floating window, so the app's shortcuts work while a torn-off panel has the focus. The spec's note that window-level settings refer to the original window stays, with this added.
- **No Raven change.**
- **Tests**: `onWindow(panelTitle)` ([Windows: tests of several windows](0297-windows-tests-of-several-windows.md)) reaches a floating window.
- **Proof**: tests through `runRavenTest`: a panel floated and docked through the state, with `isFloating` following; its `rememberSaveable` surviving the move; a key in the floating window reaching the home `onKeyEvent`; `onWindow(panelTitle)` finding the floating window; `InWindow` making a card, not a window; and closing the floating window docking the panel back. `samples/workspace` stays as it is. Batch 14's sample or test app is chosen in [Windows: Navigation 3 scenes](../0299-windows-navigation-3-scenes.md).
- **Glossary**: **Floating window**.
