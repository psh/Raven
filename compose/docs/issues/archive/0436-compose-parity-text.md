---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: text

## Question

How compose-raven offers Compose's text: `AnnotatedString` with `SpanStyle` and `Text(AnnotatedString)` (today `MarkdownText` stands for formatted text), `TextFieldValue` (or the newer `TextFieldState`) so selection and caret survive the app rewriting the text, a multi-line `TextField` (today `CodeEditor` edits several lines), its `label`, `supportingText`, `prefix` and `suffix` slots, and `BasicTextField` and `OutlinedTextField`. The yardstick adds `Text(maxLines, overflow)` with `TextOverflow`, its most-reached text gap, then `SpanStyle` and `AnnotatedString`, then `TextFieldState`; no corpus reached the multi-line slots or `OutlinedTextField` (last, or ruled out). What Raven's label and text input take (rich text, selection, several lines), and what needs a Raven change. From [Compose parity](../maps/0431-compose-parity.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 8, Text](../../spec.md#text-compose-parity) with
[section 11, change 42](../../spec.md#11-required-raven-changes), and filed as
[Raven: line limits, styled spans and an input's selection](../0460-raven-line-limits-styled-spans-and-an-inputs-selection.md)
(its upstream proposal [on hold](../on-hold/0461-propose-line-limits-styled-spans-and-an-inputs-selection-upstream.md)),
then [Text: maxLines, AnnotatedString and em](../0462-text-maxlines-annotatedstring-and-em.md),
[Text fields: TextFieldValue, TextFieldState and BasicTextField](../0463-text-fields-textfieldvalue-textfieldstate-and-basictextfield.md)
and [Text fields: KeyboardOptions and IME actions](../0464-text-fields-keyboardoptions-and-ime-actions.md).
Every new Raven setting defaults to Raven's behaviour now, the user's standing rule.

- **`maxLines` and `overflow`**: a Raven label line limit and overflow (clip, ellipsis, visible).
- **`AnnotatedString`**: Raven styled spans on a label, on Markdown's run model given any colour,
  size and font; `SpanStyle`, `TextDecoration` and `LinkAnnotation` map onto them. Chosen over
  converting to Markdown, which loses colour, size and background, what spans are mostly for.
- **`TextFieldValue` and `TextFieldState`**: a Raven text input selection (get, set, and a
  callback when only it moves), so the caret survives the app's rewrite.
- **`BasicTextField`**: the text input made frameless through its role colours, with its
  `decorationBox` composed around it. No Raven change.
- **`KeyboardOptions` and every IME action**: onto Raven's existing input type and return key;
  Enter calls the action `imeAction` names. Graduated from the map's fog. No Raven change.
- **`em`** resolved against the inherited size.
- **Ruled out**, each a section 12 row: the multi-line `TextField` and Material's field slots
  (waiting with Material 3), `lineHeight`/`letterSpacing`, inline content, `onTextLayout`,
  `TextAutoSize`, `minLines`, `Justify`, an app's own `VisualTransformation`.
