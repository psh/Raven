package raven.compose.navigation3

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import raven.compose.ui.Window
import raven.compose.ui.rememberWindowState
import raven.compose.ui.unit.DpSize

/**
 * Shows an entry whose metadata is [window]'s in a `Window` of its own, over the scenes under it,
 * and declines for any other: put it before the strategy of the other entries. Windows stack, each
 * over the one opened before it; closing one goes back until its entry is gone, so the windows
 * opened after it close with it.
 */
public class WindowSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val entry = entries.last()
        val spec = entry.metadata[WINDOW_KEY] as? WindowSpec ?: return null
        val index = entries.lastIndex
        val size = backStackSize
        val back = onBack
        // Back until the stack no longer reaches the entry: its window, and the newer ones, close.
        val close = { repeat((size() - index).coerceAtLeast(0)) { back() } }
        return WindowScene(entry.contentKey, entry, entries.dropLast(1), entries.dropLast(1), spec.title, spec.size, close)
    }

    public companion object {
        internal const val WINDOW_KEY: String = "raven.compose.navigation3.window"

        /** The metadata of an entry shown in a window titled [title], [size] at first (null: Raven's). */
        public fun window(title: String, size: DpSize? = null): Map<String, Any> = mapOf(WINDOW_KEY to WindowSpec(title, size))
    }
}

internal data class WindowSpec(val title: String, val size: DpSize?)

/** An entry in a `Window` of its own, over the scenes of [overlaidEntries]. */
public class WindowScene<T : Any>(
    override val key: Any,
    public val entry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
    private val title: String,
    private val size: DpSize?,
    private val onCloseRequest: () -> Unit,
) : OverlayScene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)
    override val content: @Composable () -> Unit = {
        val state = if (size == null) rememberWindowState() else rememberWindowState(size = size)
        Window(onCloseRequest = onCloseRequest, state = state, title = title) { entry.Content() }
    }
}
