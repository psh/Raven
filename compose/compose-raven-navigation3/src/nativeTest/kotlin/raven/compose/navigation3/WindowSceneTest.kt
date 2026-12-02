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
import raven.cinterop.R_MOUSE_X1
import raven.cinterop.R_TRUE
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_has_dialog
import raven.cinterop.Rwindow_inject_mouse_button
import raven.compose.foundation.Button
import raven.compose.foundation.Surface
import raven.compose.foundation.Text
import raven.compose.ui.AppearTransition
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag

@Serializable
private data object Main : NavKey

@Serializable
private data class Inspector(val id: Int) : NavKey

private val windowConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Main::class)
            subclass(Inspector::class)
        }
    }
}

/** Entries in windows of their own: WindowSceneStrategy. */
class WindowSceneTest {
    private lateinit var backStack: NavBackStack<NavKey>

    private fun RavenTestScope.showApp() = setApplicationContent {
        Window(onCloseRequest = {}, title = "Main") {
            backStack = rememberNavBackStack(windowConfig, Main)
            NavDisplay(
                backStack = backStack,
                sceneStrategy = WindowSceneStrategy<NavKey>() then SinglePaneSceneStrategy(),
                entryProvider = entryProvider {
                    entry<Main> { Text("main") }
                    entry<Inspector>(metadata = WindowSceneStrategy.window("Inspector") ) { key -> Text("inspector ${key.id}") }
                },
            )
        }
    }

    @Test
    fun anEntryOpensInAWindowAndClosesWithIt() = runRavenTest {
        showApp()
        backStack.add(Inspector(1))
        waitForIdle()
        assertWindowCount(2)
        onWindow("Inspector").onNodeWithText("inspector 1").assertExists()
        onWindow("Main").onNodeWithText("main").assertExists()
        onWindow("Main").onNodeWithText("inspector 1").assertDoesNotExist()
        onWindow("Inspector").performClose()
        assertEquals(listOf<NavKey>(Main), backStack.toList())
        assertWindowCount(1)
    }

    @Test
    fun closingAnOlderWindowTakesTheNewerWithIt() = runRavenTest {
        showApp()
        backStack.add(Inspector(1))
        backStack.add(Inspector(2))
        waitForIdle()
        assertWindowCount(3)
        onWindow(1).onNodeWithText("inspector 1").assertExists()
        onWindow(2).onNodeWithText("inspector 2").assertExists()
        onWindow(1).performClose()
        assertEquals(listOf<NavKey>(Main), backStack.toList())
        assertWindowCount(1)
    }
}
