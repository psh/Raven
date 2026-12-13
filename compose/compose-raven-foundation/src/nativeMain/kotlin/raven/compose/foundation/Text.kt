package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import raven.cinterop.RTextAlign
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_LABEL
import raven.cinterop.Rid
import raven.cinterop.Rlabel_set_color
import raven.cinterop.Rlabel_set_font
import raven.cinterop.Rlabel_set_markdown
import raven.cinterop.Rlabel_set_mermaid
import raven.cinterop.Rlabel_set_selectable
import raven.cinterop.Rlabel_set_text
import raven.cinterop.Rlabel_set_text_align
import raven.cinterop.Rlabel_set_text_size
import raven.cinterop.Rlabel_set_wrap
import raven.cinterop.Rwidget_clear_color
import raven.compose.foundation.text.selection.LocalTextSelectable
import raven.compose.ui.Modifier
import raven.compose.ui.theme.providedContentColor
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.bindLinkClick
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.platform.LocalUriHandler
import raven.compose.ui.text.LocalTextStyle
import raven.compose.ui.text.TextAlign
import raven.compose.ui.text.TextStyle
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.text.font.FontStyle
import raven.compose.ui.text.font.FontWeight
import raven.compose.ui.text.font.rememberRavenFont
import raven.compose.ui.text.ravenTextAlign
import raven.compose.ui.unit.TextUnit
import raven.compose.ui.unit.isSpecified
import raven.compose.ui.unit.resolveSp
import raven.compose.ui.text.AnnotatedString
import raven.compose.ui.text.LinkAnnotation
import raven.compose.ui.text.SpanStyle
import raven.compose.ui.text.style.TextDecoration
import raven.compose.ui.text.style.TextOverflow
import raven.compose.ui.LocalRavenHost
import raven.compose.ui.RavenHost
import raven.compose.ui.text.font.textFont
import raven.cinterop.RTextSpan
import raven.cinterop.R_METRIC_FONT_SIZE
import raven.cinterop.R_SPAN_BOLD
import raven.cinterop.R_SPAN_ITALIC
import raven.cinterop.R_SPAN_LINE_THROUGH
import raven.cinterop.R_SPAN_UNDERLINE
import raven.cinterop.R_TEXT_OVERFLOW_CLIP
import raven.cinterop.R_TEXT_OVERFLOW_ELLIPSIS
import raven.cinterop.R_TEXT_OVERFLOW_VISIBLE
import raven.cinterop.Rlabel_set_max_lines
import raven.cinterop.Rlabel_set_overflow
import raven.cinterop.Rlabel_set_spans
import raven.cinterop.Rtheme_get_metric
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.cstr
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlin.math.roundToInt

private val TextWidget = WidgetDescriptor("Text", R_WIDGET_LABEL)

private val LabelText = Property<String> { widget, text -> Rlabel_set_text(widget, text) }

/** Unspecified clears the label's own colour, so the theme's shows again. */
private val LabelColor = Property<Color> { widget, color ->
    if (color.isSpecified) color.toRaven { r, g, b, a -> Rlabel_set_color(widget, r, g, b, a) } else Rwidget_clear_color(widget, R_COLOR_TEXT)
}

/** In sp; 0 is Raven's "the theme's size". */
private val LabelTextSize = Property<Float> { widget, size -> Rlabel_set_text_size(widget, size) }

/** Int.MAX_VALUE, Compose's "no limit", is Raven's 0. */
private val LabelMaxLines = Property<Int> { widget, lines -> Rlabel_set_max_lines(widget, if (lines == Int.MAX_VALUE) 0 else lines) }

private val LabelOverflow = Property<TextOverflow> { widget, overflow ->
    Rlabel_set_overflow(
        widget,
        when (overflow) {
            TextOverflow.Clip -> R_TEXT_OVERFLOW_CLIP
            TextOverflow.Ellipsis -> R_TEXT_OVERFLOW_ELLIPSIS
            TextOverflow.Visible -> R_TEXT_OVERFLOW_VISIBLE
        },
    )
}

/** One of a label's styled spans, in UTF-8 bytes of its text (`RTextSpan`). */
internal data class LabelSpan(
    val start: Int,
    val end: Int,
    val color: UInt = 0u,
    val background: UInt = 0u,
    val size: Float = 0f,
    val font: Rid = 0u,
    val flags: UInt = 0u,
    val link: String? = null,
)

