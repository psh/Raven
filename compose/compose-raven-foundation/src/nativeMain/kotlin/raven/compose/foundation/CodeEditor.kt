package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import raven.cinterop.RLanguageDesc
import raven.cinterop.RMarkerKind
import raven.cinterop.RToken
import raven.cinterop.R_FALSE
import raven.cinterop.R_LANGUAGE_CHAR_LITERALS
import raven.cinterop.R_LANGUAGE_EMBEDS
import raven.cinterop.R_LANGUAGE_FORMATTED_TEXT
import raven.cinterop.R_LANGUAGE_IGNORE_CASE
import raven.cinterop.R_LANGUAGE_INDENT_ON_COLON
import raven.cinterop.R_LANGUAGE_MARKUP
import raven.cinterop.R_LANGUAGE_NESTED_COMMENTS
import raven.cinterop.R_LANGUAGE_STYLE_SHEET
import raven.cinterop.R_MARKER_ERROR
import raven.cinterop.R_MARKER_INFO
import raven.cinterop.R_MARKER_WARNING
import raven.cinterop.R_TOKEN_ATTRIBUTE
import raven.cinterop.R_TOKEN_COMMENT
import raven.cinterop.R_TOKEN_DIRECTIVE
import raven.cinterop.R_TOKEN_EMPHASIS
import raven.cinterop.R_TOKEN_FUNCTION
import raven.cinterop.R_TOKEN_HEADING
import raven.cinterop.R_TOKEN_KEYWORD
import raven.cinterop.R_TOKEN_LINK
import raven.cinterop.R_TOKEN_NUMBER
import raven.cinterop.R_TOKEN_PUNCTUATION
import raven.cinterop.R_TOKEN_STRING
import raven.cinterop.R_TOKEN_STRONG
import raven.cinterop.R_TOKEN_TAG
import raven.cinterop.R_TOKEN_TYPE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_TEXT_EDITOR
import raven.cinterop.Rid
import raven.cinterop.Ris_ui_thread
import raven.cinterop.Rlanguage_for_file
import raven.cinterop.Rlanguage_get_count
import raven.cinterop.Rlanguage_get_name
import raven.cinterop.Rlanguage_register
import raven.cinterop.Rtext_editor_add_completion_insert
import raven.cinterop.Rtext_editor_add_cursor
import raven.cinterop.Rtext_editor_add_next_occurrence
import raven.cinterop.Rtext_editor_add_selection
import raven.cinterop.Rtext_editor_clear_cursors
import raven.cinterop.Rtext_editor_find_next
import raven.cinterop.Rtext_editor_find_previous
import raven.cinterop.Rtext_editor_fold
import raven.cinterop.Rtext_editor_fold_all
import raven.cinterop.Rtext_editor_get_cursor_at
import raven.cinterop.Rtext_editor_get_cursor_count
import raven.cinterop.Rtext_editor_get_main_cursor
import raven.cinterop.Rtext_editor_get_match_count
import raven.cinterop.Rtext_editor_get_match_index
import raven.cinterop.Rtext_editor_get_search
import raven.cinterop.Rtext_editor_get_search_flags
import raven.cinterop.Rtext_editor_hide_find
import raven.cinterop.Rtext_editor_is_find_shown
import raven.cinterop.Rtext_editor_is_folded
import raven.cinterop.Rtext_editor_replace
import raven.cinterop.Rtext_editor_replace_all
import raven.cinterop.Rtext_editor_select_all_occurrences
import raven.cinterop.Rtext_editor_select_match
import raven.cinterop.Rtext_editor_set_completion_words
import raven.cinterop.Rtext_editor_set_cursor
import raven.cinterop.Rtext_editor_set_find_bar
import raven.cinterop.Rtext_editor_set_folding
import raven.cinterop.Rtext_editor_set_search
import raven.cinterop.Rtext_editor_set_spell_check
import raven.cinterop.Rtext_editor_set_spell_language
import raven.cinterop.Rtext_editor_show_find
import raven.cinterop.Rtext_editor_unfold
import raven.cinterop.Rtext_editor_unfold_all
import raven.cinterop.R_SEARCH_MATCH_CASE
import raven.cinterop.R_SEARCH_WHOLE_WORD
import raven.cinterop.Rtext_editor_add_marker
import raven.cinterop.Rtext_editor_can_redo
import raven.cinterop.Rtext_editor_can_undo
import raven.cinterop.Rtext_editor_clear_token_colors
import raven.cinterop.Rtext_editor_get_selected_text
import raven.cinterop.Rtext_editor_get_selection
import raven.cinterop.Rtext_editor_get_zoom
import raven.cinterop.Rtext_editor_scroll_to_line
import raven.cinterop.Rtext_editor_select
import raven.cinterop.Rtext_editor_set_auto_pairs
import raven.cinterop.Rtext_editor_set_completion
import raven.cinterop.Rtext_editor_set_tab_inserts_spaces
import raven.cinterop.Rtext_editor_set_tab_size
import raven.cinterop.Rtext_editor_set_token_color
import raven.cinterop.Rtext_editor_set_zoom
import raven.cinterop.Rtext_editor_set_zoomable
import raven.cinterop.Rtext_editor_clear_markers
import raven.cinterop.Rtext_editor_get_cursor
import raven.cinterop.Rtext_editor_get_marker_count
import raven.cinterop.Rtext_editor_insert_text
import raven.cinterop.Rtext_editor_redo
import raven.cinterop.Rtext_editor_select_all
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.Rtext_editor_set_font
import raven.cinterop.Rtext_editor_set_language
import raven.cinterop.Rtext_editor_set_line_numbers
import raven.cinterop.Rtext_editor_set_placeholder
import raven.cinterop.Rtext_editor_set_read_only
import raven.cinterop.Rtext_editor_set_word_wrap
import raven.cinterop.Rtext_editor_show_completions
import raven.cinterop.Rtext_editor_undo
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.text.TextStyle
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.text.font.BaseFont
import raven.compose.ui.text.font.rememberRavenFont
import raven.compose.ui.unit.TextUnit
import raven.compose.ui.unit.isSpecified
import raven.compose.ui.RavenWidget
import raven.compose.ui.TextEditorChanged
import raven.compose.ui.TextEditorCompletion
import raven.compose.ui.TextEditorHover
import raven.compose.ui.TextEditorText
import raven.compose.ui.TextEditorZoomed
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.rememberPerHost
import raven.native.toRavenString

