package raven.spike.voyager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.ui.LocalNavigationEventDispatcher
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals

// --- The app: Voyager's navigator and screen models ---

/** Counts made and disposed, for the test. */
object Models {
    val disposed = mutableListOf<String>()
}

class CounterModel(private val name: String) : ScreenModel {
    var count by mutableStateOf(0)

    override fun onDispose() {
        Models.disposed += name
    }
}

data object HomeScreen : Screen {
    @Composable
    override fun Content() {
        var saved by rememberSaveable { mutableStateOf(0) }
        val model = rememberScreenModel { CounterModel("home") }
        Button(onClick = { saved++; model.count++ }) { Text("home $saved/${model.count}") }
    }
}

data class DetailScreen(val id: Int) : Screen {
    @Composable
    override fun Content() {
        val model = rememberScreenModel { CounterModel("detail $id") }
        Text("detail $id (${model.count})")
    }
}

// --- What compose-raven-voyager would hold: the window's back given to the navigator ---

private object VoyagerBack : NavigationEventInfo()

@Composable
fun BackBridge(navigator: Navigator) {
    val events = LocalNavigationEventDispatcher.current
    val handler = remember(navigator) {
        object : NavigationEventHandler<VoyagerBack>(VoyagerBack, isBackEnabled = false) {
            override fun onBackCompleted() {
                navigator.pop()
            }
        }
    }
    // (read in composition, so a push or pop recomposes it)
    val canPop = navigator.canPop
    SideEffect { handler.isBackEnabled = canPop }
    DisposableEffect(events, handler) {
        events?.addHandler(handler)
        onDispose { handler.remove() }
    }
}

// --- The spike ---

class VoyagerSpike {
    @Test
    fun theNavigatorShowsItsTopScreenAndGoesBack() = runRavenTest {
        lateinit var navigator: Navigator
        setContent {
            Navigator(HomeScreen) {
                navigator = it
                CurrentScreen()
            }
        }
        onNodeWithText("home 0/0").assertExists()
        navigator.push(DetailScreen(7))
        waitForIdle()
        onNodeWithText("detail 7 (0)").assertExists()
        onNodeWithText("home 0/0").assertDoesNotExist()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
    }

    @Test
    fun rememberSaveableAndTheScreenModelSurviveBeingCoveredAndThePoppedModelIsDisposed() = runRavenTest {
        Models.disposed.clear()
        lateinit var navigator: Navigator
        setContent {
            Navigator(HomeScreen) {
                navigator = it
                CurrentScreen()
            }
        }
        onNodeWithText("home 0/0").performClick()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
        navigator.push(DetailScreen(3))
        waitForIdle()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
        assertEquals(listOf("detail 3"), Models.disposed, "the popped screen's model only")
    }

    @Test
    fun theWindowsBackReachesTheNavigator() = runRavenTest {
        lateinit var navigator: Navigator
        setContent {
            Navigator(HomeScreen) {
                navigator = it
                BackBridge(it)
                CurrentScreen()
            }
        }
        navigator.push(DetailScreen(1))
        navigator.push(DetailScreen(2))
        waitForIdle()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("detail 1 (0)").assertExists()
        pressKey(Key.DirectionLeft, alt = true)
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        assertEquals(1, navigator.items.size, "at the root, nothing to go back to")
    }
}
