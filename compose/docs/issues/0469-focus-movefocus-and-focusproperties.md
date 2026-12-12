---
status: open
---

# Focus: moveFocus and focusProperties

Build `FocusManager.moveFocus(FocusDirection.Next | Previous)` over Raven's new focus move, and `focusProperties { canFocus }`, as [Interaction and semantics](../spec.md#interaction-and-semantics-compose-parity) designs them. The yardstick finds `focusProperties` in 0.6% of files and `FocusDirection` in 0.1%; [Text fields: KeyboardOptions and IME actions](0464-text-fields-keyboardoptions-and-ime-actions.md) needs `moveFocus` for `onNext` and `onPrevious`. Built after [Raven: moving focus](archive/0465-raven-moving-focus.md). From [Compose parity: interaction and semantics](archive/0441-compose-parity-interaction-and-semantics.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `FocusDirection` (`Next`, `Previous`, and the others as values) and `FocusManager.moveFocus(direction): Boolean` over `Rwindow_move_focus`; the other directions return false with a one-time warning.
- [ ] `Modifier.focusProperties { canFocus }` as `Rwidget_set_focusable`; `next`, `previous`, `up`, `down`, `enter` and `exit` taken and ignored with a one-time warning.
- [ ] Spec section 12: rows in for the directions and `focusProperties`' links not offered.
- [ ] Proved by the yardstick: `focusProperties` and `FocusDirection` out of the gaps.
