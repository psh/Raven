package raven.compose.decompose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.Lifecycle as AndroidxLifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.NavigationEventHandler
import androidx.navigationevent.NavigationEventInfo
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.arkivanov.decompose.Child
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.DefaultComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.value.Value
import com.arkivanov.essenty.backhandler.BackDispatcher
import com.arkivanov.essenty.instancekeeper.InstanceKeeperDispatcher
import com.arkivanov.essenty.lifecycle.LifecycleRegistry
import com.arkivanov.essenty.lifecycle.create
import com.arkivanov.essenty.lifecycle.destroy
import com.arkivanov.essenty.lifecycle.pause
import com.arkivanov.essenty.lifecycle.resume
import com.arkivanov.essenty.lifecycle.start
import com.arkivanov.essenty.lifecycle.stop
import com.arkivanov.essenty.statekeeper.SerializableContainer
import com.arkivanov.essenty.statekeeper.StateKeeperDispatcher
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.AppearTransition
import raven.compose.ui.LocalNavigationEventDispatcher
import raven.compose.ui.Modifier
import raven.compose.ui.appearTransition

/**
 * A Decompose [Value] as Compose state, as `extensions-compose`'s `subscribeAsState`: it follows the
 * value while composed.
 */
@Composable
public fun <T : Any> Value<T>.subscribeAsState(): State<T> {
    val state = remember(this) { mutableStateOf(value) }
    DisposableEffect(this) {
        val cancellation = subscribe { state.value = it }
        onDispose { cancellation.cancel() }
    }
    return state
}

/**
 * How [Children]'s children arrive: Raven's appear transition [push] for a child pushed, [pop] for
 * one shown again by going back. Null is none.
 */
@Immutable
public data class StackTransition(val push: AppearTransition? = null, val pop: AppearTransition? = null)

/**
 * Shows the active child of [stack], as `extensions-compose`'s `Children`: each child's saveable
 * state is kept while it is in the stack and forgotten when it leaves it. [transition] animates a
 * child arriving with Raven's appear transitions; there are no stack animations, predictive back or
 * pages, which need Compose UI.
 */
@Composable
public fun <C : Any, T : Any> Children(
    stack: ChildStack<C, T>,
    modifier: Modifier = Modifier,
    transition: StackTransition? = null,
    content: @Composable (child: Child.Created<C, T>) -> Unit,
) {
    val holder = rememberSaveableStateHolder()
    val shown = remember { ShownChildren() }
    val keys = stack.items.map { it.key }
    // Forget the saveable state of children that left the stack.
    shown.keys.filter { it !in keys }.forEach(holder::removeState)
    val appear = when {
        shown.keys.isEmpty() || shown.activeKey == stack.active.key -> null
        keys.size < shown.size -> transition?.pop
        else -> transition?.push
    }
    SideEffect {
        shown.keys = keys.toSet()
        shown.size = keys.size
        shown.activeKey = stack.active.key
    }
    Box(modifier) {
        val active = stack.active
        key(active.key) {
            val childModifier = Modifier.fillMaxSize()
            Box(if (appear != null) childModifier.appearTransition(appear) else childModifier) {
                holder.SaveableStateProvider(active.key) { content(active) }
            }
        }
    }
}

/** A child's key for the saveable state: Decompose's own key when it has one, else its configuration. */
private val Child.Created<*, *>.key: String get() = (this.key ?: configuration).toString()

/** What [Children] showed last, to tell a push from a pop and to forget the children that left. */
private class ShownChildren {
    var keys: Set<String> = emptySet()
    var size = 0
    var activeKey: String? = null
}

/** What the window's back sees of a Decompose root. */
private object DecomposeBackInfo : NavigationEventInfo()

/**
 * The root [ComponentContext] of the composition it is in, as Decompose's `defaultComponentContext`
 * is on other platforms:
 *
 * - its lifecycle follows the window's (`LocalLifecycleOwner`), and is destroyed when this leaves the
 *   composition;
 * - its StateKeeper is saved in the window's saved state and given back when it is made again;
 * - its InstanceKeeper is destroyed with it;
 * - its back handler takes the window's back (the Back mouse button, Cmd+[ or Alt+Left, through
 *   `navigationevent`) while a component wants it, as `childStack(handleBackButton = true)` does.
 *
 * Make the root component from it once: `val root = remember(context) { RootComponent(context) }`.
 */
@Composable
public fun rememberRootComponentContext(key: String = "raven.compose.decompose.root"): ComponentContext {
    val registry = LocalSavedStateRegistryOwner.current.savedStateRegistry
    val root = remember(key) {
        val saved = registry.consumeRestoredStateForKey(key)?.let { decodeFromSavedState(SerializableContainer.serializer(), it) }
        RootContext(StateKeeperDispatcher(saved))
    }
    // The StateKeeper is saved with the window's state.
    DisposableEffect(registry, root) {
        registry.registerSavedStateProvider(key) { encodeToSavedState(SerializableContainer.serializer(), root.stateKeeper.save()) }
        onDispose { registry.unregisterSavedStateProvider(key) }
    }
    // The lifecycle follows the window's, and ends with the composition.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, root) {
        root.follow(lifecycle.currentState)
        val observer = LifecycleEventObserver { _, _ -> root.follow(lifecycle.currentState) }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            root.destroy()
        }
    }
    // The window's back goes to Essenty while a component wants it.
    val events = LocalNavigationEventDispatcher.current
    DisposableEffect(events, root) {
        val handler = object : NavigationEventHandler<DecomposeBackInfo>(DecomposeBackInfo, isBackEnabled = root.back.isEnabled) {
            override fun onBackCompleted() {
                root.back.back()
            }
        }
        val listener: (Boolean) -> Unit = { handler.isBackEnabled = it }
        root.back.addEnabledChangedListener(listener)
        events?.addHandler(handler)
        onDispose {
            root.back.removeEnabledChangedListener(listener)
            handler.remove()
        }
    }
    return root.context
}

/** The parts of a root context, kept together for the composition's life. */
private class RootContext(val stateKeeper: StateKeeperDispatcher) {
    val lifecycle = LifecycleRegistry()
    val instances = InstanceKeeperDispatcher()
    val back = BackDispatcher()
    val context: ComponentContext = DefaultComponentContext(lifecycle, stateKeeper, instances, back)
    private var destroyed = false

    /** Moves Essenty's lifecycle to the window's state. */
    fun follow(state: AndroidxLifecycle.State) {
        if (destroyed) return
        when (state) {
            AndroidxLifecycle.State.DESTROYED -> destroy()
            AndroidxLifecycle.State.INITIALIZED -> Unit
            AndroidxLifecycle.State.CREATED -> {
                lifecycle.create()
                if (lifecycle.state >= com.arkivanov.essenty.lifecycle.Lifecycle.State.STARTED) {
                    lifecycle.pause()
                    lifecycle.stop()
                }
            }
            AndroidxLifecycle.State.STARTED -> {
                if (lifecycle.state == com.arkivanov.essenty.lifecycle.Lifecycle.State.RESUMED) lifecycle.pause() else lifecycle.start()
            }
            AndroidxLifecycle.State.RESUMED -> lifecycle.resume()
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        lifecycle.destroy()
        instances.destroy()
    }
}
