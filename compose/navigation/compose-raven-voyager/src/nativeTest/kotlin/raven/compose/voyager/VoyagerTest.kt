package raven.compose.voyager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import raven.compose.foundation.Button
import raven.compose.foundation.Text
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals

val disposed = mutableListOf<String>()

class CounterModel(private val name: String) : ScreenModel {
    var count by mutableStateOf(0)

    override fun onDispose() {
        disposed += name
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
        rememberScreenModel { CounterModel("detail $id") }
        Text("detail $id")
    }
}

class VoyagerTest {
    @Test
    fun itShowsTheTopScreenAndGoesBack() = runRavenTest {
        lateinit var navigator: Navigator
        setContent { RavenNavigator(HomeScreen) { navigator = it; CurrentScreen() } }
        onNodeWithText("home 0/0").assertExists()
        navigator.push(DetailScreen(7))
        waitForIdle()
        onNodeWithText("detail 7").assertExists()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
    }

    @Test
    fun theScreenModelIsKeptWhileCoveredAndDisposedWhenPopped() = runRavenTest {
        disposed.clear()
        lateinit var navigator: Navigator
        setContent { RavenNavigator(HomeScreen) { navigator = it; CurrentScreen() } }
        onNodeWithText("home 0/0").performClick()
        waitForIdle()
        navigator.push(DetailScreen(3))
        waitForIdle()
        navigator.pop()
        waitForIdle()
        onNodeWithText("home 1/1").assertExists()
        assertEquals(listOf("detail 3"), disposed)
    }

    @Test
    fun theWindowsBackPopsWhileItCan() = runRavenTest {
        lateinit var navigator: Navigator
        setContent { RavenNavigator(HomeScreen) { navigator = it; CurrentScreen() } }
        navigator.push(DetailScreen(1))
        navigator.push(DetailScreen(2))
        waitForIdle()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("detail 1").assertExists()
        pressKey(Key.DirectionLeft, alt = true)
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        assertEquals(1, navigator.items.size)
    }

    @Test
    fun theHandlerWorksInsideVoyagersOwnNavigator() = runRavenTest {
        lateinit var navigator: Navigator
        setContent {
            Navigator(HomeScreen) {
                navigator = it
                VoyagerBackHandler(it)
                CurrentScreen()
            }
        }
        navigator.push(DetailScreen(5))
        waitForIdle()
        pressKey(Key.LeftBracket, meta = true)
        waitForIdle()
        onNodeWithText("home 0/0").assertExists()
    }
}
