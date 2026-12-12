---
status: closed
---

# Text fields: TextFieldValue, TextFieldState and BasicTextField

Build the text field half of [Text](../../spec.md#text-compose-parity): `TextFieldValue` and `TextFieldState` keeping the caret and selection, and `BasicTextField` with its `decorationBox`. The yardstick finds `rememberTextFieldState` in 2.0% of files, `clearText` 1.5%, `BasicTextField` 0.7%, `TextFieldValue` 0.6%. Built after [Raven: line limits, styled spans and an input's selection](0460-raven-line-limits-styled-spans-and-an-inputs-selection.md). From [Compose parity: text](0436-compose-parity-text.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `TextFieldValue(text, selection: TextRange)` and `TextRange`; `TextField(value: TextFieldValue, onValueChange, …)` setting and reporting the selection, so a rewrite that keeps the text before the caret keeps the caret. A test that uppercasing in `onValueChange` leaves the caret where it was.
- [x] `TextFieldState` (`rememberTextFieldState(initialText)`, `text`, `selection`, `edit { }` with `TextFieldBuffer`'s `replace`, `append`, `delete`, `placeCursorAtEnd`, `selectAll`; `setTextAndPlaceCursorAtEnd`, `clearText`), observable as snapshot state; `TextField(state, …)` with `lineLimits` taking only `SingleLine`.
- [x] `BasicTextField` over `String`, `TextFieldValue` and `TextFieldState`: Raven's text input with its frame and background transparent through its role colours, `textStyle`, `cursorBrush` (its colour), and `decorationBox { innerTextField -> }` composed around the field.
- [x] Spec section 12: the row "No `TextFieldValue`…" out; rows in for the multi-line `TextField`, Material's `label`/`supportingText`/`prefix`/`suffix` and `OutlinedTextField` (waiting with Material 3), and an app's own `VisualTransformation`.
- [x] Proved by the yardstick: `TextFieldState`, `clearText`, `BasicTextField` and `TextFieldValue` out of the gaps, and how the corpora use it (a corpus file with `rememberTextFieldState`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **`TextRange`** (`ui.text`) and **`TextFieldValue`** (`ui.text.input`) are Compose's, in UTF-16 chars, with `getSelectedText`, `getTextBeforeSelection` and `getTextAfterSelection`.
- **The binding**: `TextInputValue` is a controlled value of the field's text and selection. Raven's code points become UTF-16 indices through `codePointsBefore` and `utf16At`. The value is written text first (only when it differs, as Raven then puts the caret at the end), then its selection. `TextValueChanged` reports it on both Raven's changed callback and its selection callback. Both events take Raven's changed callback, so a value or state field has its own widget descriptor (`TextValueFieldDescriptor`); my first try put the new event on no descriptor, and typing never arrived.
- **`TextField(TextFieldValue, onValueChange)`** and **`TextField(state)`** share one body with `TextField(String)` (`TextFieldBox`), so the icons, colours, shape, spell checking and `maxLength` work for all three. `TextField(String)` is unchanged.
- **`TextFieldState`** (`foundation.text.input`) is snapshot state: `text`, `selection`, `edit { }` over a **`TextFieldBuffer`** (`replace`, `insert`, `delete`, `append`, `placeCursorAtEnd`, `placeCursorBeforeCharAt`, `placeCursorAfterCharAt`, `selectAll`, `contentEquals`, a `selection` that moves with the edits), `setTextAndPlaceCursorAtEnd`, `setTextAndSelectAll`, `clearText`, and `rememberTextFieldState` with a `Saver`. `TextFieldLineLimits` takes only `SingleLine`; `TextFieldDecorator` is there for `BasicTextField(state)`.
- **`BasicTextField`** over a `String`, a `TextFieldValue` and a `TextFieldState`: the same field with its container and indicator colours transparent, its text styled by `textStyle`, composed inside `decorationBox` (or the state version's `decorator`). `cursorBrush` is taken and ignored, as Raven's caret takes the text colour; the field keeps Raven's padding inside. Section 12 rows. `keyboardOptions` waits for [Text fields: KeyboardOptions and IME actions](../0464-text-fields-keyboardoptions-and-ime-actions.md).
- A field's em text size resolves against the theme's size.
- Tests: `TextFieldValueTest`, 7 tests: uppercasing keeping the caret, caret moves and a backwards selection reported, the app selecting, an emoji's UTF-16 pair against Raven's code points, a `TextFieldState` followed and driving the field (`edit`, `setTextAndPlaceCursorAtEnd`, `clearText`), the buffer moving the selection, and `BasicTextField` in its decoration box and over a state. All 29 `InputsTest` tests pass unchanged; 1,255 of 1,256 compose tests pass, the exception `TouchSettingsTest`'s flick under full parallel load.
- Yardstick: `rememberTextFieldState`, `clearText`, `TextFieldState` and `TextFieldValue` present; `BasicTextField` restricted only by `keyboardOptions` (the next ticket), `interactionSource` and `minLines`. Files with any gap 55.5% → 55.3%, Text 7.3% → 5.2%.
