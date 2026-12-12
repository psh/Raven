package raven.compose.ui.text

import androidx.compose.runtime.Immutable
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.text.font.FontStyle
import raven.compose.ui.text.font.FontWeight
import raven.compose.ui.text.style.TextDecoration
import raven.compose.ui.unit.TextUnit
import raven.compose.ui.unit.isSpecified

/**
 * How a range of text looks, as Compose's: each property left unspecified (or null) is the text's
 * own. `Text(AnnotatedString)` gives Raven's label each range as a styled span (spec section 6,
 * Text). A weight of 600 or more is bold, as in `Text`.
 */
@Immutable
public data class SpanStyle(
    val color: Color = Color.Unspecified,
    val fontSize: TextUnit = TextUnit.Unspecified,
    val fontWeight: FontWeight? = null,
    val fontStyle: FontStyle? = null,
    val fontFamily: FontFamily? = null,
    val background: Color = Color.Unspecified,
    val textDecoration: TextDecoration? = null,
) {
    /** This style, with what [other] specifies winning. */
    public fun merge(other: SpanStyle?): SpanStyle = if (other == null) this else SpanStyle(
        color = if (other.color.isSpecified) other.color else color,
        fontSize = if (other.fontSize.isSpecified) other.fontSize else fontSize,
        fontWeight = other.fontWeight ?: fontWeight,
        fontStyle = other.fontStyle ?: fontStyle,
        fontFamily = other.fontFamily ?: fontFamily,
        background = if (other.background.isSpecified) other.background else background,
        textDecoration = other.textDecoration ?: textDecoration,
    )

    public operator fun plus(other: SpanStyle): SpanStyle = merge(other)
}

/** What happens when a link is clicked, as Compose's. */
public fun interface LinkInteractionListener {
    public fun onClick(link: LinkAnnotation)
}

/** How a link looks, as Compose's: [style] always; the states' styles are taken and ignored. */
@Immutable
public class TextLinkStyles(
    public val style: SpanStyle? = null,
    public val focusedStyle: SpanStyle? = null,
    public val hoveredStyle: SpanStyle? = null,
    public val pressedStyle: SpanStyle? = null,
) {
    override fun equals(other: Any?): Boolean = other is TextLinkStyles && style == other.style && focusedStyle == other.focusedStyle &&
        hoveredStyle == other.hoveredStyle && pressedStyle == other.pressedStyle

    override fun hashCode(): Int = listOf(style, focusedStyle, hoveredStyle, pressedStyle).hashCode()
}

/**
 * A link on a range of text, as Compose's: a [Url], opened by its listener or else by
 * `LocalUriHandler`, or a [Clickable] its listener handles.
 */
public sealed class LinkAnnotation {
    public abstract val styles: TextLinkStyles?
    public abstract val linkInteractionListener: LinkInteractionListener?

    public class Url(
        public val url: String,
        override val styles: TextLinkStyles? = null,
        override val linkInteractionListener: LinkInteractionListener? = null,
    ) : LinkAnnotation() {
        override fun equals(other: Any?): Boolean =
            other is Url && url == other.url && styles == other.styles && linkInteractionListener == other.linkInteractionListener

        override fun hashCode(): Int = url.hashCode()

        override fun toString(): String = "LinkAnnotation.Url(url=$url)"
    }

    public class Clickable(
        public val tag: String,
        override val styles: TextLinkStyles? = null,
        override val linkInteractionListener: LinkInteractionListener?,
    ) : LinkAnnotation() {
        override fun equals(other: Any?): Boolean =
            other is Clickable && tag == other.tag && styles == other.styles && linkInteractionListener == other.linkInteractionListener

        override fun hashCode(): Int = tag.hashCode()

        override fun toString(): String = "LinkAnnotation.Clickable(tag=$tag)"
    }
}

/**
 * Text with styled ranges, links and string annotations, as Compose's. Indices are of [text], in
 * UTF-16 chars, as Kotlin's strings count them.
 */
