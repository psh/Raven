package raven.compose.ui.geometry

import androidx.compose.runtime.Immutable

/** A width and a height, as Compose's `Size`: a `DrawScope`'s is in Raven logical units, as dp. */
@Immutable
public data class Size(val width: Float, val height: Float) {
    /** The smaller of the two. */
    public val minDimension: Float get() = minOf(width, height)

    /** The point in the middle of a rectangle of this size at the origin. */
    public val center: Offset get() = Offset(width / 2, height / 2)

    public companion object {
        public val Zero: Size = Size(0f, 0f)

        /** No size, as Compose's. */
        public val Unspecified: Size = Size(Float.NaN, Float.NaN)
    }
}

/** Whether this is a size, not [Size.Unspecified]. */
public val Size.isSpecified: Boolean get() = !width.isNaN() && !height.isNaN()

/** Whether this is [Size.Unspecified]. */
public val Size.isUnspecified: Boolean get() = !isSpecified

/** The size [fraction] of the way from [start] to [stop]. */
public fun lerp(start: Size, stop: Size, fraction: Float): Size =
    Size(start.width + (stop.width - start.width) * fraction, start.height + (stop.height - start.height) * fraction)