private val LabelSpans = Property<List<LabelSpan>> { widget, spans ->
    memScoped {
        val array = allocArray<RTextSpan>(spans.size.coerceAtLeast(1))
        spans.forEachIndexed { i, span ->
            val out = array[i]
            out.start = span.start
            out.end = span.end
            out.color = span.color
            out.background = span.background
            out.size = span.size
            out.font = span.font
            out.flags = span.flags
            out.link = span.link?.cstr?.getPointer(this)
        }
        Rlabel_set_spans(widget, if (spans.isEmpty()) null else array, spans.size)
    }
}

/** [color] as Raven's 0xRRGGBBAA; 0 for unspecified, the label's own. */
private fun packed(color: Color): UInt = if (!color.isSpecified) 0u else
    ((color.red * 255f).roundToInt().coerceIn(0, 255).toUInt() shl 24) or ((color.green * 255f).roundToInt().coerceIn(0, 255).toUInt() shl 16) or
        ((color.blue * 255f).roundToInt().coerceIn(0, 255).toUInt() shl 8) or (color.alpha * 255f).roundToInt().coerceIn(0, 255).toUInt()

/** For each UTF-16 index of [text] (and its end), where it starts in the UTF-8 bytes. */
internal fun utf8Offsets(text: String): IntArray {
    val offsets = IntArray(text.length + 1)
    var bytes = 0
    var i = 0
    while (i < text.length) {
        offsets[i] = bytes
        val c = text[i]
        if (c.isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()) {
            offsets[i + 1] = bytes
            bytes += 4
            i += 2
            continue
        }
        bytes += when {
            c.code < 0x80 -> 1
            c.code < 0x800 -> 2
            else -> 3
        }
        i++
    }
    offsets[text.length] = bytes
    return offsets
}

private fun decorationFlags(decoration: TextDecoration?): UInt =
    (if (decoration != null && TextDecoration.Underline in decoration && decoration.mask != 0) R_SPAN_UNDERLINE.toUInt() else 0u) or
        (if (decoration != null && TextDecoration.LineThrough in decoration && decoration.mask != 0) R_SPAN_LINE_THROUGH.toUInt() else 0u)

private val TextDecoration.mask: Int get() = (if (TextDecoration.Underline in this) 1 else 0) or (if (TextDecoration.LineThrough in this) 2 else 0)

/** A [SpanStyle] over [start] to [end] as Raven's span; its em size against [textSize] (sp). */
private fun spanOf(style: SpanStyle, start: Int, end: Int, textSize: Float, host: RavenHost, link: String? = null): LabelSpan {
    val bold = style.fontWeight?.let { it.weight >= 600 } == true
    val italic = style.fontStyle == FontStyle.Italic
    val flags = (if (bold) R_SPAN_BOLD.toUInt() else 0u) or (if (italic) R_SPAN_ITALIC.toUInt() else 0u) or decorationFlags(style.textDecoration)
    val size = if (style.fontSize.isSpecified) style.fontSize.resolveSp(raven.compose.ui.unit.TextUnit(textSize, raven.compose.ui.unit.TextUnitType.Sp), ::themeTextSize) else 0f
    val font = style.fontFamily?.let { host.textFont(it, null, null) } ?: 0u
    return LabelSpan(start, end, packed(style.color), packed(style.background), size, font, flags, link)
}

/** The theme's text size, in sp, for `em` with nothing inherited. */
private fun themeTextSize(): Float = Rtheme_get_metric(R_METRIC_FONT_SIZE)

/**
 * [text]'s styled ranges and links as Raven's spans, in UTF-8 bytes; links named by their index in
 * the text's links, which [linkHandler] finds again when one is clicked.
 */
