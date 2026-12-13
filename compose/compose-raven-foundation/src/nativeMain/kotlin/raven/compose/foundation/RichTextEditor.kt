@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.RRichTextBlock
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.R_FALSE
import raven.cinterop.R_RICH_TEXT_BOLD
import raven.cinterop.R_RICH_TEXT_BULLET_LIST
import raven.cinterop.R_RICH_TEXT_CODE
import raven.cinterop.R_RICH_TEXT_CODE_BLOCK
import raven.cinterop.R_RICH_TEXT_HEADING_1
import raven.cinterop.R_RICH_TEXT_HEADING_2
import raven.cinterop.R_RICH_TEXT_HEADING_3
import raven.cinterop.R_RICH_TEXT_ITALIC
import raven.cinterop.R_RICH_TEXT_LINK
import raven.cinterop.R_RICH_TEXT_NUMBERED_LIST
import raven.cinterop.R_RICH_TEXT_PARAGRAPH
import raven.cinterop.R_RICH_TEXT_QUOTE
import raven.cinterop.R_RICH_TEXT_STRIKETHROUGH
import raven.cinterop.R_RICH_TEXT_UNDERLINE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_RICH_TEXT_EDITOR
import raven.cinterop.Rid
import raven.cinterop.Rrich_text_editor_can_redo
import raven.cinterop.Rrich_text_editor_can_undo
import raven.cinterop.Rrich_text_editor_clear_history
import raven.cinterop.Rrich_text_editor_edit_link
import raven.cinterop.Rrich_text_editor_get_block
import raven.cinterop.Rrich_text_editor_get_html
import raven.cinterop.Rrich_text_editor_get_link
import raven.cinterop.Rrich_text_editor_get_paragraph_block
import raven.cinterop.Rrich_text_editor_get_paragraph_count
import raven.cinterop.Rrich_text_editor_get_paragraph_indent
import raven.cinterop.Rrich_text_editor_get_paragraph_text
import raven.cinterop.Rrich_text_editor_get_selected_text
import raven.cinterop.Rrich_text_editor_get_selection
import raven.cinterop.Rrich_text_editor_get_style
import raven.cinterop.Rrich_text_editor_get_style_at
import raven.cinterop.Rrich_text_editor_get_text
import raven.cinterop.Rrich_text_editor_indent
import raven.cinterop.Rrich_text_editor_insert_html
import raven.cinterop.Rrich_text_editor_insert_markdown
import raven.cinterop.Rrich_text_editor_insert_text
import raven.cinterop.Rrich_text_editor_redo
import raven.cinterop.Rrich_text_editor_scroll_to_caret
import raven.cinterop.Rrich_text_editor_select_all
import raven.cinterop.Rrich_text_editor_set_block
import raven.cinterop.Rrich_text_editor_set_font
import raven.cinterop.Rrich_text_editor_set_html
import raven.cinterop.Rrich_text_editor_set_link
import raven.cinterop.Rrich_text_editor_set_markdown_shortcuts
import raven.cinterop.Rrich_text_editor_set_placeholder
import raven.cinterop.Rrich_text_editor_set_read_only
import raven.cinterop.Rrich_text_editor_set_selection
import raven.cinterop.Rrich_text_editor_set_spell_check
import raven.cinterop.Rrich_text_editor_set_spell_language
import raven.cinterop.Rrich_text_editor_set_style
import raven.cinterop.Rrich_text_editor_set_text
import raven.cinterop.Rrich_text_editor_set_toolbar
import raven.cinterop.Rrich_text_editor_toggle_style
import raven.cinterop.Rrich_text_editor_undo
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.RichTextChanged
import raven.compose.ui.RichTextLinkClicked
import raven.compose.ui.RichTextMarkdown
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.text.TextStyle
import raven.compose.ui.text.font.rememberRavenFont
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.TextUnit
import raven.compose.ui.unit.isSpecified
import raven.native.toRavenString

private val RichTextEditorWidget = WidgetDescriptor("RichTextEditor", R_WIDGET_RICH_TEXT_EDITOR, events = listOf(RichTextChanged))

/**
 * Raven's editor of styled text, for notes, mails and comments (a [CodeEditor] is for code): titles,
 * lists, quotes and lines of code, with bold, italic, underlined, struck and inline code text and
 * links. Its document is [markdown], controlled as a [CodeEditor]'s text is: each change the user
 * makes (typing, pasting, the toolbar, Ctrl+B, undo) calls [onMarkdownChange] with the whole
 * document, and one the app doesn't take reverts. What is typed as Markdown ("# ", "- ", `**bold**`)
 * is formatted as it is typed unless [markdownShortcuts] is false.
 *
 * - [toolbar] shows Raven's toolbar of looks and kinds of paragraph above the text; an app that
 *   makes its own reads [RichTextEditorState.style] and [RichTextEditorState.block] and calls its
 *   commands.
 * - [readOnly] lets the text be selected and copied, and a plain click follow a link.
 * - [onLinkClick] gets a link followed (Ctrl+click, or a click when [readOnly]); null leaves it to
 *   Raven, which opens http, https and mailto links in the browser.
 * - [state] follows the selection, the looks there and the history, and has the commands; it also
 *   reads the document as HTML or plain text, and writes HTML.
 */
