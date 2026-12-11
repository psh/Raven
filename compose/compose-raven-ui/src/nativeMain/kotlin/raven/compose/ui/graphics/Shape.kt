package raven.compose.ui.graphics

import androidx.compose.runtime.Immutable
import raven.compose.ui.geometry.Size
import raven.compose.ui.unit.Density
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

/**
 * The outline of a widget that draws a surface. Raven draws rectangles with rounded corners, so
 * every shape is one: a [RoundedCornerShape], or [RectangleShape] with none.
 */
public sealed class Shape

/** Square corners. */
public data object RectangleShape : Shape()

/**
 * How large a corner is, as Compose's: a length, or a percentage of the shorter side of the
 * shape, which Raven resolves at the size the shape is drawn at (spec section 6, Drawing and colour).
 */
@Immutable
public sealed interface CornerSize {
    /** The radius for a shape of [shapeSize], in its units. */
    public fun toPx(shapeSize: Size, density: Density): Float
}

@Immutable
private data class DpCornerSize(val size: Dp) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = size.value
    override fun toString(): String = "$size"
}

@Immutable
private data class PercentCornerSize(val percent: Float) : CornerSize {
    init {
        require(percent in 0f..100f) { "a corner's percentage is between 0 and 100, not $percent" }
    }

    override fun toPx(shapeSize: Size, density: Density): Float = minOf(shapeSize.width, shapeSize.height) * percent / 100f
    override fun toString(): String = "${percent.toInt()}%"
}

/** A corner [size] long. */
public fun CornerSize(size: Dp): CornerSize = DpCornerSize(size)

/** A corner [size] units long: compose-raven's units are dp, as Raven lays out in them. */
public fun CornerSize(size: Float): CornerSize = DpCornerSize(Dp(size))

/** A corner [percent] of the shape's shorter side. */
public fun CornerSize(percent: Int): CornerSize = PercentCornerSize(percent.toFloat())

/** No rounding. */
public val ZeroCornerSize: CornerSize = CornerSize(0.dp)

/**
 * Corners rounded by a [CornerSize] each, as Compose's: a length, or a percentage of the shorter
 * side. `Start` and `End` are left and right. Raven clamps a radius to half the shorter side.
 */
@Immutable
public data class RoundedCornerShape(
    public val topStart: CornerSize,
    public val topEnd: CornerSize,
    public val bottomEnd: CornerSize,
    public val bottomStart: CornerSize,
) : Shape() {
    /** Every corner rounded by [corner]. */
    public constructor(corner: CornerSize) : this(corner, corner, corner, corner)

    /** Whether a corner is a percentage under half: one Raven must be told again when the size changes. */
    internal val percentUnderHalf: Boolean
        get() = listOf(topStart, topEnd, bottomEnd, bottomStart).any { it is PercentCornerSize && it.percent < 50f }

    /**
     * The four radii, left to right as Raven's are, for a shape of [width] by [height]. A
     * percentage of half or more is Raven's largest radius, which it clamps to a circle's end.
     */
    internal fun radii(width: Float, height: Float): FloatArray = floatArrayOf(
        radius(topStart, width, height), radius(topEnd, width, height), radius(bottomEnd, width, height), radius(bottomStart, width, height),
    )

    private fun radius(corner: CornerSize, width: Float, height: Float): Float = when (corner) {
        is DpCornerSize -> corner.size.value
        is PercentCornerSize -> if (corner.percent >= 50f) LARGEST_RADIUS else minOf(width, height) * corner.percent / 100f
    }

    private companion object {
        const val LARGEST_RADIUS = 100_000f
    }
}

/** Every corner rounded by [size]. */
public fun RoundedCornerShape(size: Dp): RoundedCornerShape = RoundedCornerShape(CornerSize(size))

/** Every corner rounded by [size] units. */
public fun RoundedCornerShape(size: Float): RoundedCornerShape = RoundedCornerShape(CornerSize(size))

/** Every corner rounded by [percent] of the shorter side: 50 is a pill or a circle. */
public fun RoundedCornerShape(percent: Int): RoundedCornerShape = RoundedCornerShape(CornerSize(percent))

/** Each corner rounded by its own length. */
public fun RoundedCornerShape(topStart: Dp = 0.dp, topEnd: Dp = 0.dp, bottomEnd: Dp = 0.dp, bottomStart: Dp = 0.dp): RoundedCornerShape =
    RoundedCornerShape(CornerSize(topStart), CornerSize(topEnd), CornerSize(bottomEnd), CornerSize(bottomStart))

/** Each corner rounded by its own percentage of the shorter side. */
public fun RoundedCornerShape(
    topStartPercent: Int = 0,
    topEndPercent: Int = 0,
    bottomEndPercent: Int = 0,
    bottomStartPercent: Int = 0,
): RoundedCornerShape = RoundedCornerShape(CornerSize(topStartPercent), CornerSize(topEndPercent), CornerSize(bottomEndPercent), CornerSize(bottomStartPercent))

/** Round ends, as Compose's: every corner half the shorter side. */
public val CircleShape: RoundedCornerShape = RoundedCornerShape(50)

/**
 * The radii of this shape (left to right) at [width] by [height], for the composables that draw
 * a shape: [RectangleShape]'s are zero.
 */
@raven.compose.ui.InternalComposeRavenApi
public fun Shape.radiiAt(width: Float, height: Float): FloatArray = when (this) {
    RectangleShape -> FloatArray(4)
    is RoundedCornerShape -> radii(width, height)
}

/** Whether [Shape.radiiAt] changes with the size, so the radii are given again as it changes. */
@raven.compose.ui.InternalComposeRavenApi
public val Shape.followsSize: Boolean get() = this is RoundedCornerShape && percentUnderHalf
