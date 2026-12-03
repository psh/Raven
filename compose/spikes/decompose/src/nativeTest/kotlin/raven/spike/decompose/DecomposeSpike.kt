package raven.spike.decompose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.pushNew
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.ui.LocalNavigationEventDispatcher
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// --- The app: Decompose's core only (no extensions-compose) ---

@Serializable
sealed interface Config {
    @Serializable
    data object Home : Config

    @Serializable
    data class Detail(val id: Int) : Config
}

sealed interface Child {
    class Home(val component: HomeComponent) : Child
    class Detail(val id: Int, val lifecycle: Lifecycle) : Child
}

/** A screen whose count is kept by Decompose's StateKeeper (it survives the component being made again). */
class HomeComponent(context: ComponentContext) : ComponentContext by context {
    var kept: Int = stateKeeper.consume("kept", Int.serializer()) ?: 0

    init {
        stateKeeper.register("kept", Int.serializer()) { kept }
    }
}

class RootComponent(context: ComponentContext) : ComponentContext by context {
    private val navigation = StackNavigation<Config>()

    val stack: Value<ChildStack<Config, Child>> = childStack(
        source = navigation,
        serializer = Config.serializer(),
        initialConfiguration = Config.Home,
        handleBackButton = true,
        childFactory = { config, child ->
            when (config) {
                Config.Home -> Child.Home(HomeComponent(child))
                is Config.Detail -> Child.Detail(config.id, child.lifecycle)
            }
        },
    )

    fun open(id: Int) = navigation.pushNew(Config.Detail(id))

    fun back() = navigation.pop()
}

// --- What compose-raven-decompose would hold: extensions-compose's part, on the runtime only ---

/** extensions-compose's `subscribeAsState`: a Decompose Value as Compose state. */
@Composable
fun <T : Any> Value<T>.subscribeAsState(): State<T> {
    val state = remember(this) { mutableStateOf(value) }
    DisposableEffect(this) {
        val cancellation = subscribe { state.value = it }
        onDispose { cancellation.cancel() }
    }
    return state
}

/** extensions-compose's `Children`, without animations: the active child, its saveable state kept while it is in the stack. */
@Composable
fun <C : Any, T : Any> Children(stack: ChildStack<C, T>, content: @Composable (T) -> Unit) {
    val holder = rememberSaveableStateHolder()
    // Forget the saveable state of children no longer in the stack.
    val inStack = stack.items.map { it.configuration.toString() }.toSet()
    val seen = remember { mutableSetOf<String>() }
    seen.filter { it !in inStack }.forEach { holder.removeState(it); seen -= it }
    val active = stack.active
    val key = active.configuration.toString()
    seen += key
    key(key) { holder.SaveableStateProvider(key) { content(active.instance) } }
}

private object DecomposeBack : NavigationEventInfo()

/** The window's back (compose-raven's NavigationEventDispatcher) given to Essenty's BackDispatcher. */
@Composable
fun BackBridge(dispatcher: BackDispatcher) {
    val events = LocalNavigationEventDispatcher.current
    val handler = remember(dispatcher) {
        object : NavigationEventHandler<DecomposeBack>(DecomposeBack, isBackEnabled = dispatcher.isEnabled) {
            override fun onBackCompleted() {
                dispatcher.back()
            }
        }
    }
    DisposableEffect(events, dispatcher) {
        val listener: (Boolean) -> Unit = { handler.isBackEnabled = it }
        dispatcher.addEnabledChangedListener(listener)
        handler.isBackEnabled = dispatcher.isEnabled
        events?.addHandler(handler)
        onDispose {
            dispatcher.removeEnabledChangedListener(listener)
            handler.remove()
        }
    }
}

@Composable
fun RootContent(root: RootComponent, back: BackDispatcher) {
    BackBridge(back)
    val stack by root.stack.subscribeAsState()
    Children(stack) { child ->
        when (child) {
            is Child.Home -> {
                var saved by rememberSaveable { mutableStateOf(0) }
                Button(onClick = { saved++; child.component.kept++ }) { Text("home $saved/${child.component.kept}") }
            }
            is Child.Detail -> Text("detail ${child.id}")
        }
    }
}

// --- The spike ---

class DecomposeSpike {
    private fun makeRoot(saved: SerializableContainer? = null): Triple<RootComponent, BackDispatcher, StateKeeperDispatcher> {
        val lifecycle = LifecycleRegistry()
        val back = BackDispatcher()
        val stateKeeper = StateKeeperDispatcher(saved)
        val root = RootComponent(DefaultComponentContext(lifecycle, stateKeeper, backHandler = back))
        lifecycle.resume()
        return Triple(root, back, stateKeeper)
    }

    @Test
    fun theStackShowsItsActiveChildAndGoesBack() = runRavenTest {
        val (root, _, _) = makeRoot()
        setContent { RootContent(root, BackDispatcher()) }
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
    fun rememberSaveableSurvivesBeingCoveredAndStateKeeperSurvivesRecreation() = runRavenTest {
        val (root, back, stateKeeper) = makeRoot()
        var shown by mutableStateOf(root)
        var backDispatcher by mutableStateOf(back)
        setContent { RootContent(shown, backDispatcher) }
        onNodeWithText("home 0/0").performClick()
        onNodeWithText("home 0/0").assertDoesNotExist()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
        root.open(3)
        waitForIdle()
        root.back()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()

        // The process saved and made again: Decompose's state goes through StateKeeper.
        root.open(4)
        waitForIdle()
        val saved = stateKeeper.save()
        val (again, againBack, _) = makeRoot(saved)
        shown = again
        backDispatcher = againBack
        waitForIdle()
        onNodeWithText("detail 4").assertExists()
        again.back()
        waitForIdle()
        // StateKeeper's count came back (the component is new), and rememberSaveable's too: Children's
        // holder, keyed by the configuration, stayed in the composition while the root was remade.
        onNodeWithText("home 1/1").assertExists()
    }

    @Test
    fun theWindowsBackReachesEssenty() = runRavenTest {
        val (root, back, _) = makeRoot()
        setContent { RootContent(root, back) }
        assertEquals(false, back.isEnabled, "at the root, nothing to go back to")
        root.open(1)
        root.open(2)
        waitForIdle()
        assertTrue(back.isEnabled)
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("detail 1").assertExists()
        pressKey(Key.DirectionLeft, alt = true)
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
        assertEquals(false, back.isEnabled)
    }

    @Test
    fun aCoveredChildIsStoppedAndTheActiveOneResumed() = runRavenTest {
        val (root, _, _) = makeRoot()
        setContent { RootContent(root, BackDispatcher()) }
        root.open(1)
        root.open(2)
        waitForIdle()
        val items = root.stack.value.items
        assertEquals(Lifecycle.State.RESUMED, (items.last().instance as Child.Detail).lifecycle.state)
        assertEquals(Lifecycle.State.CREATED, (items[1].instance as Child.Detail).lifecycle.state)
    }
}
