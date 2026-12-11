---
status: open
---

# Keys: onPreviewKeyEvent

Build `Modifier.onPreviewKeyEvent` over Raven's window key filter, as [Keys and tooltips](../spec.md#keys-and-tooltips-compose-parity) designs it: the handlers from the root down to the focused node, before Raven's own handling. The yardstick finds it in 0.3% of files. Built after [Raven: a window's key filter](0493-raven-a-windows-key-filter.md). From [Compose parity: the rare gaps](archive/0488-compose-parity-the-rare-gaps.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.onPreviewKeyEvent { KeyEvent -> Boolean }` in Compose's package; each window's composition sets one key filter, which walks the focused node's ancestors root to leaf calling their handlers, a true consuming the key.
- [ ] Tests through the test API's key injection: Enter caught before a `TextField`, a parent's preview before a child's, an unconsumed key reaching `onKeyEvent` as before.
- [ ] Spec section 12: the row "No `onPreviewKeyEvent`…" out.
- [ ] Proved by the yardstick: out of the gaps, and how the corpora use it written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
