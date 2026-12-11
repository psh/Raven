---
status: open
---

# Tooltips: TooltipArea and BasicTooltipBox

Build composable tooltips on `Popup`, as [Keys and tooltips](../spec.md#keys-and-tooltips-compose-parity) designs them. The yardstick finds `BasicTooltipBox` in 0.5% of files and `TooltipArea` in 0.2%. No Raven change. From [Compose parity: the rare gaps](archive/0488-compose-parity-the-rare-gaps.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `TooltipArea(tooltip, modifier, delayMillis = 500, tooltipPlacement = TooltipPlacement.CursorPoint(…)) { }` and `TooltipPlacement` (`CursorPoint`, `ComponentRect`): the tooltip in a `Popup` after the hover delay, hidden on leaving or a key press.
- [ ] `BasicTooltipBox(positionProvider, tooltip, state, modifier, focusable, enableUserInput) { }`, `BasicTooltipState` and `rememberBasicTooltipState(initialIsVisible, isPersistent)`, with `show()`/`dismiss()`.
- [ ] Tests on the test clock: shown after the delay, not before, hidden on leave; placement at the cursor and beside the component; a test finder seeing the tooltip's content while it shows.
- [ ] Spec section 12: the row "`Modifier.tooltip(text)` is text only…" rewritten: `tooltip(text)` is Raven's own beside the composable ones.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