internal fun spansOf(text: AnnotatedString, decoration: TextDecoration?, textSize: Float, host: RavenHost): Pair<List<LabelSpan>, List<LinkAnnotation>> {
    val offsets = utf8Offsets(text.text)
    fun at(i: Int) = offsets[i.coerceIn(0, text.length)]
    val spans = ArrayList<LabelSpan>()
    // the whole text's decoration first, so a range's own comes over it
    decorationFlags(decoration).takeIf { it != 0u }?.let { spans += LabelSpan(0, at(text.length), flags = it) }
    text.spanStyles.forEach { spans += spanOf(it.item, at(it.start), at(it.end), textSize, host) }
    val links = text.getLinkAnnotations(0, text.length).sortedBy { it.start }
    links.forEachIndexed { i, range ->
        spans += spanOf(range.item.styles?.style ?: SpanStyle(), at(range.start), at(range.end), textSize, host, link = "$i")
    }
    return spans to links.map { it.item }
}


/** R_INVALID_ID is the font the label inherits: a `RavenTheme`'s, or the theme's. */
private val LabelFont = Property<Rid> { widget, font -> Rlabel_set_font(widget, font) }
private val LabelAlign = Property<RTextAlign> { widget, align -> Rlabel_set_text_align(widget, align) }
private val LabelWrap = Property<Boolean> { widget, wrap -> Rlabel_set_wrap(widget, if (wrap) R_TRUE else R_FALSE) }

/** Inside a `SelectionContainer`. Raven clears the selection when it is switched off. */
private val LabelSelectable = Property<Boolean> { widget, selectable ->
    Rlabel_set_selectable(widget, if (selectable) R_TRUE else R_FALSE)
}

/**
 * Shows [text] as [style] says, the theme's by default, with each parameter given winning over the
 * style: [color], [fontSize], the [fontFamily] in [fontWeight] and [fontStyle], and [textAlign]
 * within the Text's width.
 *
 * Unlike Compose, a Text keeps to one line unless [softWrap] is true, as Raven's labels do: then it
 * wraps on the width its parent gives it. A weight of 600 or more is bold; any other is regular.
 *
 * Inside a `SelectionContainer`, the text can be selected and copied.
 */
@Composable
public fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    textAlign: TextAlign? = null,
    softWrap: Boolean = false,
    textDecoration: TextDecoration? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
) {
    TextLabel(AnnotatedString(text), modifier, color, fontSize, fontFamily, fontWeight, fontStyle, textAlign, softWrap, textDecoration, overflow, maxLines, style)
}

/**
 * Shows [text] with its styled ranges and links, as Compose's: each `SpanStyle` (colour,
 * background, size, weight, style, family, decoration) is a styled span of Raven's label (spec
 * section 6, Text), the rest as [Text]'s parameters and [style] say. A link clicked calls its
 * listener, else [LocalUriHandler] opens a URL.
 */
@Composable
public fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    textAlign: TextAlign? = null,
    softWrap: Boolean = false,
    textDecoration: TextDecoration? = null,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    style: TextStyle = LocalTextStyle.current,
) {
    TextLabel(text, modifier, color, fontSize, fontFamily, fontWeight, fontStyle, textAlign, softWrap, textDecoration, overflow, maxLines, style)
}

@Composable
private fun TextLabel(
    text: AnnotatedString,
    modifier: Modifier,
    color: Color,
    fontSize: TextUnit,
    fontFamily: FontFamily?,
    fontWeight: FontWeight?,
    fontStyle: FontStyle?,
    textAlign: TextAlign?,
    softWrap: Boolean,
    textDecoration: TextDecoration?,
    overflow: TextOverflow,
    maxLines: Int,
    style: TextStyle,
) {
    require(maxLines > 0) { "maxLines must be at least 1, not $maxLines" }
    val inherited = LocalTextStyle.current.fontSize
    val styled = style.merge(TextStyle(color, fontSize, fontFamily, fontWeight, fontStyle, textAlign, textDecoration))
    // Without a colour of its own, the content colour an ancestor provided (spec section 6).
    val contentColor = providedContentColor()
    val merged = if (styled.color.isSpecified || !contentColor.isSpecified) styled else styled.merge(TextStyle(color = contentColor))
    val font = rememberRavenFont(merged.fontFamily, merged.fontWeight, merged.fontStyle)
    val selectable = LocalTextSelectable.current
    // An em size is of the size the Text inherits (spec section 6, Text).
    val size = merged.fontSize.resolveSp(inherited, ::themeTextSize)
    val host = LocalRavenHost.current
    val (spans, links) = remember(text, merged.textDecoration, size, host) {
        spansOf(text, merged.textDecoration, if (size > 0f) size else themeTextSize(), host)
    }
    val uriHandler = rememberUpdatedState(LocalUriHandler.current)
    val latestLinks = rememberUpdatedState(links)
    val onLink = remember {
        { name: String ->
            val link = name.toIntOrNull()?.let { latestLinks.value.getOrNull(it) }
            when {
                link == null -> Unit
                link.linkInteractionListener != null -> link.linkInteractionListener!!.onClick(link)
                link is LinkAnnotation.Url -> uriHandler.value.openUri(link.url)
                else -> Unit
            }
        }
    }
    RavenWidget(TextWidget, modifier, {
        bind(text.text, LabelText)
        bind(spans, LabelSpans)
        bind(merged.color, LabelColor)
        bind(size, LabelTextSize)
        bind(font, LabelFont)
        bind(ravenTextAlign(merged.textAlign), LabelAlign)
        // more than one line asked for: the text wraps, as Compose's does by default
        bind(softWrap || maxLines in 2 until Int.MAX_VALUE, LabelWrap)
        bind(maxLines, LabelMaxLines)
        bind(overflow, LabelOverflow)
        bind(selectable, LabelSelectable)
        if (links.isNotEmpty()) bindLinkClick(onLink)
    })
}

