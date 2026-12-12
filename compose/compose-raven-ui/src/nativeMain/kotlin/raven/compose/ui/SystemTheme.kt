package raven.compose.ui

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rtheme_get_system_dark
import raven.cinterop.Rtheme_set_system_dark_callback

/** Whether the desktop is in dark or light mode, as Compose's; [Unknown] where it doesn't tell. */
public enum class SystemTheme { Light, Dark, Unknown }

/**
 * The desktop's [SystemTheme], as Compose's: Raven's `Rtheme_get_system_dark`, followed through
 * its callback, so a composable reading it recomposes when the user switches.
 */
public val LocalSystemTheme: ProvidableCompositionLocal<SystemTheme> = staticCompositionLocalOf { SystemTheme.Unknown }

/** The desktop's dark or light mode, as snapshot state: the host follows Raven's answer while it runs. */
internal object SystemThemeState {
    var current: SystemTheme by mutableStateOf(SystemTheme.Unknown)
        private set

    /** What Raven said, as Rtheme_get_system_dark answers (R_TRUE, R_FALSE or -1); the tests call it too. */
    fun update(dark: Int) {
        current = of(dark)
    }

    fun start() {
        update(Rtheme_get_system_dark())
        Rtheme_set_system_dark_callback(onChanged, null)
    }

    fun stop() {
        Rtheme_set_system_dark_callback(null, null)
    }

    fun of(dark: Int): SystemTheme = when (dark) {
        R_TRUE -> SystemTheme.Dark
        R_FALSE -> SystemTheme.Light
        else -> SystemTheme.Unknown
    }

    private val onChanged = staticCFunction { dark: Int, _: COpaquePointer? ->
        update(dark)
    }
}