private val CodeEditorWidget = WidgetDescriptor(
    "CodeEditor",
    R_WIDGET_TEXT_EDITOR,
    events = listOf(TextEditorChanged, TextEditorCompletion, TextEditorZoomed),
)

/**
 * Raven keeps the old language when it doesn't know a name, and warns. Clearing it first makes
 * an unknown name plain text instead.
 */
private val Language = Property<String?> { widget, name ->
    Rtext_editor_set_language(widget, null)
    if (!name.isNullOrEmpty()) Rtext_editor_set_language(widget, name)
}
private val EditorReadOnly = Property<Boolean> { widget, readOnly -> Rtext_editor_set_read_only(widget, if (readOnly) R_TRUE else R_FALSE) }
private val LineNumbers = Property<Boolean> { widget, shown -> Rtext_editor_set_line_numbers(widget, if (shown) R_TRUE else R_FALSE) }
private val WordWrap = Property<Boolean> { widget, wrapped -> Rtext_editor_set_word_wrap(widget, if (wrapped) R_TRUE else R_FALSE) }
private val EditorPlaceholder = Property<String> { widget, text -> editorPlaceholderSetter(widget, text) }

/** R_INVALID_ID is the theme's font, or the fixed-width one with a language; 0 the theme's size. */
private val EditorFont = Property<Pair<Rid, TextUnit>> { widget, (font, size) ->
    Rtext_editor_set_font(widget, font, if (size.isSpecified) size.value else 0f)
}

private fun flag(on: Boolean) = if (on) R_TRUE else R_FALSE
private val Zoomable = Property<Boolean> { widget, zoomable -> Rtext_editor_set_zoomable(widget, flag(zoomable)) }
private val TabSize = Property<Int> { widget, spaces -> Rtext_editor_set_tab_size(widget, spaces) }
private val TabInsertsSpaces = Property<Boolean> { widget, spaces -> Rtext_editor_set_tab_inserts_spaces(widget, flag(spaces)) }
private val AutoPairs = Property<Boolean> { widget, pairs -> Rtext_editor_set_auto_pairs(widget, flag(pairs)) }
private val AutoCompletion = Property<Boolean> { widget, completes -> Rtext_editor_set_completion(widget, flag(completes)) }
private val CompletionWords = Property<Boolean> { widget, words -> Rtext_editor_set_completion_words(widget, flag(words)) }
private val FindBar = Property<Boolean> { widget, bar -> Rtext_editor_set_find_bar(widget, flag(bar)) }
private val Folding = Property<Boolean> { widget, folds -> Rtext_editor_set_folding(widget, flag(folds)) }
private val EditorSpellCheck = Property<Boolean> { widget, checked -> Rtext_editor_set_spell_check(widget, flag(checked)) }
private val EditorSpellLanguage = Property<String?> { widget, language -> Rtext_editor_set_spell_language(widget, language) }

/** The editor's own token colours: what [theme] specifies, the rest left to the editor's Raven theme. */
private val TokenColors = Property<SyntaxTheme> { widget, theme ->
    Rtext_editor_clear_token_colors(widget)
    for ((token, color) in theme.colors()) {
        if (color.isSpecified) color.toRaven { r, g, b, a -> Rtext_editor_set_token_color(widget, token, r, g, b, a) }
    }
}

