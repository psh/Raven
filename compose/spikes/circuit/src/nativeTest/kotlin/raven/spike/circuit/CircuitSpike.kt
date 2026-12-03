package raven.spike.circuit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.retained.rememberRetainedStateHolder
import com.slack.circuit.retained.rememberRetainedStateRegistry
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavStackList
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.PopResult
import com.slack.circuit.runtime.screen.Screen
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.ui.LocalNavigationEventDispatcher
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals

// --- The app: Circuit's screens and presenters (circuit-runtime, -presenter, -retained only) ---

data object HomeScreen : Screen

data class DetailScreen(val id: Int) : Screen

data class HomeState(val saved: Int, val retained: Int, val eventSink: () -> Unit) : CircuitUiState

data class DetailState(val id: Int) : CircuitUiState

class HomePresenter : Presenter<HomeState> {
    @Composable
    override fun present(): HomeState {
        var saved by rememberSaveable { mutableStateOf(0) }
        var retained by rememberRetained { mutableStateOf(0) }
        return HomeState(saved, retained) { saved++; retained++ }
    }
}

class DetailPresenter(private val screen: DetailScreen) : Presenter<DetailState> {
    @Composable
    override fun present(): DetailState = DetailState(screen.id)
}

/** The UI half of each screen: what circuit-runtime-ui's `Ui` would be, here without a Modifier. */
@Composable
fun ScreenUi(screen: Screen) {
    when (screen) {
        HomeScreen -> {
            val state = remember { HomePresenter() }.present()
            Button(onClick = state.eventSink) { Text("home ${state.saved}/${state.retained}") }
        }
        is DetailScreen -> Text("detail ${remember(screen) { DetailPresenter(screen) }.present().id}")
    }
}

// --- What compose-raven-circuit would hold: a back stack, a Navigator over it, the content, back ---

/** A back stack of screens as snapshot state: what circuit-backstack's SaveableBackStack is, without Compose UI. */
class RavenNavigator(root: Screen) : Navigator {
    val stack = mutableStateListOf(root)

    override fun goTo(screen: Screen): Boolean {
        if (stack.last() == screen) return false
        stack += screen
        return true
    }

    override fun pop(result: PopResult?): Screen? = if (stack.size > 1) stack.removeAt(stack.lastIndex) else null

    override fun peek(): Screen? = stack.lastOrNull()

    override fun peekBackStack(): List<Screen> = stack.asReversed().toList()

    // (0.39's forward and backward navigation, over a stack with forward entries: none here)
    override fun forward(): Boolean = false

    override fun backward(): Boolean = pop() != null

    override fun peekNavStack(): NavStackList<Screen>? = null

    override fun resetRoot(newRoot: Screen, options: Navigator.StateOptions): List<Screen> {
        val old = stack.toList()
        stack.clear()
        stack += newRoot
        return old.asReversed()
    }
}

/** circuit-foundation's NavigableCircuitContent, without animations: the top screen, its saveable and retained state kept while it is in the stack. */
@Composable
fun NavigableContent(navigator: RavenNavigator) {
    // As NavigableCircuitContent: an outer retained registry, and a retained holder beside the saveable one.
    CompositionLocalProvider(LocalRetainedStateRegistry provides rememberRetainedStateRegistry(key = "raven_navigable")) {
        Screens(navigator)
    }
}

@Composable
private fun Screens(navigator: RavenNavigator) {
    val holder = rememberSaveableStateHolder()
    val retained = rememberRetainedStateHolder()
    val top = navigator.stack.last()
    val keyOf = { screen: Screen -> screen.toString() }
    val seen = remember { mutableSetOf<String>() }
    val inStack = navigator.stack.map(keyOf).toSet()
    seen.filter { it !in inStack }.forEach { holder.removeState(it); retained.removeState(it); seen -= it }
    seen += keyOf(top)
    key(keyOf(top)) {
        holder.SaveableStateProvider(keyOf(top)) {
            retained.RetainedStateProvider(keyOf(top)) { ScreenUi(top) }
        }
    }
}

private object CircuitBack : NavigationEventInfo()

@Composable
fun BackBridge(navigator: RavenNavigator) {
    val events = LocalNavigationEventDispatcher.current
    val handler = remember(navigator) {
        object : NavigationEventHandler<CircuitBack>(CircuitBack, isBackEnabled = false) {
            override fun onBackCompleted() {
                navigator.pop()
            }
        }
    }
    val canPop = navigator.stack.size > 1
    SideEffect { handler.isBackEnabled = canPop }
    DisposableEffect(events, handler) {
        events?.addHandler(handler)
        onDispose { handler.remove() }
    }
}

// --- The spike ---

class CircuitSpike {
    @Test
    fun theNavigatorShowsItsTopScreenAndGoesBack() = runRavenTest {
        val navigator = RavenNavigator(HomeScreen)
        setContent { NavigableContent(navigator) }
        onNodeWithText("home 0/0").assertExists()
        navigator.goTo(DetailScreen(7))
        waitForIdle()
        onNodeWithText("detail 7").assertExists()
        onNodeWithText("home 0/0").assertDoesNotExist()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
    }

    @Test
    fun savedAndRetainedStateSurviveBeingCovered() = runRavenTest {
        val navigator = RavenNavigator(HomeScreen)
        setContent { NavigableContent(navigator) }
        onNodeWithText("home 0/0").performClick()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
        navigator.goTo(DetailScreen(3))
        waitForIdle()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
    }

    @Test
    fun theWindowsBackReachesTheNavigator() = runRavenTest {
        val navigator = RavenNavigator(HomeScreen)
        setContent {
            BackBridge(navigator)
            NavigableContent(navigator)
        }
        navigator.goTo(DetailScreen(1))
        navigator.goTo(DetailScreen(2))
        waitForIdle()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("detail 1").assertExists()
        pressKey(Key.DirectionLeft, alt = true)
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        assertEquals(1, navigator.stack.size, "at the root, nothing to go back to")
    }
}
