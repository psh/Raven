package raven.compose.ui

import androidx.compose.runtime.SideEffect
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import kotlin.test.Test
import kotlin.test.assertEquals

/** LocalSystemTheme following what Raven says of the desktop's dark mode. */
class SystemThemeTest {
    @Test
    fun aWindowsCompositionFollowsTheSystemTheme() {
        val seen = mutableListOf<SystemTheme>()
        withHost({
            Window(onCloseRequest = {}) {
                val theme = LocalSystemTheme.current
                SideEffect { seen += theme }
            }
        }) {
            // headless: the null platform doesn't tell
            assertEquals(SystemTheme.Unknown, seen.last())
            SystemThemeState.update(R_TRUE)
            runUntilIdle()
            assertEquals(SystemTheme.Dark, seen.last())
            SystemThemeState.update(R_FALSE)
            runUntilIdle()
            assertEquals(SystemTheme.Light, seen.last())
            SystemThemeState.update(-1)
            runUntilIdle()
            assertEquals(SystemTheme.Unknown, seen.last())
        }
    }
}
