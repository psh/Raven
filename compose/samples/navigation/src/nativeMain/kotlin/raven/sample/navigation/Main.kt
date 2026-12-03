package raven.sample.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import raven.compose.foundation.TabView
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.application
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

// The same small app, a list of planets and a page for each, with each navigation library
// compose-raven supports:
//
//   Decompose   compose-raven-decompose: rememberRootComponentContext, childStack, Children
//   Circuit     compose-raven-circuit: presenters and UIs, NavigableCircuitContent
//
// Go back with the Back button of the page, the mouse's Back button, Cmd+[ or Alt+Left. A library's
// tab is composed only while it is selected, so only its navigation takes the window's back.

fun main() = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(720.dp, 480.dp)),
            title = "Raven - navigation libraries",
        ) { NavigationSample() }
    }
}

/** The window's content: a tab for each library, [initialTab] shown first. */
@Composable
fun NavigationSample(initialTab: Int = 0) {
    var tab by remember { mutableIntStateOf(initialTab) }
    TabView(tab, { tab = it }, Modifier.fillMaxSize().testTag("libraries")) {
        Tab("Decompose") { if (tab == 0) DecomposePlanets() }
        Tab("Circuit") { if (tab == 1) CircuitPlanets() }
    }
}
