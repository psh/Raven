package raven.compose.ui.text.style

import androidx.compose.runtime.Immutable

/** A line drawn through or under text, as Compose's: [Underline], [LineThrough], or both. */
@Immutable
public class TextDecoration internal constructor(internal val mask: Int) {
    /** Both this decoration and [decoration]. */
    public operator fun plus(decoration: TextDecoration): TextDecoration = TextDecoration(mask or decoration.mask)

    /** Whether this has every line [other] has. */
    public operator fun contains(other: TextDecoration): Boolean = (mask or other.mask) == mask

    override fun equals(other: Any?): Boolean = other is TextDecoration && other.mask == mask

    override fun hashCode(): Int = mask

    override fun toString(): String = when (mask) {
        0 -> "TextDecoration.None"
        1 -> "TextDecoration.Underline"
        2 -> "TextDecoration.LineThrough"
        else -> "TextDecoration.combine([Underline, LineThrough])"
    }

    public companion object {
        public val None: TextDecoration = TextDecoration(0)
        public val Underline: TextDecoration = TextDecoration(1)
        public val LineThrough: TextDecoration = TextDecoration(2)

        /** Every decoration of [decorations]. */
        public fun combine(decorations: List<TextDecoration>): TextDecoration = TextDecoration(decorations.fold(0) { m, d -> m or d.mask })
    }
}

/**
 * What text past its lines or its width does, as Compose's: cut ([Clip], the default), cut with
 * "…" at the end ([Ellipsis]), or drawn past its bounds ([Visible]). Raven's label does them
 * (`Rlabel_set_overflow`); Compose's start and middle ellipses aren't offered.
 */
public enum class TextOverflow { Clip, Ellipsis, Visible }
