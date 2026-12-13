---
status: closed
---

# Coverage: RichTextEditor

Raven 0.3.1 adds RichTextEditor (`R_WIDGET_RICH_TEXT_EDITOR`): styled text edited in paragraphs,
titles, lists, quotes and code, with bold, italic, underline, links, a toolbar, Markdown shortcuts,
spell checking and undo, read and written as Markdown, HTML or plain text. Bind it as a composable.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](0509-merge-raven-0-3-1-into-compose-raven.md).

46 functions (`Rrich_text_editor_*`, in `raven_text_editor.h`).

## Content

`create`, `set_markdown`, `get_markdown`, `set_html`, `get_html`, `set_text`, `get_text`,
`insert_text`, `insert_html`, `insert_markdown`, `get_paragraph_count`, `get_paragraph_text`,
`get_paragraph_block`, `get_paragraph_indent`, `get_style_at`, `set_changed_callback`.

## Selection, styles and links

`set_selection`, `get_selection`, `select_all`, `get_selected_text`, `set_selection_callback`,
`set_style`, `toggle_style`, `get_style`, `set_block`, `get_block`, `indent`, `set_link`,
`get_link`, `edit_link`, `set_link_callback`.

## Editing and look

`undo`, `redo`, `can_undo`, `can_redo`, `clear_history`, `set_read_only`, `is_read_only`,
`set_placeholder`, `set_toolbar`, `get_toolbar`, `set_markdown_shortcuts`, `set_spell_check`,
`set_spell_language`, `set_font`, `scroll_to_caret`.

Proposed: `RichTextEditor(state: RichTextEditorState, …, toolbar, readOnly, placeholder,
markdownShortcuts, spellCheck, onLinkClick)`, the state holding the document as Markdown (the
source of truth Compose keeps, as `TextFieldState` holds text) with `html`/`text` views, the
selection, the style and block at the caret, and commands (`toggleStyle`, `setBlock`, `indent`,
`setLink`, `undo`, `redo`) for an app's own toolbar. Settle whether the content is controlled
(Markdown in, changes out) or held by the state, against how `CodeEditor` was bound.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be (Markdown and HTML round trips,
      styles at the caret, links, undo).
- [x] A sample shows it: `samples/notes` or `samples/notepad`, if one fits a rich-text note. (Neither does: see the resolution.)
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header row, the widget
      types, the totals and the ceiling.

## Resolution

Built on 2026-12-13.

- **`RichTextEditor(markdown, onMarkdownChange, modifier, state, readOnly, placeholder, toolbar,
  markdownShortcuts, spellCheck, spellLanguage, textStyle, onLinkClick)`**. The document is
  controlled as Markdown, as `CodeEditor`'s text is: each change of the user's (typing, pasting,
  the toolbar, the shortcuts, undo) calls `onMarkdownChange` with the whole document, and one the app
  doesn't take reverts. `onLinkClick` gets a link followed; null leaves it to Raven, which opens
  http, https and mailto links itself. `textStyle` gives the font and its size (`set_font`) and the
  colour.
- **`RichTextEditorState`** follows, each frame, the `selection` (`RichTextSelection` of
  `RichTextPosition(paragraph, offset)`, offsets in UTF-8 bytes as `CodeEditor`'s columns), the
  `style` of the selection (`RichTextStyle`), the caret's `block` (`RichTextBlock`), the `link`
  there, `canUndo` and `canRedo`. Its commands: `setStyle`, `toggleStyle`, `setBlock`, `indent`,
  `setLink`, `editLink`, `undo`, `redo`, `clearHistory`, `select`, `selectAll`, `selectedText`,
  `insertText`, `insertMarkdown`, `insertHtml`, `setHtml`, `setText`, `scrollToCaret`; and it reads
  `html()`, `text()`, `paragraphs()` (`RichTextParagraph(text, block, indent)`) and `styleAt`.
- **Two Raven details**. Raven calls the changed callback for its set functions too, so the
  binding's own writes of the document aren't reported as the user's (they would mark a change
  while the host checks the marked ones). And it gives the Markdown back ending with a line break,
  given one or not, so the controlled value compares without the line breaks at the end: otherwise
  each check would write the document again, and writing clears the history.
- **Not needed** (`never-mapped.txt`): `Rrich_text_editor_create` (every widget is made with
  `Rwidget_create`), `get_toolbar` and `is_read_only` (getters). **Written off**:
  `set_selection_callback`, which the state's reading each frame stands for, as `CodeEditor`'s does.
- **Tests**: `RichTextEditorTest` (7): the Markdown given, its paragraphs, looks, HTML and text; a
  change the app takes or refuses; looks and kinds of paragraphs over the selection, a list indented,
  undo and redo; links made and removed; HTML and plain text written (a script left out) and Markdown
  inserted; Markdown typed formatted, or not with the shortcuts off; the options.
- **No sample**: `samples/notes` is a list of short notes for localisation and MCP, and
  `samples/notepad` is the port of a code editor; a rich text editor fits neither, so none shows it
  yet.
- `api-coverage.md`: 1,238 of the 1,341 functions a Compose binding can use (92%), 57 of 62 widget
  types.
