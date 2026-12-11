package raven.compose.ui.unit

import androidx.compose.runtime.Immutable

/**
 * How many pixels a dp is on a screen: [density], with the conversions in its scope, as Compose's
 * `Density`. Raven lays out in dp and draws in pixels, so a viewport's size and a pointer position
 * over it are converted with `with(LocalDensity.current) { 10.dp.toPx() }`. [fontScale] is 1 in
 * compose-raven's own densities, as Raven scales text by the accessibility text scale itself.
 */
@Immutable
public interface Density {
    /** Pixels per dp: the window's scale, the monitor's times Raven's interface scale. */
    public val density: Float

    /** How much larger text is than its size says: 1 unless given. */
    public val fontScale: Float get() = 1f

    /** This length in pixels. */
    public fun Dp.toPx(): Float = value * density

    /** This many pixels as a length. */
    public fun Int.toDp(): Dp = Dp(this / density)

    /** This many pixels as a length. */
    public fun Float.toDp(): Dp = Dp(this / density)
}

/** A [Density] of [density] pixels per dp, and text [fontScale] times larger, as Compose's. */
public fun Density(density: Float, fontScale: Float = 1f): Density = DensityImpl(density, fontScale)

private data class DensityImpl(override val density: Float, override val fontScale: Float) : Density {
    init {
        require(density > 0f) { "density must be positive, not $density" }
    }
}
