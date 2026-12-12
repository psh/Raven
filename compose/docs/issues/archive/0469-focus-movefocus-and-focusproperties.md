---
status: closed
---

# Focus: moveFocus and focusProperties

Build `FocusManager.moveFocus(FocusDirection.Next | Previous)` over Raven's new focus move, and `focusProperties { canFocus }`, as [Interaction and semantics](../../spec.md#interaction-and-semantics-compose-parity) designs them. The yardstick finds `focusProperties` in 0.6% of files and `FocusDirection` in 0.1%; [Text fields: KeyboardOptions and IME actions](../0464-text-fields-keyboardoptions-and-ime-actions.md) needs `moveFocus` for `onNext` and `onPrevious`. Built after [Raven: moving focus](0465-raven-moving-focus.md). From [Compose parity: interaction and semantics](0441-compose-parity-interaction-and-semantics.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `FocusDirection` (`Next`, `Previous`, and the others as values) and `FocusManager.moveFocus(direction): Boolean` over `Rwindow_move_focus`; the other directions return false with a one-time warning.
- [x] `Modifier.focusProperties { canFocus }` as `Rwidget_set_focusable`; `next`, `previous`, `up`, `down`, `enter` and `exit` taken and ignored with a one-time warning.
- [x] Spec section 12: rows in for the directions and `focusProperties`' links not offered.
- [x] Proved by the yardstick: `focusProperties` and `FocusDirection` out of the gaps.

## As built

- **`FocusDirection`** has Compose's eight values.
- **`FocusManager.moveFocus`** is `Rwindow_move_focus` for `Next` and `Previous`. The other directions move nothing and return false, with a once-a-process warning.
- **`focusProperties`**: `FocusProperties` with `canFocus` and the links, which are taken and ignored with a warning. `FocusRequester.Default` and `Cancel` exist for `enter` and `exit`.
- **`canFocus = false`** folds into the chain as one flag. It wins over `focusable` and over the widget's own, wherever it is in the chain.
- **A Raven change this ticket had not planned**: taking `canFocus = false` away must give a native widget (a checkbox, a field) its own focusability back, and Raven had no getter for it. `Rwidget_is_focusable` (spec section 11, change 50, commit `10c07925`) reads it, before compose-raven changes anything. Its [upstream proposal](../on-hold/0506-propose-a-focusable-getter-upstream.md) is on hold.
- **`focusable` leaving a chain** now gives back the widget's own focusability too, where it used to turn focus off.
- **Tests**: `FocusMoveTest` has 4:
  - next and previous with wrapping;
  - a direction Raven lacks moving nothing;
  - a checkbox skipped by `canFocus = false` and focusable again once it goes;
  - `canFocus = false` winning over `focusable`.

  `test_widgets` checks `Rwidget_is_focusable`. The full compose run: 1,263 tests, none failing. The C suite: all 108 pass.
- **Yardstick**: `focusProperties` and `FocusDirection` are present; files with any gap 50.2% → 49.6%.