/** Sets an editor's placeholder. Raven has no getter for it, so tests wrap this to record it. */
internal var editorPlaceholderSetter: (Rid, String) -> Unit = ::Rtext_editor_set_placeholder

/**
 * A multi-line editor showing [value], controlled as [TextField] is: each edit calls
 * [onValueChange] with the whole text. Text the app rewrites moves the caret to the end and clears
 * the editor's undo history.
 *
 * [language] is one of Raven's languages, by name ("Kotlin", "XML"), usual short name ("js") or
 * file extension ("rs"), or one [rememberCodeEditorLanguage] registered. An unknown name shows
 * plain text, and Raven warns.
 *
 * [state] runs the editor's commands and reports its cursor. Long lines continue on the next row
 * with [wordWrap]. [placeholder] is shown, dimmed, while the text is empty. [completions] adds the
 * app's proposals for the start of the word being typed, listed before Raven's own: it is called
 * while Raven gathers them, so it must be fast.
 *
 * [markers] underline parts of the text, and are controlled: Raven drops a marker whose line is
 * edited, and after each edit the editor shows the composed list again, so a marker stays where
 * the app put it until the app composes a new list.
 *
 * [textStyle] gives the text its font, size and colour; the default is the typography's `code`, the
 * theme's size in the fixed-width font. Bold or italic without a family is the fixed-width font's. The editor has no
 * alignment, so `textAlign` is ignored. The colours of its code are the [LocalSyntaxTheme] around it.
 *
 * [zoomable] lets the user zoom with Ctrl + wheel and Ctrl + '+', '-' and 0 ([CodeEditorState.zoom]
 * follows). A tab is [tabSize] spaces wide, and with [insertSpacesForTab] the Tab key types spaces.
 * [autoPairs] closes brackets and quotes, with a language. [autoCompletion] proposes words as the
 * user types; Ctrl+Space and [CodeEditorState.showCompletions] work without it. Without
 * [completionWords], the language's words and the text's names are left out of the proposals:
 * only [completions]' are listed (a language server that knows better).
 *
 * [findBar] is Raven's find bar and its keys (Ctrl+F, Ctrl+H, F3, Cmd+G); without it they go to
 * the window's shortcuts, for an app with its own search on [CodeEditorState.search]. [folding]
 * folds regions from the line-number margin and with Ctrl+Shift+[ and ]; without it everything is
 * unfolded. [tooltip] is the text shown while the pointer rests on the text at a position, where no
 * marker is: null for none. It is called as the pointer moves, so it must be fast.
 *
 * [spellCheck] underlines misspelled words in the lines shown, and a right click on one offers
 * corrections, in [spellLanguage] ("en_US", "fr"), null being `SpellChecker`'s default. It is
 * meant for prose, not code. The defaults are Raven's.
 */
@Composable
public fun CodeEditor(
    value: String,
    onValueChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    language: String? = null,
    readOnly: Boolean = false,
    lineNumbers: Boolean = true,
    state: CodeEditorState = rememberCodeEditorState(),
    wordWrap: Boolean = false,
    placeholder: String = "",
    completions: ((prefix: String) -> List<Completion>)? = null,
    markers: List<EditorMarker> = emptyList(),
    textStyle: TextStyle = RavenTheme.typography.code,
    zoomable: Boolean = true,
    tabSize: Int = 4,
    insertSpacesForTab: Boolean = false,
    autoPairs: Boolean = true,
    autoCompletion: Boolean = true,
    completionWords: Boolean = true,
    findBar: Boolean = true,
    folding: Boolean = true,
    tooltip: ((TextPosition) -> String?)? = null,
    spellCheck: Boolean = false,
    spellLanguage: String? = null,
) {
    require(tabSize >= 1) { "tabSize must be at least 1, not $tabSize" }
    val follower = remember { EditorFollower() }
    val syntax = LocalSyntaxTheme.current
    val zoomed: (Float) -> Unit = remember(state) { { zoom -> state.zoomedByUser(zoom) } }
    val font = rememberRavenFont(textStyle.fontFamily, textStyle.fontWeight, textStyle.fontStyle, BaseFont.Monospace)
    val textColor = roleColors(R_COLOR_TEXT to textStyle.color)
    RavenWidget(CodeEditorWidget, modifier, {
        bind(follower)
        bind(font to textStyle.fontSize, EditorFont)
        bind(textColor, WidgetColors)
        set(state) { follower.state = it }
        bind(language, Language)
        bind(readOnly, EditorReadOnly)
        bind(lineNumbers, LineNumbers)
        bind(wordWrap, WordWrap)
        bind(placeholder, EditorPlaceholder)
        bind(zoomable, Zoomable)
        bind(tabSize, TabSize)
        bind(insertSpacesForTab, TabInsertsSpaces)
        bind(autoPairs, AutoPairs)
        bind(autoCompletion, AutoCompletion)
        bind(completionWords, CompletionWords)
        bind(findBar, FindBar)
        bind(folding, Folding)
        bind(spellCheck, EditorSpellCheck)
        bind(spellLanguage, EditorSpellLanguage)
        bindRegistered(tooltip?.let { text -> { line: Int, column: Int -> text(TextPosition(line, column)) } }, TextEditorHover)
        bind(syntax, TokenColors)
        bind(zoomed, TextEditorZoomed)
        bind(value, TextEditorText)
        // Writing the text drops every marker, so they are shown again after it.
        set(markers) { follower.markers = it }
        set(value to markers) { follower.showMarkers() }
        bind({ text: String ->
            follower.showMarkers()
            onValueChange(text)
        }, TextEditorChanged)
        bind(completions?.let { complete ->
            { editor: Rid, prefix: String ->
                complete(prefix).forEach { Rtext_editor_add_completion_insert(editor, it.text, it.detail, it.insert) }
            }
        }, TextEditorCompletion)
    })
}

