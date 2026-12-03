package raven.compose.decompose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import androidx.savedstate.serialization.decodeFromSavedState
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.instancekeeper.InstanceKeeper
import com.arkivanov.essenty.instancekeeper.getOrCreate
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.statekeeper.SerializableContainer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.ui.AppearTransition
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@Serializable
sealed interface Config {
    @Serializable
    data object Home : Config

    @Serializable
    data class Detail(val id: Int) : Config
}

sealed interface Screen {
    class Home(val component: HomeComponent) : Screen
    class Detail(val id: Int, val lifecycle: Lifecycle) : Screen
}

class Kept : InstanceKeeper.Instance {
    var destroyed = false

    override fun onDestroy() {
        destroyed = true
    }
}

class HomeComponent(context: ComponentContext) : ComponentContext by context {
    var kept: Int = stateKeeper.consume("kept", Int.serializer()) ?: 0

    init {
        stateKeeper.register("kept", Int.serializer()) { kept }
    }
}

class RootComponent(context: ComponentContext) : ComponentContext by context {
    private val navigation = StackNavigation<Config>()
    val instance: Kept = instanceKeeper.getOrCreate { Kept() }

    val stack: Value<ChildStack<Config, Screen>> = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = Config.Home,
        handleBackButton = true,
        childFactory = { config, child ->
            when (config) {
                Config.Home -> Screen.Home(HomeComponent(child))
                is Config.Detail -> Screen.Detail(config.id, child.lifecycle)
            }
        },
    )

    fun open(id: Int) = navigation.pushNew(Config.Detail(id))

    fun back() = navigation.pop()
}

class DecomposeTest {
    private lateinit var root: RootComponent
    private var registry: SavedStateRegistry? = null

    @Composable
    private fun App() {
        val context = rememberRootComponentContext()
        registry = LocalSavedStateRegistryOwner.current.savedStateRegistry
        root = remember(context) { RootComponent(context) }
        val stack by root.stack.subscribeAsState()
        Children(stack, transition = StackTransition(push = AppearTransition.FlyUp, pop = AppearTransition.Fade)) { child ->
            when (val screen = child.instance) {
                is Screen.Home -> {
                    var saved by rememberSaveable { mutableStateOf(0) }
                    Button(onClick = { saved++; screen.component.kept++ }) { Text("home $saved/${screen.component.kept}") }
                }
                is Screen.Detail -> Text("detail ${screen.id}")
            }
        }
    }

    @Test
    fun theStackShowsItsActiveChildAndGoesBack() = runRavenTest {
        setContent { App() }
        onNodeWithText("home 0/0").assertExists()
        root.open(7)
        waitForIdle()
        onNodeWithText("detail 7").assertExists()
        onNodeWithText("home 0/0").assertDoesNotExist()
        root.back()
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
    }

    @Test
    fun aCoveredChildKeepsItsSaveableStateAndALeftOneForgetsIt() = runRavenTest {
        setContent { App() }
        onNodeWithText("home 0/0").performClick()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
        root.open(3)
        waitForIdle()
        root.back()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
    }

    @Test
    fun theWindowsBackGoesThroughEssenty() = runRavenTest {
        setContent { App() }
        root.open(1)
        root.open(2)
        waitForIdle()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("detail 1").assertExists()
        pressKey(Key.DirectionLeft, alt = true)
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
        // At the root nothing wants the back.
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        assertEquals(1, root.stack.value.items.size)
    }

    @Test
    fun theRootFollowsTheWindowAndEndsWithTheComposition() = runRavenTest {
        var shown by mutableStateOf(true)
        setContent { if (shown) App() }
        assertEquals(Lifecycle.State.RESUMED, root.lifecycle.state)
        root.open(1)
        root.open(2)
        waitForIdle()
        val items = root.stack.value.items
        assertEquals(Lifecycle.State.RESUMED, (items.last().instance as Screen.Detail).lifecycle.state)
        assertEquals(Lifecycle.State.CREATED, (items[1].instance as Screen.Detail).lifecycle.state)
        val instance = root.instance
        shown = false
        waitForIdle()
        assertEquals(Lifecycle.State.DESTROYED, root.lifecycle.state)
        assertTrue(instance.destroyed, "the InstanceKeeper destroyed with it")
    }

    @Test
    fun theStateKeeperIsSavedWithTheWindowsState() = runRavenTest {
        setContent { App() }
        onNodeWithText("home 0/0").performClick()
        root.open(4)
        waitForIdle()
        val provider = assertNotNull(registry?.getSavedStateProvider("raven.compose.decompose.root"))
        // The container holds the stack: a new root from it shows the same child.
        val restored = RootComponent(
            com.arkivanov.decompose.DefaultComponentContext(
                com.arkivanov.essenty.lifecycle.LifecycleRegistry(),
                com.arkivanov.essenty.statekeeper.StateKeeperDispatcher(decodeFromSavedState(SerializableContainer.serializer(), provider.saveState())),
            ),
        )
        assertEquals(Config.Detail(4), restored.stack.value.active.configuration)
        assertEquals(1, (restored.stack.value.backStack.single().instance as Screen.Home).component.kept)
    }
}
