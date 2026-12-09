---
status: open
---

# Coverage: spell checking

Raven checks spelling in text fields and the code editor and offers suggestions (`Rspell_*`);
compose-raven binds none of it. Filed from the [ceiling count](../api-coverage.md#ceiling); the code
editor's other features are [0417](archive/0417-coverage-codeeditor.md).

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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