@Composable
public fun RichTextEditor(
    markdown: String,
    onMarkdownChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    state: RichTextEditorState = rememberRichTextEditorState(),
    readOnly: Boolean = false,
    placeholder: String = "",
    toolbar: Boolean = true,
    markdownShortcuts: Boolean = true,
    spellCheck: Boolean = false,
    spellLanguage: String? = null,
    textStyle: TextStyle = RavenTheme.typography.body,
    onLinkClick: ((String) -> Unit)? = null,
) {
    val follower = remember { RichTextFollower() }
    val font = rememberRavenFont(textStyle.fontFamily, textStyle.fontWeight, textStyle.fontStyle)
    val textColor = roleColors(R_COLOR_TEXT to textStyle.color)
    RavenWidget(RichTextEditorWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(font to textStyle.fontSize, RichFont)
        bind(textColor, WidgetColors)
        bind(readOnly, RichReadOnly)
        bind(placeholder, RichPlaceholder)
        bind(toolbar, RichToolbar)
        bind(markdownShortcuts, RichMarkdownShortcuts)
        bind(spellCheck, RichSpellCheck)
        bind(spellLanguage, RichSpellLanguage)
        bind(markdown, RichTextMarkdown)
        bind(onMarkdownChange, RichTextChanged)
        bindRegistered(onLinkClick, RichTextLinkClicked)
    })
}

private fun flag(on: Boolean) = if (on) R_TRUE else R_FALSE

/** R_INVALID_ID is the theme's font, 0 the theme's size. */
private val RichFont = Property<Pair<Rid, TextUnit>> { widget, (font, size) ->
    Rrich_text_editor_set_font(widget, font, if (size.isSpecified) size.value else 0f)
}
private val RichReadOnly = Property<Boolean> { widget, readOnly -> Rrich_text_editor_set_read_only(widget, flag(readOnly)) }
private val RichPlaceholder = Property<String> { widget, text -> Rrich_text_editor_set_placeholder(widget, text) }
private val RichToolbar = Property<Boolean> { widget, shown -> Rrich_text_editor_set_toolbar(widget, flag(shown)) }
private val RichMarkdownShortcuts = Property<Boolean> { widget, on -> Rrich_text_editor_set_markdown_shortcuts(widget, flag(on)) }
private val RichSpellCheck = Property<Boolean> { widget, on -> Rrich_text_editor_set_spell_check(widget, flag(on)) }
private val RichSpellLanguage = Property<String?> { widget, language -> Rrich_text_editor_set_spell_language(widget, language) }

/** A look of text in a [RichTextEditor]. [Link] is only reported: [RichTextEditorState.setLink] makes links. */
public enum class RichTextStyle(internal val bit: UInt) {
    Bold(R_RICH_TEXT_BOLD.toUInt()),
    Italic(R_RICH_TEXT_ITALIC.toUInt()),
    Underline(R_RICH_TEXT_UNDERLINE.toUInt()),
    Strikethrough(R_RICH_TEXT_STRIKETHROUGH.toUInt()),
    Code(R_RICH_TEXT_CODE.toUInt()),
    Link(R_RICH_TEXT_LINK.toUInt()),
    ;

    internal companion object {
        fun of(bits: UInt): Set<RichTextStyle> = entries.filterTo(LinkedHashSet()) { bits and it.bit != 0u }
    }
}

/** The kind of a paragraph of a [RichTextEditor]. */
public enum class RichTextBlock(internal val raven: RRichTextBlock) {
    Paragraph(R_RICH_TEXT_PARAGRAPH),
    Heading1(R_RICH_TEXT_HEADING_1),
    Heading2(R_RICH_TEXT_HEADING_2),
    Heading3(R_RICH_TEXT_HEADING_3),

    /** An item of a bulleted list. */
    BulletList(R_RICH_TEXT_BULLET_LIST),

    /** An item of a numbered list. */
    NumberedList(R_RICH_TEXT_NUMBERED_LIST),
    Quote(R_RICH_TEXT_QUOTE),

    /** A line of a block of code: monospace, kept as typed, no looks. */
    CodeBlock(R_RICH_TEXT_CODE_BLOCK),
    ;

