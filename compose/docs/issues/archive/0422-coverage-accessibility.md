---
status: closed
---

# Coverage: accessibility

Four left in accessibility. Filed from the [ceiling count](../../api-coverage.md#ceiling).

4 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Accessibility

- `Raccessibility_set_color_filter`: A filter on the colors of the interface (pictures and viewports keep theirs).
- `Rwidget_set_accessible_action`: Explicit screen-reader press action, including for custom widgets. NULL removes the override. Does not change pointer or keyboard handling. Disabled widgets (including disabled ancestors) cannot be pressed.
- `Rwidget_set_accessible_checked`: Override the checked state: 1 checked, 0 unchecked, -1 restores the widget's default (not checkable for a custom widget). The application owns this state; a press callback updates it when appropriate.
- `Raccessible_act`: Expands, collapses, selects or focuses an accessible directly, without input.

Proposed: Custom accessibility actions and the checked state from `semantics { }` (`customActions`, `toggleableState`); colour filters on `LocalAccessibilitySettings`; `Raccessible_act` in the test harness and the `ui.*` tools (expand, collapse, select, focus).

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. All 4 functions bound, close to the proposals, and 1 getter used that the
ceiling had counted as not needed (`Raccessibility_get_color_filter`). Raw coverage 1,115 to 1,120
(63%); of the usable API, 1,120 of 1,156 (97%).

**Bound**:

- **Semantics** (compose-raven-ui):
  - `semantics { onClick { … } }`, a screen reader's press (`Rwidget_set_accessible_action`), over
    the `AccessiblePress` event. Raven's callback is there only while there is an action: it makes
    the widget pressable to screen readers.
  - `semantics { toggleableState = ToggleableState.On }` (`Rwidget_set_accessible_checked`); null
    is the widget's own.
  - `ToggleableState` is On and Off only: Raven has no mixed state. There is no `label` on
    `onClick`: Raven has no name for the action.
- **The colour filter** (compose-raven-ui):
  - `AccessibilityColorFilter`: the corrections, grayscale, invert, and the simulations.
  - `setAccessibilityColorFilter(filter)`, called from a handler or an effect, as
    `announceForAccessibility` is. The app's setting, not the system's.
  - `AccessibilitySettings.colorFilter`, read back at once, since nothing else may draw a frame.
- **`Raccessible_act`**: `ui.act` (`selector`, `action`: expand, collapse, select or focus) in
  both sets of UI tools. The action names and the call are raven-mcp's `McpActions`, used by its
  tools and by compose-raven-mcp's, on a node's widget.
  - Not the test harness: compose-raven's finders find nodes, and its `perform…` calls are real
    input. `ui.act` exists for what input can't reach.
  - A selection made by `ui.act` doesn't call the widget's selection callback, as a programmatic
    one doesn't: `mcp.md` says so.
- **Docs**: `mcp.md`'s table, and the tool lists in the raven skill and `agent-skills.md`.

**Tests**:

- **`AccessibilitySemanticsTest`** (compose-raven-mcp): 3. A custom toggle's checked state and
  pressability, read through the UI driver as a screen reader would, are set and taken away. Raven
  has no public way to press, so the press itself is untested. The colour filter, set and read
  back; off the UI thread.
- **`NotesTest`** (samples/notes): compose-raven's `ui.act` focuses the draft field, and refuses an
  unknown action and an expand the driver can't do.
- **raven-mcp's Python tests**: `ui.act` selects a row and focuses the field. The tool lists in
  both the in-process tests and the C app's test.
- **Suites**: compose-raven-ui 165, foundation 609, xml 77, mcp 10; raven-mcp's 30 Python tests
  and its C test; the notes sample's 5.
