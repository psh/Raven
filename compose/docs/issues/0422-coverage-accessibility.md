---
status: open
---

# Coverage: accessibility

Four left in accessibility. Filed from the [ceiling count](../api-coverage.md#ceiling).

4 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Accessibility

- `Raccessibility_set_color_filter`: A filter on the colors of the interface (pictures and viewports keep theirs).
- `Rwidget_set_accessible_action`: Explicit screen-reader press action, including for custom widgets. NULL removes the override. Does not change pointer or keyboard handling. Disabled widgets (including disabled ancestors) cannot be pressed.
- `Rwidget_set_accessible_checked`: Override the checked state: 1 checked, 0 unchecked, -1 restores the widget's default (not checkable for a custom widget). The application owns this state; a press callback updates it when appropriate.
- `Raccessible_act`: Expands, collapses, selects or focuses an accessible directly, without input.

Proposed: Custom accessibility actions and the checked state from `semantics { }` (`customActions`, `toggleableState`); colour filters on `LocalAccessibilitySettings`; `Raccessible_act` in the test harness and the `ui.*` tools (expand, collapse, select, focus).

## Deliverables

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