private val MarkdownTextWidget = WidgetDescriptor("MarkdownText", R_WIDGET_LABEL)

/** Whether a Markdown label draws its `mermaid` blocks as diagrams (Raven's default) or as code. */
private val LabelMermaid = Property<Boolean> { widget, drawn -> Rlabel_set_mermaid(widget, if (drawn) R_TRUE else R_FALSE) }

/** Markdown is switched on with the first text; Raven does nothing when it is on already. */
private val LabelMarkdown = Property<String> { widget, markdown ->
    Rlabel_set_markdown(widget, R_TRUE)
    Rlabel_set_text(widget, markdown)
}

/**
 * Shows [markdown] drawn as Raven draws Markdown: headings, emphasis, code, lists, quotes, tables
 * and links, in the theme's colours, wrapped on the label's width. A link clicked calls
 * [onLinkClick] with its address; without one, [LocalUriHandler] opens it, by default in the
 * user's browser or mail program. Raven's own link handling is never used, so an `action:` link is
 * not a Raven action: an app that wants one handles it in [onLinkClick].
 *
 * [style] gives the body text its colour, size, font and alignment. Strong and emphasised text use
 * the family's bold and italic, and headings are sized from the body by Raven's own factors.
 *
 * Inside a `SelectionContainer`, the text can be selected and copied without its marks; links are
 * still clicked.
 *
 * A block of code whose language is `mermaid` is drawn as its diagram (a flowchart, a sequence, a
 * state diagram or a pie; see [MermaidView]), scaled down to the width; with [mermaid] false it is
 * shown as code.
 */
@Composable
public fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    overflow: TextOverflow = TextOverflow.Clip,
    maxLines: Int = Int.MAX_VALUE,
    mermaid: Boolean = true,
    onLinkClick: ((String) -> Unit)? = null,
) {
    require(maxLines > 0) { "maxLines must be at least 1, not $maxLines" }
    val font = rememberRavenFont(style.fontFamily, style.fontWeight, style.fontStyle)
    val size = style.fontSize.resolveSp(TextUnit.Unspecified, ::themeTextSize)
    // The handler is read when a link is clicked, so the label's callback stays the same lambda.
    val uriHandler = rememberUpdatedState(LocalUriHandler.current)
    val openUri = remember { { url: String -> uriHandler.value.openUri(url) } }
    val selectable = LocalTextSelectable.current
    RavenWidget(MarkdownTextWidget, modifier, {
        bind(mermaid, LabelMermaid)
        bind(markdown, LabelMarkdown)
        bind(style.color, LabelColor)
        bind(size, LabelTextSize)
        bind(font, LabelFont)
        bind(ravenTextAlign(style.textAlign), LabelAlign)
        bind(maxLines, LabelMaxLines)
        bind(overflow, LabelOverflow)
        bindLinkClick(onLinkClick ?: openUri)
        bind(selectable, LabelSelectable)
    })
}
