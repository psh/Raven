package raven.compose.ui.text

import androidx.compose.runtime.Immutable

/**
 * A range of text, as Compose's: from [start] to [end] in UTF-16 chars, as Kotlin counts them; the
 * caret where they are equal. [start] can be after [end], for a selection made backwards.
 */
@Immutable
public class TextRange(public val start: Int, public val end: Int) {
    public constructor(index: Int) : this(index, index)

    public val min: Int get() = minOf(start, end)
    public val max: Int get() = maxOf(start, end)
    public val collapsed: Boolean get() = start == end
    public val reversed: Boolean get() = start > end
    public val length: Int get() = max - min

    /** Whether [offset] is in the range. */
    public operator fun contains(offset: Int): Boolean = offset in min until max

    override fun equals(other: Any?): Boolean = other is TextRange && start == other.start && end == other.end

    override fun hashCode(): Int = start * 31 + end

    override fun toString(): String = "TextRange($start, $end)"

    public companion object {
        public val Zero: TextRange = TextRange(0)
    }
}

/** This range kept within 0 to [maximum], as Compose's. */
public fun TextRange.coerceIn(minimum: Int, maximum: Int): TextRange =
    TextRange(start.coerceIn(minimum, maximum), end.coerceIn(minimum, maximum))

/** The part of [text] [range] covers. */
public fun CharSequence.substring(range: TextRange): String = subSequence(range.min, range.max).toString()
