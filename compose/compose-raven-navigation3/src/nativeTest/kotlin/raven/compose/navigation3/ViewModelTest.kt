package raven.compose.navigation3

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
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
private data object Start : NavKey

@Serializable
private data class Page(val id: Int) : NavKey

private val viewModelConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Start::class)
            subclass(Page::class)
        }
    }
}

/** A ViewModel that counts what it's asked, and knows when it's cleared. */
private class PageModel : ViewModel() {
    var count = 0
    var cleared = false

    override fun onCleared() {
        cleared = true
    }
}

/** ViewModels: one per entry with the decorator, one per window without it. */
class ViewModelTest {
    private lateinit var backStack: NavBackStack<NavKey>
    private val models = mutableListOf<PageModel>()

    @Test
    fun anEntrysViewModelIsKeptUntilItIsPopped() = runRavenTest {
        var tick by mutableStateOf(0)
        setContent {
            backStack = rememberNavBackStack(viewModelConfig, Start)
            NavDisplay(
                backStack = backStack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator()),
                entryProvider = entryProvider {
                    entry<Start> { Text("start") }
                    entry<Page> { key ->
                        val model = viewModel { PageModel() }
                        if (models.lastOrNull() !== model) models += model
                        Text("page ${key.id} $tick ${model.count}")
                    }
                },
            )
        }
        backStack.add(Page(1))
        waitForIdle()
        models.single().count = 5
        tick = 1
        waitForIdle()
        onNodeWithText("page 1 1 5").assertExists()
        assertEquals(1, models.size, "the same ViewModel across recompositions")
        backStack.removeLastOrNull()
        waitForIdle()
        assertTrue(models.single().cleared, "cleared when its entry is popped")
        backStack.add(Page(1))
        waitForIdle()
        assertEquals(2, models.size)
        assertEquals(0, models.last().count, "a new one for the entry pushed again")
    }

    @Test
    fun eachWindowHasItsViewModels() = runRavenTest {
        var second by mutableStateOf(true)
        setApplicationContent {
            Window(onCloseRequest = {}, title = "A") { models += viewModel { PageModel() }; Text("a") }
            if (second) Window(onCloseRequest = {}, title = "B") { models += viewModel { PageModel() }; Text("b") }
        }
        val (a, b) = models.distinct()
        assertNotSame(a, b)
        second = false
        waitForIdle()
        assertTrue(b.cleared, "cleared when its window closes")
        assertTrue(!a.cleared)
    }
}
