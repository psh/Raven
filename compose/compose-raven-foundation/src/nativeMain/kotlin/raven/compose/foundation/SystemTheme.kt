package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import raven.compose.ui.LocalSystemTheme
import raven.compose.ui.SystemTheme

/**
 * Whether the desktop is in dark mode, as Compose's: [LocalSystemTheme], which follows Raven's
 * `Rtheme_get_system_dark` as the user switches; false where the desktop doesn't tell.
 */
@Composable
@ReadOnlyComposable
public fun isSystemInDarkTheme(): Boolean = LocalSystemTheme.current == SystemTheme.Dark