    internal companion object {
        fun of(raven: RRichTextBlock): RichTextBlock = entries.firstOrNull { it.raven == raven } ?: Paragraph
    }
}

/** A place in a [RichTextEditor]'s document: a [paragraph] and an [offset] in its text, both from 0, the offset in UTF-8 bytes. */
public data class RichTextPosition(val paragraph: Int, val offset: Int)

/** What is selected in a [RichTextEditor], from [anchor] to [caret]; equal, the caret is there and nothing is selected. */
public data class RichTextSelection(val anchor: RichTextPosition, val caret: RichTextPosition) {
    val collapsed: Boolean get() = anchor == caret
}

/** A paragraph of a [RichTextEditor]'s document: its [text] without its looks, its [block], and how deep an item of a list is ([indent]). */
public data class RichTextParagraph(val text: String, val block: RichTextBlock, val indent: Int)

/**
 * A [RichTextEditor]'s commands, and what it follows of the editor, read once a frame: the
 * [selection], the looks of the selection ([style]) and the kind of the caret's paragraph ([block]),
 * the [link] there, and [canUndo] and [canRedo]. It holds no document: the editor shows its
 * `markdown`, and the commands that change the document call `onMarkdownChange`. Commands on a state
 * no editor shows do nothing, and those that answer answer null, "" or false.
 */
@Stable
public class RichTextEditorState internal constructor() {
    private var editor: Rid? = null

    public var selection: RichTextSelection by mutableStateOf(RichTextSelection(RichTextPosition(0, 0), RichTextPosition(0, 0)))
        private set

    /** The looks the whole selection has (with nothing selected, those of what is typed next); [RichTextStyle.Link] when some of it is a link. */
    public var style: Set<RichTextStyle> by mutableStateOf(emptySet())
        private set

    /** The kind of the caret's paragraph. */
    public var block: RichTextBlock by mutableStateOf(RichTextBlock.Paragraph)
        private set

    /** The address of the link at the caret (or the start of the selection), null for none. */
    public var link: String? by mutableStateOf(null)
        private set

    public var canUndo: Boolean by mutableStateOf(false)
        private set

    public var canRedo: Boolean by mutableStateOf(false)
        private set

    /** Turns [style] on or off over the selection; with nothing selected, for what is typed next. */
    public fun setStyle(style: RichTextStyle, enabled: Boolean): Unit = command { Rrich_text_editor_set_style(it, style.bit, flag(enabled)) }

    /** Turns [style] off where all the selection has it, else on, as Ctrl+B does. */
    public fun toggleStyle(style: RichTextStyle): Unit = command { Rrich_text_editor_toggle_style(it, style.bit) }

    /** Makes the paragraphs of the selection [block]s. Lines of code lose their looks. */
    public fun setBlock(block: RichTextBlock): Unit = command { Rrich_text_editor_set_block(it, block.raven) }

    /** Indents ([levels] > 0) or outdents the items of lists of the selection, as Tab and Shift+Tab do. */
    public fun indent(levels: Int = 1): Unit = command { Rrich_text_editor_indent(it, levels) }

    /** Makes the selection a link to [url] (null: no link); with nothing selected, the link the caret is in, or [url] typed as one. */
    public fun setLink(url: String?): Unit = command { Rrich_text_editor_set_link(it, url) }

    /** Opens Raven's bar where the address of the selection's link is typed, as Ctrl+K does. */
    public fun editLink(): Unit = command { Rrich_text_editor_edit_link(it) }

    public fun undo(): Boolean = command(false) { Rrich_text_editor_undo(it) == R_TRUE }

    public fun redo(): Boolean = command(false) { Rrich_text_editor_redo(it) == R_TRUE }

    /** Forgets the history: nothing to undo or redo. */
    public fun clearHistory(): Unit = command { Rrich_text_editor_clear_history(it) }

    /** Selects from [anchor] to [caret]; out-of-range positions are clamped. */
    public fun select(anchor: RichTextPosition, caret: RichTextPosition = anchor): Unit =
        command { Rrich_text_editor_set_selection(it, anchor.paragraph, anchor.offset, caret.paragraph, caret.offset) }

    public fun selectAll(): Unit = command { Rrich_text_editor_select_all(it) }

    /** The selected text without its looks, "" for none. */
    public fun selectedText(): String = editor?.let { Rrich_text_editor_get_selected_text(it).toRavenString() } ?: ""

    /** Types [text] in place of the selection, as one step of the history. */
    public fun insertText(text: String): Unit = command { Rrich_text_editor_insert_text(it, text) }