/** A place in a [CodeEditor]'s text: a [line] and a [column], both from 0, the column in UTF-8 bytes. */
public data class TextPosition(val line: Int, val column: Int)

/** What is selected in a [CodeEditor], from [start] to [end] in the order of the text. */
public data class EditorSelection(val start: TextPosition, val end: TextPosition)

/**
 * One of a [CodeEditor]'s cursors: its [caret], and the [anchor] its selection starts from (the
 * caret's position when nothing is selected).
 */
public data class EditorCursor(val anchor: TextPosition, val caret: TextPosition) {
    /** Whether the cursor selects text. */
    val hasSelection: Boolean get() = anchor != caret
}

/**
 * What a [CodeEditor] searches for: [query], with upper and lower case differing when [matchCase],
 * and only whole words when [wholeWord] ("for" doesn't find the start of "format"). A match lies on
 * one line, so a query with a line break finds nothing.
 */
public data class EditorSearch(val query: String, val matchCase: Boolean = false, val wholeWord: Boolean = false) {
    internal val flags: UInt get() = (if (matchCase) R_SEARCH_MATCH_CASE else 0u) or (if (wholeWord) R_SEARCH_WHOLE_WORD else 0u)
}

/**
 * A [CodeEditor]'s commands, and what it follows of the editor: [cursor], [selection], [cursors],
 * [canUndo], [canRedo], [zoom], the [search] and its matches. It holds no text: the editor shows its
 * `value`. Commands on a state no editor shows do nothing, and those that answer answer false, 0 or
 * -1.
 */
@Stable
public class CodeEditorState internal constructor() {
    private var editor: Rid? = null

    /** Where the editor's cursor is, read once a frame: its readers recompose only when it moves. */
    public var cursor: TextPosition by mutableStateOf(TextPosition(0, 0))
        private set

    /** What is selected, null when nothing is; read once a frame, as [cursor] is. */
    public var selection: EditorSelection? by mutableStateOf(null)
        private set

    /**
     * Every cursor, in the order of the text: one, unless the user or [addCursor],
     * [addNextOccurrence] or [selectAllOccurrences] added more. Typing acts at each. [cursor] and
     * [selection] are those of the main one, [cursors]`[`[mainCursorIndex]`]`: the last one the user
     * or [addNextOccurrence] added ([addCursor] and [addSelection] leave it). Read once a frame.
     */
    public var cursors: List<EditorCursor> by mutableStateOf(listOf(EditorCursor(TextPosition(0, 0), TextPosition(0, 0))))
        private set

    /** The index of the main cursor in [cursors]. */
    public var mainCursorIndex: Int by mutableStateOf(0)
        private set

    /** Whether [undo] has an edit to undo; read once a frame. */
    public var canUndo: Boolean by mutableStateOf(false)
        private set

    /** Whether [redo] has an edit to redo; read once a frame. */
    public var canRedo: Boolean by mutableStateOf(false)
        private set

    private var zoomState by mutableFloatStateOf(1f)

    private var searchState: EditorSearch? by mutableStateOf(null)

    /**
     * What the editor searches for, null for nothing: every match in view is shown, and [findNext]
     * goes to one. It follows what the user types in the find bar. Setting it doesn't move the
     * selection.
     */
    public var search: EditorSearch?
        get() = searchState
        set(value) {
            searchState = value?.takeIf { it.query.isNotEmpty() }
            editor?.let { widget ->
                applySearch(widget)
                follow(widget)
            }
        }

    /** The number of matches of the [search] in the whole text; read once a frame. */
    public var matchCount: Int by mutableStateOf(0)
        private set

    /** The index of the selected match (0 for the first in the text), -1 when the selection isn't one; read once a frame. */
    public var matchIndex: Int by mutableStateOf(-1)
        private set

