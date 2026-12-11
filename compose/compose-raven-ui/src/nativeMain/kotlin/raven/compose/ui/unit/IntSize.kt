package raven.compose.ui.unit

/** A size in whole pixels, as a part of an image is measured. */
public data class IntSize(public val width: Int, public val height: Int) {
    override fun toString(): String = "$width x $height"

    public companion object {
        public val Zero: IntSize = IntSize(0, 0)
    }
}

/** A position in whole pixels, from the top left, as a part of an image starts. */
public data class IntOffset(public val x: Int, public val y: Int) {
    override fun toString(): String = "($x, $y)"

    public companion object {
        public val Zero: IntOffset = IntOffset(0, 0)
    }
}

/** A rectangle in whole units, as Compose's `IntRect`: [left] and [top] included, [right] and [bottom] not. */
public data class IntRect(public val left: Int, public val top: Int, public val right: Int, public val bottom: Int) {
    public val width: Int get() = right - left
    public val height: Int get() = bottom - top
    public val size: IntSize get() = IntSize(width, height)
    public val topLeft: IntOffset get() = IntOffset(left, top)
}

/** Which way text and layouts run, as Compose's `LayoutDirection`. */
public enum class LayoutDirection { Ltr, Rtl }

/** This size as a [Size][raven.compose.ui.geometry.Size] of floats. */
public fun IntSize.toSize(): raven.compose.ui.geometry.Size = raven.compose.ui.geometry.Size(width.toFloat(), height.toFloat())
