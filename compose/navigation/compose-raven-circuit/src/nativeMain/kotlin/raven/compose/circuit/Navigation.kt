package raven.compose.circuit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import com.slack.circuit.retained.LocalRetainedStateRegistry
import com.slack.circuit.retained.rememberRetainedStateHolder
import com.slack.circuit.retained.rememberRetainedStateRegistry
import com.slack.circuit.runtime.Navigator
import com.slack.circuit.runtime.navigation.NavStackList
import com.slack.circuit.runtime.screen.PopResult
import com.slack.circuit.runtime.screen.Screen
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.LocalNavigationEventDispatcher
import raven.compose.ui.Modifier
import raven.compose.ui.appearTransition

/** One screen in a [CircuitBackStack], with a key of its own and the result popped back to it. */
@Stable
public class CircuitRecord internal constructor(public val screen: Screen, public val key: String) {
    internal var result: PopResult? by mutableStateOf(null)
    internal var answering = false

    override fun toString(): String = "CircuitRecord($screen, $key)"
}

/**
 * The screens navigated through, the top last, as snapshot state: what `circuit-backstack`'s
 * `SaveableBackStack` is, without Compose UI. Make it with [rememberCircuitBackStack].
 */
@Stable
public class CircuitBackStack internal constructor(records: List<CircuitRecord>, private var nextKey: Int) {
    internal val records = mutableStateListOf<CircuitRecord>().apply { addAll(records) }

    /** The screens, the root first. */
    public val screens: List<Screen> get() = records.map { it.screen }

    public val size: Int get() = records.size

    public val topRecord: CircuitRecord get() = records.last()

    internal fun push(screen: Screen) {
        records += CircuitRecord(screen, "record-${nextKey++}")
    }

    internal fun pop(result: PopResult?): CircuitRecord? {
        if (records.size <= 1) return null
        val popped = records.removeAt(records.lastIndex)
        // The screen shown again hears the result, if it asked for one.
        records.last().let { if (it.answering) it.result = result }
        return popped
    }

    internal fun resetRoot(root: Screen): List<Screen> {
        val old = screens.asReversed()
        records.clear()
        push(root)
        return old
    }

    internal companion object {
        // (compose-raven's saved state lives in memory: the records themselves are kept)
        val Saver: Saver<CircuitBackStack, Any> = Saver(
            save = { listOf(it.records.toList(), it.nextKey) },
            restore = {
                @Suppress("UNCHECKED_CAST")
                val (records, next) = it as List<Any>
                @Suppress("UNCHECKED_CAST")
                CircuitBackStack(records as List<CircuitRecord>, next as Int)
            },
        )
    }
}

/** A [CircuitBackStack] starting at [root], kept with the saveable state. */
@Composable
public fun rememberCircuitBackStack(root: Screen): CircuitBackStack =
    rememberSaveable(saver = CircuitBackStack.Saver) { CircuitBackStack(emptyList(), 0).apply { push(root) } }

/**
 * A [Navigator] over [backStack], as Circuit's own `rememberCircuitNavigator`: [Navigator.goTo]
 * pushes a screen (not the one on top again), [Navigator.pop] goes back with a result, and a pop at
 * the root calls [onRootPop]. There are no forward entries.
 */
@Composable
public fun rememberCircuitNavigator(backStack: CircuitBackStack, onRootPop: (result: PopResult?) -> Unit = {}): Navigator {
    val latestOnRootPop by rememberUpdatedState(onRootPop)
    return remember(backStack) { BackStackNavigator(backStack) { latestOnRootPop(it) } }
}

private class BackStackNavigator(private val backStack: CircuitBackStack, private val onRootPop: (PopResult?) -> Unit) : Navigator {
    override fun goTo(screen: Screen): Boolean {
        if (backStack.topRecord.screen == screen) return false
        backStack.push(screen)
        return true
    }

    override fun pop(result: PopResult?): Screen? {
        val popped = backStack.pop(result)
        if (popped == null) onRootPop(result)
        return popped?.screen
    }

    override fun peek(): Screen? = backStack.records.lastOrNull()?.screen

    override fun peekBackStack(): List<Screen> = backStack.screens.asReversed()

    override fun forward(): Boolean = false

    override fun backward(): Boolean = pop() != null

    override fun peekNavStack(): NavStackList<Screen>? = null

    override fun resetRoot(newRoot: Screen, options: Navigator.StateOptions): List<Screen> = backStack.resetRoot(newRoot)
}