    /** Whether Raven's find bar is open; read once a frame. */
    public var isFindShown: Boolean by mutableStateOf(false)
        private set

    /**
     * The zoom of the text, a factor of its size from 0.5 to 4 (1 is 100 %). It follows the user's
     * zooming, and setting it zooms the editor, within that range.
     */
    public var zoom: Float
        get() = zoomState
        set(value) {
            zoomState = value.coerceIn(MIN_ZOOM, MAX_ZOOM)
            editor?.let { Rtext_editor_set_zoom(it, zoomState) }
        }

    /** Puts the cursor at [position], with nothing selected and no other cursor. */
    public fun placeCursor(position: TextPosition): Unit = command { Rtext_editor_set_cursor(it, position.line, position.column) }

    /** Selects from [start] to [end]; the cursor goes to [end]. */
    public fun select(start: TextPosition, end: TextPosition) {
        val widget = editor ?: return
        Rtext_editor_select(widget, start.line, start.column, end.line, end.column)
        follow(widget)
    }

    /** The selected text, "" when nothing is selected. Read when asked, not copied each frame. */
    public fun selectedText(): String = editor?.let { Rtext_editor_get_selected_text(it).toRavenString() } ?: ""

    /** Scrolls the editor so that [line] (from 0) is in view, at once. */
    @Suppress("RedundantSuspendModifier") // a suspend call, as LazyListState.scrollToItem is
    public suspend fun scrollToLine(line: Int) {
        editor?.let { Rtext_editor_scroll_to_line(it, line) }
    }

    /** Undoes the last edit, which calls `onValueChange`. */
    public fun undo() {
        editor?.let(::Rtext_editor_undo)
    }

    /** Redoes the last edit undone, which calls `onValueChange`. */
    public fun redo() {
        editor?.let(::Rtext_editor_redo)
    }

    public fun selectAll() {
        val widget = editor ?: return
        Rtext_editor_select_all(widget)
        follow(widget)
    }

    /** Adds a cursor at [position]; the main cursor stays the main one. One where another is becomes one with it. */
    public fun addCursor(position: TextPosition): Unit = command { Rtext_editor_add_cursor(it, position.line, position.column) }

    /** Adds a cursor that selects from [start] to [end], its caret on [end]. */
    public fun addSelection(start: TextPosition, end: TextPosition): Unit =
        command { Rtext_editor_add_selection(it, start.line, start.column, end.line, end.column) }

    /**
     * What Ctrl+D does: with nothing selected, selects the word at each caret; else adds a cursor on
     * the next occurrence of the main selection, going on from the start of the text. False when
     * there is none.
     */
    public fun addNextOccurrence(): Boolean = command(false) { Rtext_editor_add_next_occurrence(it) == R_TRUE }

    /** What Ctrl+Shift+L does: a cursor on every occurrence of the main selection, or of the word at the caret. Returns their number. */
    public fun selectAllOccurrences(): Int = command(0) { Rtext_editor_select_all_occurrences(it) }

    /** Back to the main cursor alone, as Escape does. */
    public fun clearCursors(): Unit = command { Rtext_editor_clear_cursors(it) }

    /** Opens Raven's find bar, with the row to replace when [replace], and gives it the keyboard; text selected on one line is searched for. */
    public fun showFind(replace: Boolean = false): Unit = command { Rtext_editor_show_find(it, flag(replace)) }

    /** Closes the find bar. The matches are no longer shown, but the [search] stays: F3 goes on to the next one. */
    public fun hideFind(): Unit = command { Rtext_editor_hide_find(it) }

    /** Selects the next match after the selection, going on from the start of the text, and scrolls to it. False when there is none. */
    public fun findNext(): Boolean = command(false) { Rtext_editor_find_next(it) == R_TRUE }

    /** Selects the match before the selection, going on from the end of the text, and scrolls to it. False when there is none. */
    public fun findPrevious(): Boolean = command(false) { Rtext_editor_find_previous(it) == R_TRUE }

    /** Selects the match at [index] and scrolls to it. False when there is no such match. */
    public fun selectMatch(index: Int): Boolean = command(false) { Rtext_editor_select_match(it, index) == R_TRUE }

    /**
     * Replaces the selected match by [replacement], as one edit, then selects the next match. When
     * the selection isn't a match, only selects the next one, so the user sees what will be
     * replaced. True when something was replaced; it calls `onValueChange`.
     */
    public fun replace(replacement: String): Boolean = command(false) { Rtext_editor_replace(it, replacement) == R_TRUE }

    /** Replaces every match by [replacement], as one edit that one [undo] takes back. Returns the number replaced. */
    public fun replaceAll(replacement: String): Int = command(0) { Rtext_editor_replace_all(it, replacement) }

    /**
     * Folds the region that starts at [line]: the lines after it, to the one before the bracket
     * that closes it (or to the last one more indented), are hidden. When the line starts none, or
     * is folded already, the nearest region around it is folded. False when there is none. Line
     * numbers stay those of the text.
     */
    public fun fold(line: Int): Boolean = command(false) { Rtext_editor_fold(it, line) == R_TRUE }

