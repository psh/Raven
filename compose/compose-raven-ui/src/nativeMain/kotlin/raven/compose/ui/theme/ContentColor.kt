package raven.compose.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.runtime.staticCompositionLocalOf
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.graphics.Color

/**
 * The content colour: what text and icons are drawn in where they sit, as Compose's
 * `LocalContentColor` (spec section 6, Drawing and colour). Reading it gives the colour an ancestor
 * provided (a `CompositionLocalProvider`, a `Surface`'s or a button's content colour), else the
 * theme's text colour, so `LocalContentColor.current.copy(alpha = 0.6f)` works. Providing it
 * colours the `Text`s and `Icon`s below that have no colour of their own; where nothing is
 * provided, they follow Raven's text colour where they sit, with its hover, pressed and disabled
 * states, as before.
 */
public val LocalContentColor: ProvidableCompositionLocal<Color> =
    compositionLocalWithComputedDefaultOf { LocalRavenColors.currentValue.text }

/**
 * The content colour a Raven widget around already gives its descendants itself (a `Surface`'s
 * or a button's, through its text colour role), so `Text` and `Icon` leave it to Raven, which keeps
 * its states and the disabled fade. Unspecified where none does.
 */
@InternalComposeRavenApi
public val LocalNativeContentColor: ProvidableCompositionLocal<Color> = staticCompositionLocalOf { Color.Unspecified }

/**
 * The colour a `Text` or an `Icon` with none of its own should be given here: the provided
 * content colour, or [Color.Unspecified] where Raven gives it already (nothing provided, the
 * theme's text colour, or a widget's own content colour).
 */
@InternalComposeRavenApi
@Composable
@ReadOnlyComposable
public fun providedContentColor(): Color {
    val color = LocalContentColor.current
    return if (color == LocalRavenColors.current.text || color == LocalNativeContentColor.current) Color.Unspecified else color
}
