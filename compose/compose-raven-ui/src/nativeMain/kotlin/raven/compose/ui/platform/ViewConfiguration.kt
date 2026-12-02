package raven.compose.ui.platform

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The timings and distances the gestures go by, as Compose's `ViewConfiguration`. Times are in
 * milliseconds, distances in logical units (dp), the units of a pointer's position.
 */
public interface ViewConfiguration {
    /** How long a press is held before it is a long press. */
    public val longPressTimeoutMillis: Long

    /** How soon a second tap has to follow the first to make a double tap: Raven's double-click time. */
    public val doubleTapTimeoutMillis: Long

    /** How soon is too soon for a second tap to make a double tap. */
    public val doubleTapMinTimeMillis: Long

    /** How far the pointer moves before a press becomes a drag. */
    public val touchSlop: Float

    public companion object {
        /** compose-raven's: a long press of 400 ms, Raven's double-click time of 400 ms, a slop of 8 dp. */
        public val Default: ViewConfiguration = RavenViewConfiguration
    }
}

private object RavenViewConfiguration : ViewConfiguration {
    override val longPressTimeoutMillis: Long = 400
    // RVN_DOUBLE_CLICK_TIME in Raven's window.c, which counts the clicks of a double click.
    override val doubleTapTimeoutMillis: Long = 400
    override val doubleTapMinTimeMillis: Long = 40
    override val touchSlop: Float = 8f

    override fun toString(): String = "ViewConfiguration.Default"
}

/**
 * The [ViewConfiguration] of the content: [ViewConfiguration.Default]. A gesture inside
 * `pointerInput` reads its scope's `viewConfiguration`, which is always the default, since a
 * Modifier chain isn't composed.
 */
public val LocalViewConfiguration: ProvidableCompositionLocal<ViewConfiguration> = staticCompositionLocalOf { ViewConfiguration.Default }