    /** Unfolds the region that starts at [line], or what hides it. False when nothing was folded there. */
    public fun unfold(line: Int): Boolean = command(false) { Rtext_editor_unfold(it, line) == R_TRUE }

    /** Folds every region, those inside others too. */
    public fun foldAll(): Unit = command { Rtext_editor_fold_all(it) }

    public fun unfoldAll(): Unit = command { Rtext_editor_unfold_all(it) }

    /** Whether a folded region starts at [line]. Read when asked. */
    public fun isFolded(line: Int): Boolean = editor?.let { Rtext_editor_is_folded(it, line) == R_TRUE } ?: false

    /** Proposes words for what is before the cursor, as Ctrl+Space does. */
    public fun showCompletions() {
        editor?.let(::Rtext_editor_show_completions)
    }

    /** Types [text] at the cursor, replacing the selection, as the user would: it can be undone, and it calls `onValueChange`. */
    public fun insertText(text: String) {
        editor?.let { Rtext_editor_insert_text(it, text) }
    }

    /** Runs [action] on the editor and follows what it changed; [otherwise] without an editor. */
    private inline fun <T> command(otherwise: T, action: (Rid) -> T): T {
        val widget = editor ?: return otherwise
        return action(widget).also { follow(widget) }
    }

    private inline fun command(action: (Rid) -> Unit): Unit = command(Unit, action)

    private fun applySearch(widget: Rid) {
        val wanted = searchState
        Rtext_editor_set_search(widget, wanted?.query, wanted?.flags ?: 0u)
    }

    internal fun attach(widget: Rid) {
        editor = widget
        // A zoom or a search set before the editor was shown is the editor's.
        if (zoomState != Rtext_editor_get_zoom(widget)) Rtext_editor_set_zoom(widget, zoomState)
        if (searchState != null) applySearch(widget)
        follow(widget)
    }

    internal fun zoomedByUser(zoom: Float) {
        zoomState = zoom
    }

    internal fun detach(widget: Rid) {
        if (editor == widget) editor = null
    }

    /** Reads what the editor has no callback for: the cursor, the selection and the undo history. */
    internal fun follow(widget: Rid) {
        val position = memScoped {
            val line = alloc<IntVar>()
            val column = alloc<IntVar>()
            Rtext_editor_get_cursor(widget, line.ptr, column.ptr)
            TextPosition(line.value, column.value)
        }
        if (position != cursor) cursor = position
        val selected = memScoped {
            val fromLine = alloc<IntVar>()
            val fromColumn = alloc<IntVar>()
            val toLine = alloc<IntVar>()
            val toColumn = alloc<IntVar>()
            if (Rtext_editor_get_selection(widget, fromLine.ptr, fromColumn.ptr, toLine.ptr, toColumn.ptr) == R_TRUE) {
                EditorSelection(TextPosition(fromLine.value, fromColumn.value), TextPosition(toLine.value, toColumn.value))
            } else {
                null
            }
        }
        if (selected != selection) selection = selected
        val all = memScoped {
            val line = alloc<IntVar>()
            val column = alloc<IntVar>()
            val anchorLine = alloc<IntVar>()
            val anchorColumn = alloc<IntVar>()
            List(Rtext_editor_get_cursor_count(widget)) { index ->
                Rtext_editor_get_cursor_at(widget, index, line.ptr, column.ptr, anchorLine.ptr, anchorColumn.ptr)
                EditorCursor(TextPosition(anchorLine.value, anchorColumn.value), TextPosition(line.value, column.value))
            }
        }
        if (all != cursors) cursors = all
        val main = Rtext_editor_get_main_cursor(widget)
        if (main != mainCursorIndex) mainCursorIndex = main
        val query = Rtext_editor_get_search(widget).toRavenString()
        val searched = if (query.isEmpty()) {
            null
        } else {
            val flags = Rtext_editor_get_search_flags(widget)
            EditorSearch(query, flags and R_SEARCH_MATCH_CASE != 0u, flags and R_SEARCH_WHOLE_WORD != 0u)
        }
        if (searched != searchState) searchState = searched
        val matches = Rtext_editor_get_match_count(widget)
        if (matches != matchCount) matchCount = matches
        val match = Rtext_editor_get_match_index(widget)
        if (match != matchIndex) matchIndex = match
        val findShown = Rtext_editor_is_find_shown(widget) == R_TRUE
        if (findShown != isFindShown) isFindShown = findShown
        val undo = Rtext_editor_can_undo(widget) == R_TRUE
        if (undo != canUndo) canUndo = undo
        val redo = Rtext_editor_can_redo(widget) == R_TRUE
        if (redo != canRedo) canRedo = redo
    }

