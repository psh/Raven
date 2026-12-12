package raven.compose.foundation

import raven.compose.ui.graphics.ravenColor
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.Dp
import raven.cinterop.Rtheme_get_color
import raven.cinterop.Rseparator_set_thickness
import androidx.compose.runtime.Composable
import raven.cinterop.ROrientation
import raven.cinterop.R_COLOR_ACCENT
import raven.cinterop.R_COLOR_SEPARATOR
import raven.cinterop.R_COLOR_TRACK
import raven.cinterop.R_HORIZONTAL
import raven.cinterop.R_VERTICAL
import raven.cinterop.R_WIDGET_PROGRESSBAR
import raven.cinterop.R_WIDGET_SEPARATOR
import raven.cinterop.Rprogress_bar_set_value
import raven.cinterop.Rseparator_set_orientation
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.graphics.Color

private val HorizontalDividerWidget = WidgetDescriptor("HorizontalDivider", R_WIDGET_SEPARATOR)
private val VerticalDividerWidget = WidgetDescriptor("VerticalDivider", R_WIDGET_SEPARATOR)
private val ProgressWidget = WidgetDescriptor("LinearProgressIndicator", R_WIDGET_PROGRESSBAR)

private val Orientation = Property<ROrientation> { widget, orientation -> Rseparator_set_orientation(widget, orientation) }
// Dp.Hairline (0) is Raven's own line, one unit: Raven has no line one pixel thin.
private val Thickness = Property<Dp> { widget, thickness -> Rseparator_set_thickness(widget, if (thickness.value > 0f) thickness.value else 1f) }

/** What a divider is by default, as Compose's. */
public object DividerDefaults {
    /** One unit: Raven's separator. */
    public val Thickness: Dp = 1.dp

    /**
     * The theme's separator colour, as it is now. A divider given [Color.Unspecified], its default,
     * follows the theme as it changes; one given this keeps the colour read.
     */
    public val color: Color
        @Composable get() = ravenColor { r, g, b, a -> Rtheme_get_color(R_COLOR_SEPARATOR, r, g, b, a) }
}
private val Progress = Property<Float> { widget, progress -> Rprogress_bar_set_value(widget, progress) }

/**
 * A horizontal line across the parent's width, [thickness] high, in [color]; [Color.Unspecified]
 * is the theme's. `Dp.Hairline` is Raven's one-unit line.
 */
@Composable
public fun HorizontalDivider(modifier: Modifier = Modifier, thickness: Dp = DividerDefaults.Thickness, color: Color = Color.Unspecified) {
    require(thickness.value >= 0f) { "a divider's thickness can't be negative, not $thickness" }
    val roleColors = roleColors(R_COLOR_SEPARATOR to color)
    RavenWidget(HorizontalDividerWidget, modifier.fillMaxWidth(), {
        bind(R_HORIZONTAL, Orientation)
        bind(thickness, Thickness)
        bind(roleColors, WidgetColors)
    })
}

/**
 * A vertical line down the parent's height, [thickness] wide, in [color]; [Color.Unspecified] is
 * the theme's. `Dp.Hairline` is Raven's one-unit line.
 */
@Composable
public fun VerticalDivider(modifier: Modifier = Modifier, thickness: Dp = DividerDefaults.Thickness, color: Color = Color.Unspecified) {
    require(thickness.value >= 0f) { "a divider's thickness can't be negative, not $thickness" }
    val roleColors = roleColors(R_COLOR_SEPARATOR to color)
    RavenWidget(VerticalDividerWidget, modifier.fillMaxHeight(), {
        bind(R_VERTICAL, Orientation)
        bind(thickness, Thickness)
        bind(roleColors, WidgetColors)
    })
}

/**
 * A bar filled to [progress], from 0 to 1, in [color] over [trackColor]; [Color.Unspecified] is
 * the theme's.
 */
@Composable
public fun LinearProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
) {
    val roleColors = roleColors(R_COLOR_ACCENT to color, R_COLOR_TRACK to trackColor)
    RavenWidget(ProgressWidget, modifier, {
        bind(progress.coerceIn(0f, 1f), Progress)
        bind(roleColors, WidgetColors)
    })
}
