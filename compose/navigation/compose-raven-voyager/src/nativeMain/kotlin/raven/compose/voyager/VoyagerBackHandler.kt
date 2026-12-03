package raven.compose.voyager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import raven.compose.ui.LocalNavigationEventDispatcher

/** What the window's back sees of a Voyager navigator. */
private object VoyagerBackInfo : NavigationEventInfo()

/**
 * Gives the window's back (the Back mouse button, Cmd+[ or Alt+Left, through `navigationevent`) to
 * [navigator]: it pops while it can. Voyager's own `BackHandler` does nothing on macOS. Put it inside
 * the navigator's content, or use [RavenNavigator], which does.
 */
@Composable
public fun VoyagerBackHandler(navigator: Navigator) {
    val events = LocalNavigationEventDispatcher.current
    val handler = remember(navigator) {
        object : NavigationEventHandler<VoyagerBackInfo>(VoyagerBackInfo, isBackEnabled = false) {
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

/**
 * Voyager's `Navigator` starting at [screen], with the window's back given to it
 * ([VoyagerBackHandler]); [content] shows it, `CurrentScreen()` by default.
 */
@Composable
public fun RavenNavigator(screen: Screen, content: @Composable (navigator: Navigator) -> Unit = { CurrentScreen() }) {
    Navigator(screen) { navigator ->
        VoyagerBackHandler(navigator)
        content(navigator)
    }
}