    private companion object {
        const val MIN_ZOOM = 0.5f
        const val MAX_ZOOM = 4f
    }
}

/** A [CodeEditorState] remembered across recompositions, for a [CodeEditor]. */
@Composable
public fun rememberCodeEditorState(): CodeEditorState = remember { CodeEditorState() }

/**
 * A word a [CodeEditor] proposes, with a few words of [detail] beside it ("function", "int").
 * Chosen, it writes [insert] in place of the word being typed, `text` when null: "Threshold",
 * listed and matched as such, that writes "Threshold(".
 */
public data class Completion(val text: String, val detail: String? = null, val insert: String? = null)

/** What an [EditorMarker] says about the text it underlines. */
public enum class MarkerKind(internal val raven: RMarkerKind) {
    Error(R_MARKER_ERROR),
    Warning(R_MARKER_WARNING),
    Info(R_MARKER_INFO),
}

/**
 * A part of [line] underlined in a [CodeEditor], from [fromColumn] to [toColumn] (null: the end of
 * the line), with a [message] shown while the pointer rests there.
 */
public data class EditorMarker(
    val line: Int,
    val fromColumn: Int,
    val toColumn: Int? = null,
    val kind: MarkerKind,
    val message: String,
)

/**
 * Follows a [CodeEditor]'s widget: points its [state] at it, reads its cursor once a frame, and
 * shows its composed [markers] again when Raven dropped them.
 */
private class EditorFollower : WidgetFollower {
    private var editor: Rid? = null

    var state: CodeEditorState? = null
        set(value) {
            if (value === field) return
            editor?.let { widget ->
                field?.detach(widget)
                value?.attach(widget)
            }
            field = value
        }

    var markers: List<EditorMarker> = emptyList()

    override fun attach(widget: Rid) {
        editor = widget
        state?.attach(widget)
    }

    // An edit shows the markers again at once; a text the host wrote back is caught here.
    override fun follow(widget: Rid) {
        state?.follow(widget)
        if (Rtext_editor_get_marker_count(widget) != markers.size) showMarkers()
    }

    override fun detach(widget: Rid) {
        state?.detach(widget)
        editor = null
    }

    /** Shows exactly the composed markers. */
    fun showMarkers() {
        val widget = editor ?: return
        Rtext_editor_clear_markers(widget)
        markers.forEach { Rtext_editor_add_marker(widget, it.line, it.fromColumn, it.toColumn ?: -1, it.kind.raven, it.message) }
    }
}

/**
 * The names of Raven's editor languages, each one a [CodeEditor] `language`. Raven knows them
 * only while it runs, so this is valid only inside the composition, on Raven's UI thread.
 */
public fun codeEditorLanguages(): List<String> {
    check(Ris_ui_thread() == R_TRUE) { "codeEditorLanguages() is valid only inside the composition, on Raven's UI thread" }
    return List(Rlanguage_get_count()) { Rlanguage_get_name(it).toRavenString() }
}

/**
 * The name of the language of a file, from the extension of [path], or null when no language
 * has it. Valid only inside the composition, on Raven's UI thread.
 */
public fun codeEditorLanguageForFile(path: String): String? {
    check(Ris_ui_thread() == R_TRUE) { "codeEditorLanguageForFile() is valid only inside the composition, on Raven's UI thread" }
    return Rlanguage_for_file(path)?.toKString()
}

/** What a [CodeEditorLanguage] is like, beyond its words. */
public enum class LanguageFlag(internal val raven: UInt) {
    /** Tags and attributes instead of code (XML, HTML): the words and the comments are not used. */
    Markup(R_LANGUAGE_MARKUP),

    /** Selectors, properties and values (CSS). */
    StyleSheet(R_LANGUAGE_STYLE_SHEET),

    /** A block comment may hold another one (Rust). */
    NestedComments(R_LANGUAGE_NESTED_COMMENTS),

    /** Between single quotes there is one character (C, Java, Rust). */
    CharLiterals(R_LANGUAGE_CHAR_LITERALS),

    /** A line that ends with ':' indents the next one (Python). */
    IndentOnColon(R_LANGUAGE_INDENT_ON_COLON),

    /** The words are recognised whatever their case. */
    IgnoreCase(R_LANGUAGE_IGNORE_CASE),

    /** Markup that holds a script language and CSS (HTML), the script's language in [CodeEditorLanguage.scriptLanguage]. */
    Embeds(R_LANGUAGE_EMBEDS),

    /** Formatted text written in Markdown, shown as it is written with its formatting. */
    FormattedText(R_LANGUAGE_FORMATTED_TEXT),
}

/**
 * A language for [CodeEditor], as Raven describes one: its [name] (compared without case), the
 * [extensions] of its files ("ini"), its [keywords], [types] and [constants], how its comments
 * and texts are written, what starts a [directive] ("#") or an [annotation] ("@"), and its
 * [flags]. [multilineStrings] are the marks of texts that span lines; one whose end differs from
 * its start is written around three dots: `R"(...)"`.
 */
