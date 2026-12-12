---
status: closed
---

# Text fields: KeyboardOptions and IME actions

Build `KeyboardOptions` and the full `KeyboardActions` as [Text](../../spec.md#text-compose-parity) designs them, over Raven's existing input type and return key. The yardstick finds `KeyboardCapitalization` in 1.1% of files, `ImeAction` 1.0%, `KeyboardType` 0.5%, `KeyboardOptions` 0.4%. No Raven change of its own, but `onNext` and `onPrevious` move the focus through `FocusManager.moveFocus`, so it is built after [Focus: moveFocus and focusProperties](0469-focus-movefocus-and-focusproperties.md). From [Compose parity: text](0436-compose-parity-text.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `KeyboardOptions(capitalization, autoCorrectEnabled, keyboardType, imeAction)` with `KeyboardOptions.Default` and `copy`, `KeyboardType`, `ImeAction` and `KeyboardCapitalization` in Compose's packages, taken by `TextField` and `BasicTextField`.
- [x] `keyboardType` to `Rtext_input_set_input_type` (and `Password` to a password field), `imeAction` to `Rtext_input_set_return_key`, `autoCorrectEnabled` to spell checking, `capitalization` taken and ignored.
- [x] `KeyboardActions(onDone, onGo, onNext, onPrevious, onSearch, onSend)`: Enter calls the one `imeAction` names (`Default` and `None` calling `onDone`, as now); `onNext` and `onPrevious` with no callback move the focus. Tests for each.
- [x] Spec section 12: the row "`KeyboardActions` has only `onDone`…" out, and one in for `capitalization` ignored on desktop.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **The types**: `KeyboardOptions(capitalization, autoCorrectEnabled, keyboardType, imeAction)` with `Default` and `copy`, in `foundation.text`; `KeyboardType`, `ImeAction` and `KeyboardCapitalization` in `ui.text.input`, as in Compose. The six `TextField`s and `BasicTextField`s take `keyboardOptions` before `keyboardActions`.
- **To Raven**:
  - `keyboardType` is `Rtext_input_set_input_type`. `Password` and `NumberPassword` also make a password field; `Ascii` and `Unspecified` are text.
  - `imeAction` is `Rtext_input_set_return_key`; `Previous` shows Next, as Raven has no Previous key (section 12).
  - `autoCorrectEnabled`, when given, wins over `spellCheck`.
  - `capitalization` is taken and ignored (section 12).
- **`KeyboardActions`**:
  - `onDone`, `onGo`, `onNext`, `onPrevious`, `onSearch` and `onSend`, on a `KeyboardActionScope` with `defaultKeyboardAction`, and `KeyboardActions(onAny)`.
  - Enter runs the one the action names (`onDone` for `Default`, `None` and `Unspecified`).
  - With none, Next and Previous move the focus through `FocusManager.moveFocus`; the others do nothing, leaving Raven's committed callback unset, as before.
  - The existing callers (the web-view sample, the XML translator's output) pass lambdas and compile unchanged.
- **Tests**: `KeyboardOptionsTest` has 5:
  - the options reaching Raven and changing;
  - Enter running Go's, Search's, Send's, Done's and Default's callback;
  - Next and Previous moving the focus with no callback;
  - a callback calling the default;
  - `onAny`.

  The full compose run: 1,268 tests, none failing.
- **Yardstick**: `KeyboardOptions`, `KeyboardActions`, `KeyboardType`, `ImeAction` and `KeyboardCapitalization` are present; files with any gap 49.6% → 49.4%.
