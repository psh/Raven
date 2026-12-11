package raven.compose.ui.geometry

import androidx.compose.runtime.Immutable

/** A corner's radius along [x] and [y], as Compose's. A value: nothing draws one yet. */
@Immutable
public data class CornerRadius(val x: Float, val y: Float = x) {
    public companion object {
        public val Zero: CornerRadius = CornerRadius(0f, 0f)
    }
}

/**
 * A rectangle with rounded corners, as Compose's: its bounds and a radius per corner. A value:
 * nothing draws one yet (spec section 6, Drawing and colour).
 */
@Immutable
public data class RoundRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val topLeftCornerRadius: CornerRadius = CornerRadius.Zero,
    val topRightCornerRadius: CornerRadius = CornerRadius.Zero,
    val bottomRightCornerRadius: CornerRadius = CornerRadius.Zero,
    val bottomLeftCornerRadius: CornerRadius = CornerRadius.Zero,
) {
    /** Every corner rounded by [cornerRadius]. */
    public constructor(rect: Rect, cornerRadius: CornerRadius = CornerRadius.Zero) :
        this(rect.left, rect.top, rect.right, rect.bottom, cornerRadius, cornerRadius, cornerRadius, cornerRadius)

    public val width: Float get() = right - left
    public val height: Float get() = bottom - top

    public companion object {
        public val Zero: RoundRect = RoundRect(0f, 0f, 0f, 0f)
    }
}

/** A rectangle from [left] to [right] and [top] to [bottom] with every corner rounded by [cornerRadius], as Compose's. */
public fun RoundRect(left: Float, top: Float, right: Float, bottom: Float, cornerRadius: CornerRadius): RoundRect =
    RoundRect(left, top, right, bottom, cornerRadius, cornerRadius, cornerRadius, cornerRadius)

/** A rectangle with every corner rounded by [radiusX] across and [radiusY] down, as Compose's. */
public fun RoundRect(left: Float, top: Float, right: Float, bottom: Float, radiusX: Float, radiusY: Float): RoundRect =
    RoundRect(left, top, right, bottom, CornerRadius(radiusX, radiusY))
