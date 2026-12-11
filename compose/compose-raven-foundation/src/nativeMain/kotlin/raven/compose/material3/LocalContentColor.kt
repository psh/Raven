package raven.compose.material3

import androidx.compose.runtime.ProvidableCompositionLocal
import raven.compose.ui.graphics.Color

/** Compose's `LocalContentColor` where Material's code imports it: compose-raven's own, [raven.compose.ui.theme.LocalContentColor]. */
public val LocalContentColor: ProvidableCompositionLocal<Color> get() = raven.compose.ui.theme.LocalContentColor
