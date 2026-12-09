package raven.compose.mcp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.platform.AccessibilityColorFilter
import raven.compose.ui.platform.AccessibilitySettings
import raven.compose.ui.platform.LocalAccessibilitySettings
import raven.compose.ui.platform.setAccessibilityColorFilter
import raven.compose.ui.semantics.Role
import raven.compose.ui.semantics.ToggleableState
import raven.compose.ui.semantics.semantics
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.mcp.McpAccessible
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * `semantics { onClick; toggleableState }` and the colour filter (0422), read as a screen reader
 * reads them, through Raven's UI driver (`McpAccessible`).
 */
class AccessibilitySemanticsTest {
    private val checkable = 1u shl 4
    private val checked = 1u shl 3
    private val invokable = 1u shl 14

    private fun RavenTestScope.accessible(tag: String): McpAccessible = McpAccessible.of(onNodeWithTag(tag).fetchWidget().toULong())!!

    @Test
    fun aCustomToggleTellsItsStateAndCanBePressed() = runRavenTest {
        var on by mutableStateOf<ToggleableState?>(ToggleableState.On)
        var pressable by mutableStateOf(true)
        setContent {
            Box(
                Modifier.size(40.dp).testTag("toggle").semantics {
                    role = Role.Switch
                    contentDescription = "Wi-Fi"
                    toggleableState = on
                    if (pressable) onClick { true }
                },
            )
        }
        assertTrue(accessible("toggle").has(checkable))
        assertTrue(accessible("toggle").has(checked))
        assertTrue(accessible("toggle").has(invokable), "a screen reader can press it")
        on = ToggleableState.Off
        waitForIdle()
        assertTrue(accessible("toggle").has(checkable))
        assertFalse(accessible("toggle").has(checked))
        pressable = false
        waitForIdle()
        assertFalse(accessible("toggle").has(invokable), "the press goes with the action")
        on = null
        waitForIdle()
        assertFalse(accessible("toggle").has(checked))
    }

    @Test
    fun theColorFilterIsSetAndRead() = runRavenTest {
        var settings: AccessibilitySettings? = null
        setContent { settings = LocalAccessibilitySettings.current }
        assertEquals(AccessibilityColorFilter.None, settings!!.colorFilter)
        setAccessibilityColorFilter(AccessibilityColorFilter.Deuteranopia)
        waitForIdle()
        assertEquals(AccessibilityColorFilter.Deuteranopia, settings!!.colorFilter)
        setAccessibilityColorFilter(AccessibilityColorFilter.None)
        waitForIdle()
        assertEquals(AccessibilityColorFilter.None, settings!!.colorFilter)
    }

    @Test
    fun theColorFilterIsOnlyForRavensUiThread() {
        assertFailsWith<IllegalStateException> { setAccessibilityColorFilter(AccessibilityColorFilter.Grayscale) }
    }
}
