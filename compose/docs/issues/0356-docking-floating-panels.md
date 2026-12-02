---
status: open
---

# Docking: floating panels

Torn-off panels in Raven's floating windows, driven and observed from Compose. Spec: [8: Docking and the file browser](../spec.md#docking-and-the-file-browser-phase-3). Planned in [Windows: torn-off panels as Windows](archive/0298-windows-torn-off-panels-as-windows.md).

**Depends on:** [Testing: several windows, dialogs and popups](archive/0355-testing-several-windows-dialogs-and-popups.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `DockArea(floatMode = DockFloatMode.Window | DockFloatMode.InWindow)` (`Rdock_area_set_float_mode`).
- [ ] `DockAreaState.floatPanel(name, position: IntOffset? = null)`, `dockPanel(name)` and `isFloating(name)`, the last snapshot state refreshed with `layout` from the changed callback.
- [ ] A key nothing in a floating window consumes reaching its home `Window`'s `onKeyEvent`, through `Rwindow_set_event_hook` on the floating window.
- [ ] Tests: a panel floated and docked through the state with `isFloating` following, its `rememberSaveable` surviving the move, a key reaching the home window, `onWindow(panelTitle)` finding the floating window, `InWindow` making a card, closing the floating window docking it back.
- [ ] The spec's sections checked against what was built.
