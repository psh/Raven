@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.theme.LocalContentColor
import raven.compose.ui.theme.LocalNativeContentColor

/**
 * Provides [color] to [content] as the content colour a Raven widget around gives natively (a
 * `Surface`'s or a button's), so `LocalContentColor` reads it while `Text` and `Icon` leave it to
 * Raven. Unspecified keeps what is around; the providers are there either way, so a colour coming
 * or going keeps the content's state.
 */
@Composable
internal fun ProvideNativeContentColor(color: Color, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalContentColor provides if (color.isSpecified) color else LocalContentColor.current,
        LocalNativeContentColor provides if (color.isSpecified) color else LocalNativeContentColor.current,
        content = content,
    )
}
