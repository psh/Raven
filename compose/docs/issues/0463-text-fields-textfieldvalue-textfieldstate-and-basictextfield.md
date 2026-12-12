---
status: open
---

# Text fields: TextFieldValue, TextFieldState and BasicTextField

Build the text field half of [Text](../spec.md#text-compose-parity): `TextFieldValue` and `TextFieldState` keeping the caret and selection, and `BasicTextField` with its `decorationBox`. The yardstick finds `rememberTextFieldState` in 2.0% of files, `clearText` 1.5%, `BasicTextField` 0.7%, `TextFieldValue` 0.6%. Built after [Raven: line limits, styled spans and an input's selection](archive/0460-raven-line-limits-styled-spans-and-an-inputs-selection.md). From [Compose parity: text](archive/0436-compose-parity-text.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `TextFieldValue(text, selection: TextRange)` and `TextRange`; `TextField(value: TextFieldValue, onValueChange, …)` setting and reporting the selection, so a rewrite that keeps the text before the caret keeps the caret. A test that uppercasing in `onValueChange` leaves the caret where it was.
- [ ] `TextFieldState` (`rememberTextFieldState(initialText)`, `text`, `selection`, `edit { }` with `TextFieldBuffer`'s `replace`, `append`, `delete`, `placeCursorAtEnd`, `selectAll`; `setTextAndPlaceCursorAtEnd`, `clearText`), observable as snapshot state; `TextField(state, …)` with `lineLimits` taking only `SingleLine`.
- [ ] `BasicTextField` over `String`, `TextFieldValue` and `TextFieldState`: Raven's text input with its frame and background transparent through its role colours, `textStyle`, `cursorBrush` (its colour), and `decorationBox { innerTextField -> }` composed around the field.
- [ ] Spec section 12: the row "No `TextFieldValue`…" out; rows in for the multi-line `TextField`, Material's `label`/`supportingText`/`prefix`/`suffix` and `OutlinedTextField` (waiting with Material 3), and an app's own `VisualTransformation`.
- [ ] Proved by the yardstick: `TextFieldState`, `clearText`, `BasicTextField` and `TextFieldValue` out of the gaps, and how the corpora use it (a corpus file with `rememberTextFieldState`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
