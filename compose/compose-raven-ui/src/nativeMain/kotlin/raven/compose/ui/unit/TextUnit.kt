package raven.compose.ui.unit

/**
 * A text size in Raven logical units: 1.sp is one unit. Raven scales every text size by the
 * accessibility text scale itself, so a size is passed to it unchanged.
 */
public value class TextUnit(public val value: Float) {
    override fun toString(): String = if (isSpecified) "$value.sp" else "TextUnit.Unspecified"

    public companion object {
        /** No size: the theme's text size is used. */
        public val Unspecified: TextUnit = TextUnit(Float.NaN)
    }
}

public val TextUnit.isSpecified: Boolean get() = !value.isNaN()

/** This size times [other]. */
public operator fun TextUnit.times(other: Float): TextUnit = TextUnit(value * other)

/** This size times [other]. */
public operator fun TextUnit.times(other: Int): TextUnit = TextUnit(value * other)

/** This size divided by [other]. */
public operator fun TextUnit.div(other: Float): TextUnit = TextUnit(value / other)

/** This size divided by [other]. */
public operator fun TextUnit.div(other: Int): TextUnit = TextUnit(value / other)

/** This size, negated. */
public operator fun TextUnit.unaryMinus(): TextUnit = TextUnit(-value)

/** The size [fraction] of the way from [start] to [stop]. */
public fun lerp(start: TextUnit, stop: TextUnit, fraction: Float): TextUnit = TextUnit(start.value + (stop.value - start.value) * fraction)

public val Int.sp: TextUnit get() = TextUnit(toFloat())
public val Float.sp: TextUnit get() = TextUnit(this)
public val Double.sp: TextUnit get() = TextUnit(toFloat())
