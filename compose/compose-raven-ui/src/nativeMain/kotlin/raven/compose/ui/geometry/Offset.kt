package raven.compose.ui.geometry

import androidx.compose.runtime.Immutable

/**
 * A point, or a move, in two dimensions, as Compose's `Offset`: [x] to the right and [y] down. As a
 * pointer event's position and scroll delta, it is in Raven logical units, the same as dp,
 * relative to the widget that receives the event.
 */
@Immutable
public data class Offset(val x: Float, val y: Float) {
    public operator fun plus(other: Offset): Offset = Offset(x + other.x, y + other.y)
    public operator fun minus(other: Offset): Offset = Offset(x - other.x, y - other.y)
    public operator fun unaryMinus(): Offset = Offset(-x, -y)
    public operator fun times(operand: Float): Offset = Offset(x * operand, y * operand)
    public operator fun div(operand: Float): Offset = Offset(x / operand, y / operand)

    public companion object {
        /** The origin, or no move. */
        public val Zero: Offset = Offset(0f, 0f)

        /** No offset, as Compose's. */
        public val Unspecified: Offset = Offset(Float.NaN, Float.NaN)
    }
}

/** Whether this is an offset, not [Offset.Unspecified]. */
public val Offset.isSpecified: Boolean get() = !x.isNaN() && !y.isNaN()

/** Whether this is [Offset.Unspecified]. */
public val Offset.isUnspecified: Boolean get() = !isSpecified

/** The offset [fraction] of the way from [start] to [stop]. */
public fun lerp(start: Offset, stop: Offset, fraction: Float): Offset =
    Offset(start.x + (stop.x - start.x) * fraction, start.y + (stop.y - start.y) * fraction)
