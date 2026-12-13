---
status: closed
---

# Tooltips: TooltipArea and BasicTooltipBox

Build composable tooltips on `Popup`, as [Keys and tooltips](../../spec.md#keys-and-tooltips-compose-parity) designs them. The yardstick finds `BasicTooltipBox` in 0.5% of files and `TooltipArea` in 0.2%. No Raven change. From [Compose parity: the rare gaps](0488-compose-parity-the-rare-gaps.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `TooltipArea(tooltip, modifier, delayMillis = 500, tooltipPlacement = TooltipPlacement.CursorPoint(…)) { }` and `TooltipPlacement` (`CursorPoint`, `ComponentRect`): the tooltip in a `Popup` after the hover delay, hidden on leaving or a key press.
- [x] `BasicTooltipBox(positionProvider, tooltip, state, modifier, focusable, enableUserInput) { }`, `BasicTooltipState` and `rememberBasicTooltipState(initialIsVisible, isPersistent)`, with `show()`/`dismiss()`.
- [x] Tests on the test clock: shown after the delay, not before, hidden on leave; placement at the cursor and beside the component; a test finder seeing the tooltip's content while it shows.
- [x] Spec section 12: the row "`Modifier.tooltip(text)` is text only…" rewritten: `tooltip(text)` is Raven's own beside the composable ones.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **`TooltipArea(tooltip, modifier, delayMillis, tooltipPlacement)`** and `TooltipPlacement` (`CursorPoint(offset, alignment, windowMargin)`, `ComponentRect(anchor, alignment, offset)`) in `foundation`, as Compose's.
  - A `Box` watches the pointer coming, moving, leaving and pressing, and the keys through `onPreviewKeyEvent`.
  - The delay is waited on the frame clock (`withFrameMillis`), so the test clock drives it, and each move before it shows starts it again.
  - The tooltip goes in a `Popup` that takes no focus, placed from where the pointer was when it showed.
  - It hides on leaving, a press or a key.
- **`BasicTooltipBox(positionProvider, tooltip, state, modifier, focusable, enableUserInput)`**, `BasicTooltipState` (`isVisible`, `isPersistent`, `show(MutatePriority)`, `dismiss()`, `onDispose()`) and `rememberBasicTooltipState(initialIsVisible, isPersistent)`.
  - `show()` suspends until the tooltip goes, after 1.5 s for a state that isn't persistent.
  - With user input, hovering shows the tooltip and leaving dismisses a non-persistent one. There is no long press (section 12).
- **`Modifier.tooltip(text)`** stays Raven's own (the section 12 row is rewritten).
- **Tests**: `TooltipTest` has 5, on the test clock:
  - not shown at 300 ms and shown at 600 ms, its content found by the test finder, then gone on leaving;
  - at the cursor, below and after it by the offset;
  - beside the component, centred below it;
  - a `BasicTooltipBox` following `show()` and `dismiss()`;
  - a short-lived tooltip going by itself.

  The full run: 1,355 tests, none failing.
- **Yardstick**: `TooltipArea`, `BasicTooltipBox` and `rememberBasicTooltipState` are present; files with any gap 42.7% → 42.2%.