public data class CodeEditorLanguage(
    val name: String,
    val extensions: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val types: List<String> = emptyList(),
    val constants: List<String> = emptyList(),
    val lineComment: String? = null,
    val blockCommentStart: String? = null,
    val blockCommentEnd: String? = null,
    val stringQuotes: String? = null,
    val multilineStrings: List<String> = emptyList(),
    val directive: String? = null,
    val annotation: String? = null,
    val flags: Set<LanguageFlag> = emptySet(),
    val scriptLanguage: String? = null,
) {
    init {
        require(name.isNotEmpty()) { "a language needs a name" }
    }
}

/**
 * Registers [language] with Raven once per run of Raven, and returns its name, for a [CodeEditor]
 * `language`. It replaces a language of the same name, built-in ones included, and lasts until
 * Raven shuts down: Raven can't unregister one. [codeEditorLanguages] read after it lists it.
 */
@Composable
public fun rememberCodeEditorLanguage(language: CodeEditorLanguage): String =
    rememberPerHost(RegisteredLanguage(language)) {
        register(language)
        language.name
    }

/** The key of a registered language in the host's caches. */
private data class RegisteredLanguage(val language: CodeEditorLanguage)

private fun register(language: CodeEditorLanguage) = memScoped {
    fun List<String>.words(separator: String) = if (isEmpty()) null else joinToString(separator).cstr.ptr
    val desc = alloc<RLanguageDesc>().apply {
        name = language.name.cstr.ptr
        extensions = language.extensions.words(";")
        keywords = language.keywords.words(" ")
        types = language.types.words(" ")
        constants = language.constants.words(" ")
        line_comment = language.lineComment?.cstr?.ptr
        block_comment_start = language.blockCommentStart?.cstr?.ptr
        block_comment_end = language.blockCommentEnd?.cstr?.ptr
        string_quotes = language.stringQuotes?.cstr?.ptr
        multiline_strings = language.multilineStrings.words(" ")
        directive = language.directive?.cstr?.ptr
        annotation = language.annotation?.cstr?.ptr
        flags = language.flags.fold(0u) { all, flag -> all or flag.raven }
        script_language = language.scriptLanguage?.cstr?.ptr
    }
    check(Rlanguage_register(desc.ptr) == R_TRUE) { "Raven refused the language ${language.name}" }
}

/**
 * The colours of the code in [CodeEditor]s, one per kind of token. [Color.Unspecified], the
 * default, leaves a kind to the editor's Raven theme: a theme file's `<Syntax>`, else the colour
 * Raven picks for a dark or a light theme. Provide it with [LocalSyntaxTheme]; nested providers
 * scope as any composition local does.
 */
@Immutable
public data class SyntaxTheme(
    val comment: Color = Color.Unspecified,
    val string: Color = Color.Unspecified,
    val number: Color = Color.Unspecified,
    val keyword: Color = Color.Unspecified,
    /** A type, or a name that is always there. */
    val type: Color = Color.Unspecified,
    /** A name followed by an opening parenthesis. */
    val function: Color = Color.Unspecified,
    /** An element's name, in markup and in a style sheet's selectors. */
    val tag: Color = Color.Unspecified,
    /** An attribute's name (markup), a class or property (style sheets), a key (JSON). */
    val attribute: Color = Color.Unspecified,
    val punctuation: Color = Color.Unspecified,
    /** A preprocessor line, an annotation, a document's declaration. */
    val directive: Color = Color.Unspecified,
    /** Formatted text (Markdown): a title. */
    val heading: Color = Color.Unspecified,
    val strong: Color = Color.Unspecified,
    val emphasis: Color = Color.Unspecified,
    val link: Color = Color.Unspecified,
) {
    internal fun colors(): List<Pair<RToken, Color>> = listOf(
        R_TOKEN_COMMENT to comment,
        R_TOKEN_STRING to string,
        R_TOKEN_NUMBER to number,
        R_TOKEN_KEYWORD to keyword,
        R_TOKEN_TYPE to type,
        R_TOKEN_FUNCTION to function,
        R_TOKEN_TAG to tag,
        R_TOKEN_ATTRIBUTE to attribute,
        R_TOKEN_PUNCTUATION to punctuation,
        R_TOKEN_DIRECTIVE to directive,
        R_TOKEN_HEADING to heading,
        R_TOKEN_STRONG to strong,
        R_TOKEN_EMPHASIS to emphasis,
        R_TOKEN_LINK to link,
    )
}

/** The [SyntaxTheme] the [CodeEditor]s below take their colours of code from; every colour the editor's theme's by default. */
public val LocalSyntaxTheme: ProvidableCompositionLocal<SyntaxTheme> = compositionLocalOf { SyntaxTheme() }
