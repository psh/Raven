---
status: open
---

# Coverage: RichTextEditor

Raven 0.3.1 adds RichTextEditor (`R_WIDGET_RICH_TEXT_EDITOR`): styled text edited in paragraphs,
titles, lists, quotes and code, with bold, italic, underline, links, a toolbar, Markdown shortcuts,
spell checking and undo, read and written as Markdown, HTML or plain text. Bind it as a composable.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be (Markdown and HTML round trips,
      styles at the caret, links, undo).
- [ ] A sample shows it: `samples/notes` or `samples/notepad`, if one fits a rich-text note.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header row, the widget
      types, the totals and the ceiling.
