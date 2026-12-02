package raven.compose.ui.platform

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import raven.compose.ui.unit.LayoutDirection

/**
 * The direction the content is laid out in, as Compose's: each window's, from Raven (the language's
 * under `RavenLocale.layoutDirection = Auto`). Provided with another value, the widgets composed
 * inside are laid out in it.
 */
public val LocalLayoutDirection: ProvidableCompositionLocal<LayoutDirection> = staticCompositionLocalOf { LayoutDirection.Ltr }