/** The record [NavigableCircuitContent] is showing, for [rememberAnsweringNavigator]. */
internal val LocalCircuitRecord: ProvidableCompositionLocal<CircuitRecord?> = staticCompositionLocalOf { null }

/**
 * A navigator that goes to a screen and hears the [PopResult] it pops back with, as Circuit's
 * `rememberAnsweringNavigator`: [onResult] is called with a result of type [R] when the screen
 * showing this is on top again.
 */
@Composable
public inline fun <reified R : PopResult> rememberAnsweringNavigator(
    navigator: Navigator,
    noinline onResult: (result: R) -> Unit,
): Navigator = rememberAnsweringNavigator(navigator, { it is R }) { @Suppress("UNCHECKED_CAST") onResult(it as R) }

@PublishedApi
@Composable
internal fun rememberAnsweringNavigator(navigator: Navigator, accepts: (PopResult) -> Boolean, onResult: (PopResult) -> Unit): Navigator {
    val record = LocalCircuitRecord.current ?: return navigator
    val latest by rememberUpdatedState(onResult)
    val result = record.result
    LaunchedEffect(result) {
        if (result != null) {
            record.result = null
            record.answering = false
            if (accepts(result)) latest(result)
        }
    }
    return remember(navigator, record) {
        object : Navigator by navigator {
            override fun goTo(screen: Screen): Boolean {
                record.answering = true
                return navigator.goTo(screen)
            }
        }
    }
}

/** What the window's back sees of a NavigableCircuitContent. */
private object CircuitBackInfo : NavigationEventInfo()

/**
 * Shows the top of [backStack], as `circuit-foundation`'s `NavigableCircuitContent`: each screen
 * through [CircuitContent] with [navigator], its saveable and retained state kept while it is in the
 * back stack and forgotten when it leaves. [transition] animates a screen arriving with Raven's appear
 * transitions. The window's back (the Back mouse button, Cmd+[ or Alt+Left) pops while there is
 * somewhere to go back to.
 */
@Composable
public fun NavigableCircuitContent(
    navigator: Navigator,
    backStack: CircuitBackStack,
    modifier: Modifier = Modifier,
    transition: ScreenTransition? = null,
    circuit: Circuit = requireNotNull(LocalCircuit.current) { "NavigableCircuitContent needs a Circuit: CircuitCompositionLocals" },
) {
    WindowBack(navigator, backStack.size > 1)
    CompositionLocalProvider(LocalRetainedStateRegistry provides rememberRetainedStateRegistry(key = "raven.compose.circuit.navigable")) {
        val saveable = rememberSaveableStateHolder()
        val retained = rememberRetainedStateHolder()
        val shown = remember { ShownRecords() }
        val keys = backStack.records.map { it.key }
        shown.keys.filter { it !in keys }.forEach {
            saveable.removeState(it)
            retained.removeState(it)
        }
        val top = backStack.topRecord
        val appear = when {
            shown.keys.isEmpty() || shown.topKey == top.key -> null
            keys.size < shown.size -> transition?.pop
            else -> transition?.push
        }
        SideEffect {
            shown.keys = keys.toSet()
            shown.size = keys.size
            shown.topKey = top.key
        }
        Box(modifier) {
            key(top.key) {
                val screenModifier = Modifier.fillMaxSize()
                Box(if (appear != null) screenModifier.appearTransition(appear) else screenModifier) {
                    saveable.SaveableStateProvider(top.key) {
                        retained.RetainedStateProvider(top.key) {
                            CompositionLocalProvider(LocalCircuitRecord provides top) {
                                CircuitContent(top.screen, Modifier.fillMaxSize(), navigator, circuit)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** What the content showed last, to tell a push from a pop and to forget the records that left. */
private class ShownRecords {
    var keys: Set<String> = emptySet()
    var size = 0
    var topKey: String? = null
}

/** The window's back pops [navigator] while [enabled]. */
@Composable
private fun WindowBack(navigator: Navigator, enabled: Boolean) {
    val events = LocalNavigationEventDispatcher.current
    val handler = remember(navigator) {
        object : NavigationEventHandler<CircuitBackInfo>(CircuitBackInfo, isBackEnabled = false) {
            override fun onBackCompleted() {
                navigator.pop()
            }
        }
    }
    SideEffect { handler.isBackEnabled = enabled }
    DisposableEffect(events, handler) {
        events?.addHandler(handler)
        onDispose { handler.remove() }
    }
}
