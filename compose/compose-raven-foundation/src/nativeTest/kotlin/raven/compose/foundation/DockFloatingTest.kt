@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import raven.cinterop.R_INVALID_ID
import raven.cinterop.Rid
import raven.cinterop.Rdock_area_get_panel_window
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_get_count
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyEventType
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.IntOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Dock panels floated and docked: in windows of their own, or cards in the window. */
class DockFloatingTest {
    private lateinit var state: DockAreaState
    private val keys = mutableListOf<Key>()

    private fun RavenTestScope.showDock(mode: DockFloatMode = DockFloatMode.Window) {
        state = DockAreaState()
        setApplicationContent {
            Window(onCloseRequest = {}, title = "Home", onKeyEvent = { if (it.type == KeyEventType.KeyDown) keys += it.key; false }) {
                DockArea(state, Modifier.testTag("dock").fillMaxSize(), floatMode = mode) {
                    Panel("editor", "Editor") { Text("The editor") }
                    Panel("tools", "Tools", Dock.Right(0.3f)) {
                        var clicks by rememberSaveable { mutableStateOf(0) }
                        Button({ clicks++ }, Modifier.testTag("count")) { Text("Clicked $clicks") }
                    }
                }
            }
        }
    }

    private fun RavenTestScope.panelWindow(): Rid {
        val panel = Rwidget_get_parent(onNodeWithTag("count").fetchWidget())
        return Rdock_area_get_panel_window(onNodeWithTag("dock").fetchWidget(), panel)
    }

    @Test
    fun aPanelFloatsAndDocksThroughTheState() = runRavenTest {
        showDock()
        onNodeWithTag("count").performClick()
        onNodeWithText("Clicked 1").assertExists()
        assertFalse(state.isFloating("tools"))
        assertTrue(state.floatPanel("tools", IntOffset(200, 200)))
        waitForIdle()
        assertTrue(state.isFloating("tools"))
        assertEquals(2, Rwindow_get_count(), "a window of its own")
        assertEquals(1, windowCount(), "which is no Window of the app")
        // The content kept its state through the move, and the floating window is found by the panel's title.
        onWindow("Tools").onNodeWithText("Clicked 1").assertExists()
        onWindow("Tools").onNodeWithText("The editor").assertDoesNotExist()
        onWindow("Home").onNodeWithText("Clicked 1").assertDoesNotExist()
        onNodeWithTag("count").performClick()
        onNodeWithText("Clicked 2").assertExists()
        state.dockPanel("tools")
        waitForIdle()
        assertFalse(state.isFloating("tools"))
        assertEquals(1, Rwindow_get_count())
        onWindow("Home").onNodeWithText("Clicked 2").assertExists()
    }

    @Test
    fun aKeyNothingConsumesInAFloatingWindowReachesItsHomeWindow() = runRavenTest {
        showDock()
        state.floatPanel("tools", IntOffset(200, 200))
        waitForIdle()
        onWindow("Tools").pressKey(Key.F5)
        assertEquals(listOf(Key.F5), keys)
    }

    @Test
    fun closingTheFloatingWindowDocksThePanel() = runRavenTest {
        showDock()
        state.floatPanel("tools", IntOffset(200, 200))
        waitForIdle()
        onWindow("Tools").performClose()
        assertFalse(state.isFloating("tools"))
        assertEquals(1, Rwindow_get_count())
        onNodeWithText("Clicked 0").assertExists()
    }

    @Test
    fun inWindowAPanelFloatsAsACard() = runRavenTest {
        showDock(DockFloatMode.InWindow)
        val home = Rwidget_get_window(onNodeWithTag("dock").fetchWidget())
        assertTrue(state.floatPanel("tools"))
        waitForIdle()
        assertTrue(state.isFloating("tools"))
        assertEquals(1, Rwindow_get_count(), "no window of its own")
        assertNotEquals(R_INVALID_ID, panelWindow())
        assertEquals(home, Rwidget_get_window(onNodeWithTag("count").fetchWidget()))
        state.dockPanel("tools")
        waitForIdle()
        assertFalse(state.isFloating("tools"))
    }
}
