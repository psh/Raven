package raven.compose.circuit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.screen.PopResult
import com.slack.circuit.runtime.screen.Screen
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Column
import raven.compose.ui.AppearTransition
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals

data object HomeScreen : Screen

data class DetailScreen(val id: Int) : Screen

data object UnknownScreen : Screen

data class Picked(val colour: String) : PopResult

data class HomeState(val saved: Int, val retained: Int, val picked: String?, val onClick: () -> Unit, val pick: () -> Unit) : CircuitUiState

data class DetailState(val id: Int, val choose: (String) -> Unit) : CircuitUiState

class HomePresenter(private val navigator: Navigator) : Presenter<HomeState> {
    @Composable
    override fun present(): HomeState {
        var saved by rememberSaveable { mutableStateOf(0) }
        var retained by rememberRetained { mutableStateOf(0) }
        var picked by rememberSaveable { mutableStateOf<String?>(null) }
        val answering = rememberAnsweringNavigator<Picked>(navigator) { picked = it.colour }
        return HomeState(saved, retained, picked, { saved++; retained++ }, { answering.goTo(DetailScreen(99)) })
    }
}

class DetailPresenter(private val screen: DetailScreen, private val navigator: Navigator) : Presenter<DetailState> {
    @Composable
    override fun present(): DetailState = DetailState(screen.id) { navigator.pop(Picked(it)) }
}

val TestCircuit: Circuit = Circuit.Builder()
    .addScreen<HomeScreen, HomeState>({ _, navigator -> HomePresenter(navigator) }, ui { state, modifier ->
        Column(modifier) {
            Button(onClick = state.onClick) { Text("home ${state.saved}/${state.retained} ${state.picked ?: "-"}") }
            Button(onClick = state.pick) { Text("pick a colour") }
        }
    })
    .addScreen<DetailScreen, DetailState>({ screen, navigator -> DetailPresenter(screen, navigator) }, ui { state, modifier ->
        Button(onClick = { state.choose("teal") }, modifier = modifier) { Text("detail ${state.id}") }
    })
    .build()

class CircuitTest {
    private lateinit var navigator: Navigator
    private lateinit var backStack: CircuitBackStack
    private val rootPops = mutableListOf<PopResult?>()

    @Composable
    private fun App() {
        CircuitCompositionLocals(TestCircuit) {
            backStack = rememberCircuitBackStack(HomeScreen)
            navigator = rememberCircuitNavigator(backStack) { rootPops += it }
            NavigableCircuitContent(navigator, backStack, transition = ScreenTransition(push = AppearTransition.FlyUp, pop = AppearTransition.Fade))
        }
    }

    @Test
    fun itShowsTheTopScreenAndGoesBack() = runRavenTest {
        setContent { App() }
        onNodeWithText("home 0/0 -").assertExists()
        navigator.goTo(DetailScreen(7))
        waitForIdle()
        onNodeWithText("detail 7").assertExists()
        onNodeWithText("home 0/0 -").assertDoesNotExist()
        assertEquals(false, navigator.goTo(DetailScreen(7)), "the screen on top isn't pushed again")
        assertEquals(listOf<Screen>(HomeScreen, DetailScreen(7)), backStack.screens)
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 0/0 -").assertExists()
        // At the root, a pop goes to onRootPop.
        assertEquals(null, navigator.pop())
        assertEquals(listOf<PopResult?>(null), rootPops)
    }

    @Test
    fun savedAndRetainedStateSurviveBeingCovered() = runRavenTest {
        setContent { App() }
        onNodeWithText("home 0/0 -").performClick()
        waitForIdle()
        onNodeWithText("home 1/1 -").assertExists()
        navigator.goTo(DetailScreen(3))
        waitForIdle()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 1/1 -").assertExists()
    }

    @Test
    fun aPoppedResultReachesTheAnsweringNavigator() = runRavenTest {
        setContent { App() }
        // Home asks Detail for a colour through its answering navigator; Detail pops with it.
        onNodeWithText("pick a colour").performClick()
        waitForIdle()
        onNodeWithText("detail 99").performClick()
        waitForIdle()
        onNodeWithText("home 0/0 teal").assertExists()
        // A plain pop afterwards brings no result.
        navigator.goTo(DetailScreen(5))
        waitForIdle()
        navigator.pop(Picked("red"))
        waitForIdle()
        onNodeWithText("home 0/0 teal").assertExists()
    }

    @Test
    fun theWindowsBackPops() = runRavenTest {
        setContent { App() }
        navigator.goTo(DetailScreen(1))
        navigator.goTo(DetailScreen(2))
        waitForIdle()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("detail 1").assertExists()
        pressKey(Key.DirectionLeft, alt = true)
        waitForIdle()
        onNodeWithText("home 0/0 -").assertExists()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        assertEquals(1, backStack.size)
        assertEquals(emptyList(), rootPops, "the back key doesn't pop the root")
    }

    @Test
    fun aScreenNoFactoryKnowsShowsTheUnavailableContent() = runRavenTest {
        setContent { App() }
        navigator.goTo(UnknownScreen)
        waitForIdle()
        onNodeWithText("No content for UnknownScreen").assertExists()
    }
}