@Immutable
public class AnnotatedString internal constructor(
    public val text: String,
    public val spanStyles: List<Range<SpanStyle>>,
    internal val annotations: List<Range<out Any>>,
) : CharSequence {
    /** [text] with [spanStyles] over it, as Compose's. */
    public constructor(text: String, spanStyles: List<Range<SpanStyle>> = emptyList()) : this(text, spanStyles, emptyList())

    /** A range of an [AnnotatedString] and what it holds, as Compose's. */
    @Immutable
    public data class Range<T>(val item: T, val start: Int, val end: Int, val tag: String = "") {
        init {
            require(start <= end) { "a range starts before it ends: $start..$end" }
        }
    }

    override val length: Int get() = text.length

    override fun get(index: Int): Char = text[index]

    override fun subSequence(startIndex: Int, endIndex: Int): AnnotatedString {
        require(startIndex <= endIndex) { "start ($startIndex) is after end ($endIndex)" }
        fun <T> cut(ranges: List<Range<out T>>): List<Range<out T>> = ranges.mapNotNull { r ->
            val s = maxOf(r.start, startIndex)
            val e = minOf(r.end, endIndex)
            if (s < e || (r.start == r.end && r.start in startIndex..endIndex)) Range(r.item, s - startIndex, e - startIndex, r.tag) else null
        }
        @Suppress("UNCHECKED_CAST")
        return AnnotatedString(text.substring(startIndex, endIndex), cut(spanStyles) as List<Range<SpanStyle>>, cut(annotations))
    }

    /** This text followed by [other], its ranges moved along. */
    public operator fun plus(other: AnnotatedString): AnnotatedString =
        buildAnnotatedString {
            append(this@AnnotatedString)
            append(other)
        }

    /** The link annotations over [start] to [end]. */
    @Suppress("UNCHECKED_CAST")
    public fun getLinkAnnotations(start: Int, end: Int): List<Range<LinkAnnotation>> =
        annotations.filter { it.item is LinkAnnotation && it.start < end && it.end > start } as List<Range<LinkAnnotation>>

    /** The string annotations tagged [tag] over [start] to [end], as Compose's. */
    @Suppress("UNCHECKED_CAST")
    public fun getStringAnnotations(tag: String, start: Int, end: Int): List<Range<String>> =
        annotations.filter { it.item is String && it.tag == tag && it.start <= end && it.end >= start } as List<Range<String>>

    /** The string annotations of any tag over [start] to [end]. */
    @Suppress("UNCHECKED_CAST")
    public fun getStringAnnotations(start: Int, end: Int): List<Range<String>> =
        annotations.filter { it.item is String && it.start <= end && it.end >= start } as List<Range<String>>

    /** Whether a link is over any of [start] to [end]. */
    public fun hasLinkAnnotations(start: Int, end: Int): Boolean = getLinkAnnotations(start, end).isNotEmpty()

    override fun equals(other: Any?): Boolean =
        other is AnnotatedString && text == other.text && spanStyles == other.spanStyles && annotations == other.annotations

    override fun hashCode(): Int = (text.hashCode() * 31 + spanStyles.hashCode()) * 31 + annotations.hashCode()

    override fun toString(): String = text

    /** Builds an [AnnotatedString], as Compose's: appended text, and styles and links pushed and popped over it. */
    public class Builder(capacity: Int = 16) : Appendable {
        private val text = StringBuilder(capacity)
        private val styles = ArrayList<Range<SpanStyle>>()
        private val annotations = ArrayList<Range<out Any>>()

        // Pushed and not popped yet: what it is, where it starts, and its tag.
        private class Open(val item: Any, val start: Int, val tag: String, val isStyle: Boolean)

        private val open = ArrayList<Open>()

        public constructor(text: String) : this() {
            append(text)
        }

        public constructor(text: AnnotatedString) : this() {
            append(text)
        }

        /** How long the text is so far. */
        public val length: Int get() = text.length

        override fun append(value: Char): Builder = apply { text.append(value) }

        override fun append(value: CharSequence?): Builder = apply {
            if (value is AnnotatedString) append(value) else text.append(value)
        }

        override fun append(value: CharSequence?, startIndex: Int, endIndex: Int): Builder = apply {
            if (value is AnnotatedString) append(value.subSequence(startIndex, endIndex)) else text.append(value, startIndex, endIndex)
        }

        public fun append(text: String) {
            this.text.append(text)
        }

        /** [text] and its ranges, moved to where it goes. */
        public fun append(text: AnnotatedString) {
            val at = this.text.length
            this.text.append(text.text)
            text.spanStyles.forEach { styles += Range(it.item, it.start + at, it.end + at, it.tag) }
            text.annotations.forEach { annotations += Range(it.item, it.start + at, it.end + at, it.tag) }
        }

        /** Styles [start] to [end] with [style]. */
        public fun addStyle(style: SpanStyle, start: Int, end: Int) {
            styles += Range(style, start, end)
        }

        /** A string annotation tagged [tag] over [start] to [end], as Compose's. */
        public fun addStringAnnotation(tag: String, annotation: String, start: Int, end: Int) {
            annotations += Range(annotation, start, end, tag)
        }

        /** A link over [start] to [end]. */
        public fun addLink(url: LinkAnnotation.Url, start: Int, end: Int) {
            annotations += Range(url, start, end)
        }

        /** A link over [start] to [end]. */
        public fun addLink(clickable: LinkAnnotation.Clickable, start: Int, end: Int) {
            annotations += Range(clickable, start, end)
        }

        /** Styles what is appended from now on with [style], until [pop]; returns its index for `pop(index)`. */
        public fun pushStyle(style: SpanStyle): Int {
            open += Open(style, text.length, "", isStyle = true)
            return open.size - 1
        }

        /** Annotates what is appended from now on with [annotation] tagged [tag], until [pop]. */
        public fun pushStringAnnotation(tag: String, annotation: String): Int {
            open += Open(annotation, text.length, tag, isStyle = false)
            return open.size - 1
        }

        /** Links what is appended from now on to [link], until [pop]. */
        public fun pushLink(link: LinkAnnotation): Int {
            open += Open(link, text.length, "", isStyle = false)
            return open.size - 1
        }

        /** Ends the last style, annotation or link pushed. */
        public fun pop() {
            check(open.isNotEmpty()) { "nothing to pop" }
            close(open.removeAt(open.lastIndex))
        }

        /** Ends what was pushed at [index] and everything pushed after it. */
        public fun pop(index: Int) {
            check(index < open.size) { "$index was not pushed: ${open.size} are open" }
            while (open.size > index) pop()
        }

        private fun close(item: Open) {
            @Suppress("UNCHECKED_CAST")
            if (item.isStyle) styles += Range(item.item as SpanStyle, item.start, text.length) else annotations += Range(item.item, item.start, text.length, item.tag)
        }

        /** The text and its ranges; what is still pushed ends at the end of the text. */
        public fun toAnnotatedString(): AnnotatedString {
            val closedStyles = ArrayList(styles)
            val closedAnnotations = ArrayList(annotations)
            for (item in open) {
                @Suppress("UNCHECKED_CAST")
                if (item.isStyle) closedStyles += Range(item.item as SpanStyle, item.start, text.length) else closedAnnotations += Range(item.item, item.start, text.length, item.tag)
            }
            return AnnotatedString(text.toString(), closedStyles, closedAnnotations)
        }
    }
}

