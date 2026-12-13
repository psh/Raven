---
status: closed
---

# Keys: onPreviewKeyEvent

Build `Modifier.onPreviewKeyEvent` over Raven's window event hook (the key filter it was to need turned out to exist, see [0493](0493-raven-a-windows-key-filter.md)), as [Keys and tooltips](../../spec.md#keys-and-tooltips-compose-parity) designs it: the handlers from the root down to the focused node, before Raven's own handling. The yardstick finds it in 0.3% of files. Built after [Raven: a window's key filter](0493-raven-a-windows-key-filter.md). From [Compose parity: the rare gaps](0488-compose-parity-the-rare-gaps.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.onPreviewKeyEvent { KeyEvent -> Boolean }` in Compose's package; each window's composition sets one key filter, which walks the focused node's ancestors root to leaf calling their handlers, a true consuming the key.
- [x] Tests through the test API's key injection: Enter caught before a `TextField`, a parent's preview before a child's, an unconsumed key reaching `onKeyEvent` as before.
- [x] Spec section 12: the row "No `onPreviewKeyEvent`…" out.
- [x] Proved by the yardstick: out of the gaps, and how the corpora use it written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **`Modifier.onPreviewKeyEvent`** (in `ui.input.key`, as Compose's) is a node-wide element folded into the node's `previewKeys`, the outer first.
- **The walk**: the window's existing event hook (`WindowKeys.kt`) runs it for each key down and up.
  - It finds the focused widget's node: the widget's own node, a decoration's, or the nearest widget above it with a node, reading each widget's user handle as `Any` and keeping only nodes.
  - It calls `Window(onPreviewKeyEvent)`, new and Compose's, then each node's handlers from the root down. The first `true` consumes the key, before Raven's own handling.
  - With nothing focused, only the window's preview runs; the rest goes on as before.
- **No Raven change**: see [0493](0493-raven-a-windows-key-filter.md).
- **Tests**:
  - `PreviewKeyTest` (foundation) has 3: Enter caught before a `TextField`'s `onDone`; a parent's preview before a child's, and a consuming parent keeping it from the child; an unconsumed key previewed, then bubbling to `onKeyEvent` as before.
  - `WindowPreviewKeyTest` (ui): the window's preview first, and consuming.
- **Section 12**: the "No `onPreviewKeyEvent`" row is out.
- **Yardstick**: `onPreviewKeyEvent` is present; files with any gap unchanged at 42.7%, as its files have other gaps.
