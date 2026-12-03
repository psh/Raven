package raven.compose.navigation3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntry
import raven.compose.foundation.Dock
import raven.compose.foundation.DockArea
import raven.compose.foundation.DockFloatMode
import raven.compose.foundation.rememberDockAreaState
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Modifier

/**
 * Shows the entries marked [dockPanel] at the top of the back stack as the panels of one
 * `DockArea` ([movable], [tearable] and [floatMode] are its), the topmost entry's tab shown, and
 * declines when the last entry isn't docked. A tab the user picks calls [onPanelShown] with its
 * key (by default, the key moves to the top of a mutable back stack), and a panel closed calls
 * [onPanelClosed] (by default, the key is removed). Going back shows the panel below.
 */
public class DockSceneStrategy<T : Any>(
    private val movable: Boolean = true,
    private val tearable: Boolean = true,
    private val floatMode: DockFloatMode = DockFloatMode.Window,
    private val onPanelShown: ((key: T) -> Unit)? = null,
    private val onPanelClosed: ((key: T) -> Unit)? = null,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (entries.last().metadata[DOCK_KEY] !is DockSpec) return null
        val first = entries.indexOfLast { it.metadata[DOCK_KEY] !is DockSpec } + 1
        val stack = backStack
        @Suppress("UNCHECKED_CAST")
        fun keyAt(index: Int): T? = stack().getOrNull(index) as T?
        val shown: (Int) -> Unit = { index ->
            keyAt(index)?.let { key ->
                if (onPanelShown != null) {
                    onPanelShown(key)
                } else {
                    @Suppress("UNCHECKED_CAST")
                    (stack() as? MutableList<T>)?.let { keys -> if (keys.lastOrNull() != key && keys.remove(key)) keys.add(key) }
                }
            }
        }
        val closed: (Int) -> Unit = { index ->
            keyAt(index)?.let { key ->
                @Suppress("UNCHECKED_CAST")
                if (onPanelClosed != null) onPanelClosed(key) else (stack() as? MutableList<T>)?.remove(key)
            }
        }
        val panels = (first until entries.size).map { it to entries[it] }
        return DockScene(DockSceneKey, panels, entries.dropLast(1), movable, tearable, floatMode, shown, closed)
    }

    public companion object {
        internal const val DOCK_KEY: String = "raven.compose.navigation3.dock"

        /** The metadata of an entry shown as a dock panel titled [title] (null: its content key), first docked as [initialDock] says. */
        public fun dockPanel(initialDock: Dock = Dock.Tab(), title: String? = null): Map<String, Any> = mapOf(DOCK_KEY to DockSpec(initialDock, title))
    }
}

internal data class DockSpec(val initialDock: Dock, val title: String?)

/** One scene for every docked run: the area stays as entries come and go. */
private object DockSceneKey

/** The docked entries, each a panel of one `DockArea`, by their places in the back stack. */
public class DockScene<T : Any> internal constructor(
    override val key: Any,
    private val panels: List<Pair<Int, NavEntry<T>>>,
    override val previousEntries: List<NavEntry<T>>,
    private val movable: Boolean,
    private val tearable: Boolean,
    private val floatMode: DockFloatMode,
    private val onShown: (Int) -> Unit,
    private val onClosed: (Int) -> Unit,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = panels.map { it.second }

    override val content: @Composable () -> Unit = {
        val state = rememberDockAreaState()
        val names = panels.map { (_, entry) -> entry.contentKey.toString() }
        val top = names.last()
        // The tabs shown after the last change: one newly shown that isn't the top is one the user picked.
        val seen = remember { HashSet<String>() }
        state.onUserChange = {
            val now = names.filter { state.isPanelShown(it) }.toSet()
            val picked = now.firstOrNull { it !in seen && it != top }
            seen.clear()
            seen += now
            picked?.let { onShown(panels[names.indexOf(it)].first) }
        }
        DockArea(state, Modifier.fillMaxSize(), movable, tearable, floatMode) {
            for ((i, pair) in panels.withIndex()) {
                val (place, entry) = pair
                val spec = entry.metadata[DockSceneStrategy.DOCK_KEY] as DockSpec
                key(entry.contentKey) {
                    Panel(names[i], spec.title ?: names[i], spec.initialDock, onClose = { onClosed(place) }) { entry.Content() }
                }
            }
        }
        LaunchedEffect(top) {
            state.showPanel(top)
            seen.clear()
            seen += names.filter { state.isPanelShown(it) }
        }
    }
}
