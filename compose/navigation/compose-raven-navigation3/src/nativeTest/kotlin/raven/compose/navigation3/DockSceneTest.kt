package raven.compose.navigation3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_MOUSE_MIDDLE
import raven.cinterop.R_MOUSE_X1
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_has_dialog
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.Button
import raven.compose.foundation.Surface
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.AppearTransition
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag

@Serializable
private data class Doc(val name: String) : NavKey

private val dockConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) { subclass(Doc::class) }
    }
}

/** Docked entries as the panels of one DockArea: DockSceneStrategy. */
class DockSceneTest {
    private lateinit var backStack: NavBackStack<NavKey>

    private fun RavenTestScope.showDocs() = setContent {
        backStack = rememberNavBackStack(dockConfig, Doc("a"))
        NavDisplay(
            backStack = backStack,
            sceneStrategy = DockSceneStrategy<NavKey>() then SinglePaneSceneStrategy(),
            entryProvider = entryProvider {
                entry<Doc>(metadata = DockSceneStrategy.dockPanel()) { key -> Box(Modifier.fillMaxSize().testTag(key.name)) { Text("doc ${key.name}") } }
            },
        )
    }

    /** The panel showing [tag]'s content. */
    private fun RavenTestScope.panel(tag: String): Rid = Rwidget_get_parent(onNodeWithTag(tag).fetchWidget())

    private fun RavenTestScope.clickFirstTab(over: String, button: UInt) {
        val panel = panel(over)
        val rect = widgetRect(panel)
        val window = Rwidget_get_window(panel)
        Rwindow_inject_mouse_move(window, rect.x + 14f, rect.y - 8f)
        Rwindow_inject_mouse_button(window, button, R_TRUE)
        Rwindow_inject_mouse_button(window, button, R_FALSE)
        waitForIdle()
    }

    @Test
    fun entriesArePanelsTheTopmostShown() = runRavenTest {
        showDocs()
        backStack.add(Doc("b"))
        backStack.add(Doc("c"))
        waitForIdle()
        onNodeWithText("doc a").assertExists()
        onNodeWithText("doc b").assertExists()
        onNodeWithText("doc c").assertIsDisplayed()
        // Back: the panel below is shown, the top one gone.
        backStack.removeLastOrNull()
        waitForIdle()
        onNodeWithText("doc c").assertDoesNotExist()
        onNodeWithText("doc b").assertIsDisplayed()
    }

    @Test
    fun aTabPickedMovesItsKeyToTheTop() = runRavenTest {
        showDocs()
        backStack.add(Doc("b"))
        waitForIdle()
        // a's tab is the first: the user picks it.
        clickFirstTab("b", R_MOUSE_LEFT)
        assertEquals(listOf<NavKey>(Doc("b"), Doc("a")), backStack.toList())
        onNodeWithText("doc a").assertIsDisplayed()
    }

    @Test
    fun aPanelClosedLeavesTheStack() = runRavenTest {
        showDocs()
        backStack.add(Doc("b"))
        waitForIdle()
        clickFirstTab("b", R_MOUSE_MIDDLE)
        assertEquals(listOf<NavKey>(Doc("b")), backStack.toList())
        onNodeWithText("doc a").assertDoesNotExist()
    }
}
