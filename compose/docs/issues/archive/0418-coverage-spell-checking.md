---
status: closed
---

# Coverage: spell checking

Raven checks spelling in text fields and the code editor and offers suggestions (`Rspell_*`);
compose-raven binds none of it. Filed from the [ceiling count](../../api-coverage.md#ceiling); the code
editor's other features are [0417](0417-coverage-codeeditor.md).

9 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## In the widgets

- `Rtext_input_set_spell_check`: Underlines the misspelled words with a wavy line (R_COLOR_SPELLING); a right click on one offers corrections (see SPELL CHECKING). Off by default. A password is never checked.
- `Rtext_input_set_spell_language`: Language of the spell checking ("en_US", "fr"...). NULL: the default (Rspell_set_language).
- `Rtext_editor_set_spell_check`: Underlines the misspelled words with a wavy line (R_COLOR_SPELLING); a right click on one offers corrections (see SPELL CHECKING in raven_controls.h). Only the lines shown are checked, again when they change. Off by defa.
- `Rtext_editor_set_spell_language`: Language of the spell checking ("en_US", "fr"...). NULL: the default (Rspell_set_language).

Proposed: `spellCheck: Boolean` and `spellLanguage: String?` on `TextField` and `CodeEditor`, as `KeyboardOptions` would carry them.

## The checker

- `Rspell_check`: Checks a text. `language` NULL: the default. @return The number of misspelled words, read with Rspell_get_misspelling.
- `Rspell_suggest`: @return The number of corrections for a word (best first), read with Rspell_get_suggestion.
- `Rspell_learn`: Adds a word to the dictionary of the user, which the system keeps (with Hunspell alone: for the session).
- `Rspell_ignore`: The word is no longer a misspelling, in every language, until the application quits.
- `Rspell_set_language`: The language used when a widget or a call gives none. NULL follows the locale again. @return R_FALSE when the checker has no dictionary for it (the default of the system is then used).

Proposed: A small `SpellChecker` object for an app's own text: check a word, suggestions, learn and ignore, the language.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08, as proposed except that there is no `KeyboardOptions` to carry the settings:
they are parameters. All 9 functions bound, and 6 getters used that the ceiling had counted as not
needed (`Rspell_is_supported`, `_get_language`, `_get_language_count`, `_get_language_at`,
`_get_misspelling`, `_get_suggestion`). Raw coverage 1,066 to 1,081 (61%); of the usable API,
1,081 of 1,156 (94%).

**Bound** (compose-raven-foundation):

- **In the widgets**: `spellCheck: Boolean = false` and `spellLanguage: String? = null` on
  `TextField` and `CodeEditor`, null being the checker's default.
- **`SpellChecker`** (`raven.compose.foundation.text`), an object valid on Raven's UI thread, as
  `codeEditorLanguages()` is:
  - `isSupported`, `languages`, `defaultLanguage` and `setDefaultLanguage(language)` (null follows
    the locale again; false when there is no dictionary for it).
  - `check(text, language)`: the misspelled words as `IntRange`s of the string's characters.
    Raven gives UTF-8 byte offsets, which are converted.
  - `suggestions(word, language)`, `learn(word, language)` and `ignore(word)`.
- **XML**: the translator maps `SpellCheck` and `SpellLanguage` on `<TextInput>` and `<TextArea>`.
- **Sample**: notepad's View menu has Check spelling.

**Tests**:

- **`SpellCheckTest`**: 6. Both widgets' setting, read back through Raven's getters (the
  language has none, so it is only set). The checker: misspellings after an accent and an emoji,
  suggestions, an ignored word, the default language, and the UI-thread check. On macOS the
  checker is required (NSSpellChecker); elsewhere its half runs only when there is one.
  `learn` isn't run, since it writes to the user's own dictionary.
- **`TranslatorTest`**: the spell attributes in the inputs test.
- **Suites**: compose-raven-foundation 592 and xml 77, all passing; notepad's 9 too.
