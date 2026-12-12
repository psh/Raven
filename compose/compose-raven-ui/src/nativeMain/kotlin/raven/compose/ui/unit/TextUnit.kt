package raven.compose.ui.unit

/** What a [TextUnit] counts in, as Compose's. */
public enum class TextUnitType { Unspecified, Sp, Em }

/**
 * A text size, as Compose's: in sp (Raven logical units: 1.sp is one unit) or in em (times the
 * text size it inherits, resolved where it is used, spec section 6, Text). Raven scales every text
 * size by the accessibility text scale itself, so a size in sp is passed to it unchanged. The
 * value and its type are packed into one Long.
 */
public value class TextUnit internal constructor(internal val packed: Long) {
    /** The number, in [type]'s unit. */
    public val value: Float get() = Float.fromBits(packed.toInt())

    public val type: TextUnitType get() = when ((packed ushr 32).toInt()) {
        1 -> TextUnitType.Sp
        2 -> TextUnitType.Em
        else -> TextUnitType.Unspecified
    }

    public val isSp: Boolean get() = type == TextUnitType.Sp

    public val isEm: Boolean get() = type == TextUnitType.Em

    override fun toString(): String = when (type) {
        TextUnitType.Sp -> "$value.sp"
        TextUnitType.Em -> "$value.em"
        TextUnitType.Unspecified -> "TextUnit.Unspecified"
    }

    public companion object {
        /** No size: the theme's text size is used. */
        public val Unspecified: TextUnit = TextUnit(Float.NaN, TextUnitType.Unspecified)
    }
}

/** A size of [value] in [type]'s unit, as Compose's. */
public fun TextUnit(value: Float, type: TextUnitType): TextUnit {
    val kind = when (type) {
        TextUnitType.Unspecified -> 0L
        TextUnitType.Sp -> 1L
        TextUnitType.Em -> 2L
    }
    return TextUnit((kind shl 32) or (value.toRawBits().toLong() and 0xFFFFFFFFL))
}

public val TextUnit.isSpecified: Boolean get() = type != TextUnitType.Unspecified && !value.isNaN()

public val TextUnit.isUnspecified: Boolean get() = !isSpecified

/** This size, or [block]'s when it is unspecified. */
public inline fun TextUnit.takeOrElse(block: () -> TextUnit): TextUnit = if (isSpecified) this else block()

/** This size times [other]. */
public operator fun TextUnit.times(other: Float): TextUnit = TextUnit(value * other, type)

/** This size times [other]. */
public operator fun TextUnit.times(other: Int): TextUnit = TextUnit(value * other, type)

/** This size divided by [other]. */
public operator fun TextUnit.div(other: Float): TextUnit = TextUnit(value / other, type)

/** This size divided by [other]. */
public operator fun TextUnit.div(other: Int): TextUnit = TextUnit(value / other, type)

/** This size, negated. */
public operator fun TextUnit.unaryMinus(): TextUnit = TextUnit(-value, type)

/** The size [fraction] of the way from [start] to [stop], which must be in the same unit. */
public fun lerp(start: TextUnit, stop: TextUnit, fraction: Float): TextUnit {
    require(start.type == stop.type) { "lerp between $start and $stop: not in the same unit" }
    return TextUnit(start.value + (stop.value - start.value) * fraction, start.type)
}

public val Int.sp: TextUnit get() = TextUnit(toFloat(), TextUnitType.Sp)
public val Float.sp: TextUnit get() = TextUnit(this, TextUnitType.Sp)
public val Double.sp: TextUnit get() = TextUnit(toFloat(), TextUnitType.Sp)

public val Int.em: TextUnit get() = TextUnit(toFloat(), TextUnitType.Em)
public val Float.em: TextUnit get() = TextUnit(this, TextUnitType.Em)
public val Double.em: TextUnit get() = TextUnit(toFloat(), TextUnitType.Em)

/**
 * This size in sp: itself in sp, or in em times [base] (itself in sp, or the theme's text size
 * when unspecified, [themeSize]); 0 when unspecified, Raven's "the theme's size".
 */
public fun TextUnit.resolveSp(base: TextUnit, themeSize: () -> Float): Float = when (type) {
    TextUnitType.Sp -> value
    TextUnitType.Em -> value * (if (base.isSp) base.value else themeSize())
    TextUnitType.Unspecified -> 0f
}