/** Builds an [AnnotatedString] with [builder], as Compose's. */
public inline fun buildAnnotatedString(builder: AnnotatedString.Builder.() -> Unit): AnnotatedString =
    AnnotatedString.Builder().apply(builder).toAnnotatedString()

/** Appends what [block] appends, styled with [style]. */
public inline fun <R : Any> AnnotatedString.Builder.withStyle(style: SpanStyle, block: AnnotatedString.Builder.() -> R): R {
    val index = pushStyle(style)
    return try {
        block(this)
    } finally {
        pop(index)
    }
}

/** Appends what [block] appends, linked to [link]. */
public inline fun <R : Any> AnnotatedString.Builder.withLink(link: LinkAnnotation, block: AnnotatedString.Builder.() -> R): R {
    val index = pushLink(link)
    return try {
        block(this)
    } finally {
        pop(index)
    }
}

/** Appends what [block] appends, annotated with [annotation] tagged [tag]. */
public inline fun <R : Any> AnnotatedString.Builder.withAnnotation(tag: String, annotation: String, block: AnnotatedString.Builder.() -> R): R {
    val index = pushStringAnnotation(tag, annotation)
    return try {
        block(this)
    } finally {
        pop(index)
    }
}

/** [text] with no styles, as Compose's `AnnotatedString(text)`. */
public fun String.toAnnotatedString(): AnnotatedString = AnnotatedString(this)
