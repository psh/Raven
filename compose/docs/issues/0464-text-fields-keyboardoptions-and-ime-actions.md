---
status: open
---

# Text fields: KeyboardOptions and IME actions

Build `KeyboardOptions` and the full `KeyboardActions` as [Text](../spec.md#text-compose-parity) designs them, over Raven's existing input type and return key. The yardstick finds `KeyboardCapitalization` in 1.1% of files, `ImeAction` 1.0%, `KeyboardType` 0.5%, `KeyboardOptions` 0.4%. No Raven change of its own, but `onNext` and `onPrevious` move the focus through `FocusManager.moveFocus`, so it is built after [Focus: moveFocus and focusProperties](archive/0469-focus-movefocus-and-focusproperties.md). From [Compose parity: text](archive/0436-compose-parity-text.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `KeyboardOptions(capitalization, autoCorrectEnabled, keyboardType, imeAction)` with `KeyboardOptions.Default` and `copy`, `KeyboardType`, `ImeAction` and `KeyboardCapitalization` in Compose's packages, taken by `TextField` and `BasicTextField`.
- [ ] `keyboardType` to `Rtext_input_set_input_type` (and `Password` to a password field), `imeAction` to `Rtext_input_set_return_key`, `autoCorrectEnabled` to spell checking, `capitalization` taken and ignored.
- [ ] `KeyboardActions(onDone, onGo, onNext, onPrevious, onSearch, onSend)`: Enter calls the one `imeAction` names (`Default` and `None` calling `onDone`, as now); `onNext` and `onPrevious` with no callback move the focus. Tests for each.
- [ ] Spec section 12: the row "`KeyboardActions` has only `onDone`…" out, and one in for `capitalization` ignored on desktop.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