    /** Puts [markdown] in place of the selection, as one step of the history. */
    public fun insertMarkdown(markdown: String): Unit = command { Rrich_text_editor_insert_markdown(it, markdown) }

    /** Puts [html] in place of the selection, as pasting it would: only what the document can hold is kept. */
    public fun insertHtml(html: String): Unit = command { Rrich_text_editor_insert_html(it, html) }

    /** The document as HTML (a fragment of h1-h3, p, lists, blockquote, pre, strong, em, u, s, code and a). */
    public fun html(): String = editor?.let { Rrich_text_editor_get_html(it).toRavenString() } ?: ""

    /** The document's text without its looks, a line per paragraph. */
    public fun text(): String = editor?.let { Rrich_text_editor_get_text(it).toRavenString() } ?: ""

    /** Replaces the document with [html], keeping what it can hold, and clears the history; `onMarkdownChange` gets it as Markdown. */
    public fun setHtml(html: String): Unit = command { Rrich_text_editor_set_html(it, html) }

    /** Replaces the document with plain [text], a paragraph per line, and clears the history. */
    public fun setText(text: String): Unit = command { Rrich_text_editor_set_text(it, text) }

    /** The document's paragraphs, read when asked. */
    public fun paragraphs(): List<RichTextParagraph> = editor?.let { widget ->
        List(Rrich_text_editor_get_paragraph_count(widget)) {
            RichTextParagraph(
                Rrich_text_editor_get_paragraph_text(widget, it).toRavenString(),
                RichTextBlock.of(Rrich_text_editor_get_paragraph_block(widget, it)),
                Rrich_text_editor_get_paragraph_indent(widget, it),
            )
        }
    } ?: emptyList()

    /** The looks of the character at [position]. */
    public fun styleAt(position: RichTextPosition): Set<RichTextStyle> =
        editor?.let { RichTextStyle.of(Rrich_text_editor_get_style_at(it, position.paragraph, position.offset)) } ?: emptySet()

    /** Scrolls so that the caret is seen. */
    @Suppress("RedundantSuspendModifier") // a suspend call, as LazyListState.scrollToItem is
    public suspend fun scrollToCaret() {
        editor?.let(::Rrich_text_editor_scroll_to_caret)
    }

    private inline fun <T> command(otherwise: T, action: (Rid) -> T): T {
        val widget = editor ?: return otherwise
        return action(widget).also { follow(widget) }
    }

    private inline fun command(action: (Rid) -> Unit): Unit = command(Unit, action)

    internal fun attach(widget: Rid) {
        editor = widget
        follow(widget)
    }

    internal fun detach(widget: Rid) {
        if (editor == widget) editor = null
    }

    /** Reads the selection, the looks there and the history. */
    internal fun follow(widget: Rid) {
        val selected = memScoped {
            val anchorParagraph = alloc<IntVar>()
            val anchorOffset = alloc<IntVar>()
            val caretParagraph = alloc<IntVar>()
            val caretOffset = alloc<IntVar>()
            Rrich_text_editor_get_selection(widget, anchorParagraph.ptr, anchorOffset.ptr, caretParagraph.ptr, caretOffset.ptr)
            RichTextSelection(RichTextPosition(anchorParagraph.value, anchorOffset.value), RichTextPosition(caretParagraph.value, caretOffset.value))
        }
        if (selected != selection) selection = selected
        val looks = RichTextStyle.of(Rrich_text_editor_get_style(widget))
        if (looks != style) style = looks
        val kind = RichTextBlock.of(Rrich_text_editor_get_block(widget))
        if (kind != block) block = kind
        val address = Rrich_text_editor_get_link(widget)?.toRavenString()
        if (address != link) link = address
        val undo = Rrich_text_editor_can_undo(widget) == R_TRUE
        if (undo != canUndo) canUndo = undo
        val redo = Rrich_text_editor_can_redo(widget) == R_TRUE
        if (redo != canRedo) canRedo = redo
    }
}

/** A [RichTextEditorState] remembered across recompositions, for a [RichTextEditor]. */
@Composable
public fun rememberRichTextEditorState(): RichTextEditorState = remember { RichTextEditorState() }

/** Points a [RichTextEditorState] at its editor, and has it follow the editor each frame. */
private class RichTextFollower : WidgetFollower {
    private var editor: Rid? = null

    var state: RichTextEditorState? = null
        set(value) {
            if (value === field) return
            editor?.let { widget ->
                field?.detach(widget)
                value?.attach(widget)
            }
            field = value
        }

    override fun attach(widget: Rid) {
        editor = widget
        state?.attach(widget)
    }

    override fun follow(widget: Rid) {
        state?.follow(widget)
    }

    override fun detach(widget: Rid) {
        state?.detach(widget)
        editor = null
    }
}
