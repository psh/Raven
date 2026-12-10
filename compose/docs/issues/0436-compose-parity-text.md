---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: text

## Question

How compose-raven offers Compose's text: `AnnotatedString` with `SpanStyle` and `Text(AnnotatedString)` (today `MarkdownText` stands for formatted text), `TextFieldValue` (or the newer `TextFieldState`) so selection and caret survive the app rewriting the text, a multi-line `TextField` (today `CodeEditor` edits several lines), its `label`, `supportingText`, `prefix` and `suffix` slots, and `BasicTextField` and `OutlinedTextField`. The yardstick adds `Text(maxLines, overflow)` with `TextOverflow`, its most-reached text gap, then `SpanStyle` and `AnnotatedString`, then `TextFieldState`; no corpus reached the multi-line slots or `OutlinedTextField` (last, or ruled out). What Raven's label and text input take (rich text, selection, several lines), and what needs a Raven change. From [Compose parity](0431-compose-parity.md).
