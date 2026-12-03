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
import raven.compose.ui.WindowState
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

@Serializable
private data object Mail : NavKey

@Serializable
private data class Message(val id: Int) : NavKey

private val listDetailConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Mail::class)
            subclass(Message::class)
        }
    }
}

/** A list and its detail side by side on a wide window: ListDetailSceneStrategy. */
class ListDetailSceneTest {
    private lateinit var backStack: NavBackStack<NavKey>
    private val window = WindowState(size = DpSize(900.dp, 500.dp))

    private fun RavenTestScope.showApp() = setApplicationContent {
        Window(onCloseRequest = {}, state = window, title = "Mail") {
            backStack = rememberNavBackStack(listDetailConfig, Mail)
            NavDisplay(
                backStack = backStack,
                sceneStrategy = ListDetailSceneStrategy<NavKey>() then SinglePaneSceneStrategy(),
                entryProvider = entryProvider {
                    entry<Mail>(metadata = ListDetailSceneStrategy.listPane()) { Text("inbox") }
                    entry<Message>(metadata = ListDetailSceneStrategy.detailPane()) { key -> Text("message ${key.id}") }
                },
            )
        }
    }

    @Test
    fun aWideWindowShowsTheListAndTheDetail() = runRavenTest {
        showApp()
        onNodeWithText("inbox").assertExists()
        backStack.add(Message(1))
        waitForIdle()
        onNodeWithText("inbox").assertExists()
        onNodeWithText("message 1").assertExists()
        // Back from the detail: the list, alone.
        backStack.removeLastOrNull()
        waitForIdle()
        onNodeWithText("inbox").assertExists()
        onNodeWithText("message 1").assertDoesNotExist()
    }

    @Test
    fun aNarrowWindowShowsOnePaneAndAResizeCrossesOver() = runRavenTest {
        window.size = DpSize(500.dp, 500.dp)
        showApp()
        backStack.add(Message(2))
        waitForIdle()
        onNodeWithText("message 2").assertExists()
        onNodeWithText("inbox").assertDoesNotExist()
        window.size = DpSize(800.dp, 500.dp)
        waitForIdle()
        onNodeWithText("inbox").assertExists()
        onNodeWithText("message 2").assertExists()
        window.size = DpSize(400.dp, 500.dp)
        waitForIdle()
        onNodeWithText("inbox").assertDoesNotExist()
        assertEquals(2, backStack.size)
    }
}
