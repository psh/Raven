package raven.compose.ui.geometry

import androidx.compose.runtime.Immutable

/** A rectangle by its edges, as Compose's `Rect`, in the units of what gives or takes it. */
@Immutable
public data class Rect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    /** At [offset], of [size]. */
    public constructor(offset: Offset, size: Size) : this(offset.x, offset.y, offset.x + size.width, offset.y + size.height)

    public val width: Float get() = right - left
    public val height: Float get() = bottom - top
    public val size: Size get() = Size(width, height)
    public val topLeft: Offset get() = Offset(left, top)

    /** Whether it has no area. */
    public val isEmpty: Boolean get() = left >= right || top >= bottom

    public operator fun contains(offset: Offset): Boolean = offset.x >= left && offset.x < right && offset.y >= top && offset.y < bottom

    public companion object {
        public val Zero: Rect = Rect(0f, 0f, 0f, 0f)
    }
}
