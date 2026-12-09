---
status: closed
---

# Coverage: CodeEditor find, folding, cursors, completions and hover

`CodeEditor` binds its text, markers, undo, selection, zoom and token colours, but not what makes
it an editor for code: find and replace, folding, several cursors, completions the app gives, the
hover callback. The api-coverage review parked these as "waiting for an app"; the
[ceiling count](../../api-coverage.md#ceiling) files them. Spell checking is
[0418](../0418-coverage-spell-checking.md).

25 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Find and replace

- `Rtext_editor_set_find_bar`: R_FALSE removes the find bar and its keys (Ctrl+F, Ctrl+H, F3, Cmd+G), which then go to the shortcuts of the window: for an application with its own search, built on Rtext_editor_set_search. On by default. XML: FindBar=".
- `Rtext_editor_show_find`: Opens the find bar of the editor (Ctrl+F), with the row to replace when `replace` is R_TRUE (Ctrl+H), and gives it the keyboard. Text selected on one line becomes the text searched for. Its texts are English unless the l.
- `Rtext_editor_hide_find`: Closes the find bar; the matches are no longer shown, F3 still goes to the next one.
- `Rtext_editor_set_search`: Sets what is searched for, with RSearchFlags, and shows every match of the visible text (theme colors R_COLOR_SEARCH_MATCH and R_COLOR_SEARCH_CURRENT). A match lies on one line: a query with a line break finds nothing. N.
- `Rtext_editor_find_next`: Selects the next match after the selection (or the cursor), going on from the start of the text after its end, and scrolls to it. Returns R_FALSE when the text has no match.
- `Rtext_editor_find_previous`: The same, toward the start: the match before the selection, from the end of the text after its start.
- `Rtext_editor_select_match`: Selects a match by its index and scrolls to it. Returns R_FALSE when `index` is out of range.
- `Rtext_editor_replace`: Replaces the selected match by `replacement`, as one step of the history, then selects the next match. When the selection is not a match, only selects the next one (the user sees what will be replaced). Returns R_TRUE wh.
- `Rtext_editor_replace_all`: Replaces every match by `replacement`, as a single step of the history (one undo puts them all back). Returns the number of matches replaced.

Proposed: A `findBar` parameter for Raven's own bar, and a `CodeEditorState.search` (query, case, whole word, regex) with `findNext`, `findPrevious`, `replace` and `replaceAll`, the match count a getter it brings.

## Folding

- `Rtext_editor_set_folding`: R_FALSE unfolds everything and stops folding: no markers, and Ctrl+Shift+[ / ] go to the shortcuts of the window. On by default. XML: Folding="false".
- `Rtext_editor_fold`: Folds the region that starts at a line: the lines after it, up to the one before the bracket that closes it (or to the last one more indented), are hidden. When the line starts none, or it is folded already, the nearest .
- `Rtext_editor_unfold`: Unfolds the region that starts at a line, or what hides it. Returns R_FALSE when nothing was folded there.
- `Rtext_editor_fold_all`: Folds every region, those inside others too.
- `Rtext_editor_unfold_all`

Proposed: `folding = true`, and `fold(line)`, `unfold(line)`, `foldAll()`, `unfoldAll()` on the state.

## Several cursors

- `Rtext_editor_add_cursor`: Adds a cursor (a caret) to the editor; the main cursor stays the main one. A cursor over another one, or at the place of another caret, becomes one with it. Rtext_editor_set_cursor, Rtext_editor_select and Rtext_editor_s.
- `Rtext_editor_add_selection`: Adds a cursor that selects from one position to another (its caret on the second).
- `Rtext_editor_add_next_occurrence`: What Ctrl+D does: with nothing selected, selects the word at each caret; else adds a cursor on the next occurrence of the main selection (with its case, a whole word when it was selected so) that no cursor selects, going.
- `Rtext_editor_select_all_occurrences`: What Ctrl+Shift+L does: a cursor on every occurrence of the main selection (or of the word at the caret). Returns their number.
- `Rtext_editor_clear_cursors`: Back to the main cursor alone, as Escape does.
- `Rtext_editor_set_cursor`

Proposed: The state's selection becomes a list of selections, with `addNextOccurrence()` and `selectAllOccurrences()`; one selection stays the default.

## Completions, hover and token colours

- `Rtext_editor_set_completion_words`: R_FALSE leaves the words of the language and the names of the text out of the proposals: only the completion callback's are listed (a language server that knows better). On by default.
- `Rtext_editor_add_completion_insert`: Adds a proposal that writes another text than the one it shows and is matched on: "Threshold", listed and filtered as such, that writes "Threshold(" when chosen. Only from a completion callback. @param insert What replac.
- `Rtext_editor_set_hover_callback`
- `Rtheme_set_token_color`: Color of a kind of token in the theme in use, instead of the one Raven picks for dark and for light themes. Theme files set them with <Syntax Keyword="#FF7AB2" String="..."/>.
- `Rtheme_clear_token_colors`: Back to the colors Raven picks.

Proposed: A `completions: (prefix) -> List<Completion>` parameter; an `onHover: (offset) -> String?` tooltip, as `cellTooltip`; the app-wide token colours in `RavenTheme`, beside the per-editor `SyntaxTheme`.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. 23 functions bound, 2 written off, and 9 getters used that the ceiling had
counted as not needed (`Rtext_editor_get_search`, `_get_search_flags`, `_get_match_count`,
`_get_match_index`, `_is_find_shown`, `_is_folded`, `_get_cursor_count`, `_get_cursor_at`,
`_get_main_cursor`). Raw coverage 1,034 to 1,066 (60%); of the usable API, 1,066 of 1,150 (93%).
The shapes were settled while building, close to the proposals; where they differ is said below.

**Bound** (compose-raven-foundation, and `TextEditorHover` in compose-raven-ui's binding layer):

- **Find and replace**:
  - `findBar: Boolean = true` on `CodeEditor`.
  - `CodeEditorState.search: EditorSearch?` (`query`, `matchCase`, `wholeWord`), followed once a
    frame, so it is what the user typed in the find bar too; null clears it. One set before the
    editor is shown is the editor's, as `zoom` is. No regex: Raven has none.
  - `matchCount`, `matchIndex` and `isFindShown`, followed once a frame.
  - `findNext()`, `findPrevious()`, `selectMatch(index)`, `replace(text)` and `replaceAll(text)`,
    answering as Raven does; `showFind(replace)` and `hideFind()`.
- **Folding**: `folding: Boolean = true`; `fold(line)`, `unfold(line)`, `foldAll()`,
  `unfoldAll()`, and `isFolded(line)`, read when asked.
- **Several cursors**: not a list replacing the selection, as proposed: `cursor` and `selection`
  stay the main cursor's, and `cursors: List<EditorCursor>` (`anchor`, `caret`) with
  `mainCursorIndex` are followed beside them, so one cursor reads as before. `placeCursor`,
  `addCursor`, `addSelection`, `addNextOccurrence()`, `selectAllOccurrences()` and
  `clearCursors()`. `addCursor` and `addSelection` leave the main cursor, as Raven does; Ctrl+D
  and `addNextOccurrence` move it.
- **Completions and hover**:
  - `Completion.insert`, the text written when it is chosen (`Rtext_editor_add_completion_insert`
    for every proposal now, `insert` null being `text`).
  - `completionWords: Boolean = true`.
  - `tooltip: ((TextPosition) -> String?)?`, Raven's callback registered only while there is one,
    as `Table`'s `cellTooltip`.
- **XML**: the translator maps `FindBar` and `Folding` on `<TextArea>`.
- **Sample**: notepad's Edit menu has Find and Replace, its View menu Fold all and Unfold all.

**Written off**, each counted in [Ceiling](../../api-coverage.md#ceiling):

- **The theme's token colours** (`Rtheme_set_token_color`, `Rtheme_clear_token_colors`):
  `LocalSyntaxTheme` provided around the app colours every `CodeEditor` it shows, XML translated
  ones included, and a theme file's `<Syntax>` stays the theme's. `SyntaxTheme` is foundation's,
  below `RavenTheme`'s layer, so a `RavenTheme` parameter would have had to move it.

**Tests**:

- **`CodeEditorToolsTest`**: 10, headless: search and its flags, a search set before the editor,
  the find bar opening on the selection and taken away, folds, several cursors typing together, a
  completion that inserts another text, completion words off, the tooltip by the pointer's
  position (and Raven's callback gone with the handler), commands without an editor.
- **`TranslatorTest`**: `FindBar` and `Folding` in the inputs test.
- **Suites**: compose-raven-foundation 586, ui 158 and xml 77, all passing; notepad's 9 too.
