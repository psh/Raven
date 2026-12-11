package raven.compose.ui.unit

/** A length in Raven logical units: 1.dp is one unit, passed to Raven unchanged. */
public value class Dp(public val value: Float) : Comparable<Dp> {
    public operator fun plus(other: Dp): Dp = Dp(value + other.value)
    public operator fun minus(other: Dp): Dp = Dp(value - other.value)
    public operator fun unaryMinus(): Dp = Dp(-value)
    public operator fun times(other: Float): Dp = Dp(value * other)
    public operator fun div(other: Float): Dp = Dp(value / other)

    override fun compareTo(other: Dp): Int = value.compareTo(other.value)

    override fun toString(): String = if (isSpecified) "$value.dp" else "Dp.Unspecified"

    public companion object {
        /** No length: the constraint or setting is left as it is. */
        public val Unspecified: Dp = Dp(Float.NaN)

        /** No bound: `BoxWithConstraints`' size before its first layout, as Compose's. */
        public val Infinity: Dp = Dp(Float.POSITIVE_INFINITY)

        /** The thinnest line there is, as Compose's: 0, which Raven draws one pixel wide. */
        public val Hairline: Dp = Dp(0f)
    }
}

/** This length, no less than [minimumValue] and no more than [maximumValue]. */
public fun Dp.coerceIn(minimumValue: Dp, maximumValue: Dp): Dp = Dp(value.coerceIn(minimumValue.value, maximumValue.value))

/** This length, no less than [minimumValue]. */
public fun Dp.coerceAtLeast(minimumValue: Dp): Dp = Dp(value.coerceAtLeast(minimumValue.value))

/** This length, no more than [maximumValue]. */
public fun Dp.coerceAtMost(maximumValue: Dp): Dp = Dp(value.coerceAtMost(maximumValue.value))

/** The longer of [a] and [b]. */
public fun max(a: Dp, b: Dp): Dp = Dp(maxOf(a.value, b.value))

/** The shorter of [a] and [b]. */
public fun min(a: Dp, b: Dp): Dp = Dp(minOf(a.value, b.value))

/** The length [fraction] of the way from [start] to [stop]. */
public fun lerp(start: Dp, stop: Dp, fraction: Float): Dp = Dp(start.value + (stop.value - start.value) * fraction)

public val Dp.isSpecified: Boolean get() = !value.isNaN()

public val Int.dp: Dp get() = Dp(toFloat())
public val Float.dp: Dp get() = Dp(this)
public val Double.dp: Dp get() = Dp(toFloat())
