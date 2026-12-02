---
status: closed
---

# Docking: floating panels

Torn-off panels in Raven's floating windows, driven and observed from Compose. Spec: [8: Docking and the file browser](../spec.md#docking-and-the-file-browser-phase-3). Planned in [Windows: torn-off panels as Windows](archive/0298-windows-torn-off-panels-as-windows.md).

**Depends on:** [Testing: several windows, dialogs and popups](archive/0355-testing-several-windows-dialogs-and-popups.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `DockArea(floatMode = DockFloatMode.Window | DockFloatMode.InWindow)` (`Rdock_area_set_float_mode`).
- [x] `DockAreaState.floatPanel(name, position: IntOffset? = null)`, `dockPanel(name)` and `isFloating(name)`, the last snapshot state refreshed with `layout` from the changed callback.
- [x] A key nothing in a floating window consumes reaching its home `Window`'s `onKeyEvent`, through `Rwindow_set_event_hook` on the floating window.
- [x] Tests: a panel floated and docked through the state with `isFloating` following, its `rememberSaveable` surviving the move, a key reaching the home window, `onWindow(panelTitle)` finding the floating window, `InWindow` making a card, closing the floating window docking it back.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`DockArea(floatMode = DockFloatMode.Window | InWindow)`** over `Rdock_area_set_float_mode`.
- **`DockAreaState.floatPanel(name, position)`** (null: where the panel is now), **`dockPanel(name)`** and **`isFloating(name)`**, snapshot state refreshed with `layout` (`Rdock_area_get_panel_window`).
- **Keys**: a new `DockAreaFloatWindow` event (`Rdock_area_set_float_window`) hooks the home `Window`'s key handling onto each floating window (`RavenHost.forwardLeftOverKeys`: the floating area's event callback and the window's event hook), so a key nothing there consumes reaches the home `onKeyEvent`.
- **Test kit**: `onWindow(title)` searches every Raven window, so it finds a panel's floating window; a window's finders take only the nodes whose widgets are in it (a floated panel stays in its home window's tree), through an `accepts` filter on the shared lookups.
- **Tests**: `DockFloatingTest` (4): floated and docked through the state with `isFloating` following and a `rememberSaveable` count kept, `onWindow("Tools")` finding the floating window and `onWindow("Home")` not; a key reaching the home window; closing the floating window docking the panel; `InWindow` making a card and no window. Every module's `macosArm64Test` passes.
