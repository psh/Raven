package raven.compose.navigation3

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.navigation3.runtime.NavEntry
import raven.compose.foundation.VerticalDivider
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.width
import raven.compose.ui.Modifier
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

/**
 * compose-raven's two-pane scene (Compose's needs Compose UI): when the window is at least
 * [minWidthForTwoPanes] wide, the last entry marked [listPane] and the [detailPane] entry after it
 * side by side, the list [listPaneWidth] wide; a list alone has an empty detail pane beside it.
 * Narrower, or for other entries, it declines, and the next strategy shows them one at a time.
 */
public class ListDetailSceneStrategy<T : Any>(
    private val minWidthForTwoPanes: Dp = 600.dp,
    private val listPaneWidth: Dp = 300.dp,
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (windowWidth < minWidthForTwoPanes) return null
        val last = entries.last()
        val (list, detail) = when {
            last.metadata[PANE_KEY] == Pane.List -> last to null
            last.metadata[PANE_KEY] == Pane.Detail && entries.size >= 2 && entries[entries.lastIndex - 1].metadata[PANE_KEY] == Pane.List ->
                entries[entries.lastIndex - 1] to last
            else -> return null
        }
        // Keyed by the list: a detail shown in place of another is the same scene.
        val shown = listOfNotNull(list, detail)
        return ListDetailScene(ListDetailKey(list.contentKey), list, detail, entries.dropLast(1), listPaneWidth, shown)
    }

    internal enum class Pane { List, Detail }

    public companion object {
        internal const val PANE_KEY: String = "raven.compose.navigation3.pane"

        /** The metadata of a list entry: shown with the detail after it on a wide window. */
        public fun listPane(): Map<String, Any> = mapOf(PANE_KEY to Pane.List)

        /** The metadata of a detail entry: shown beside the list before it on a wide window. */
        public fun detailPane(): Map<String, Any> = mapOf(PANE_KEY to Pane.Detail)
    }
}

private data class ListDetailKey(val list: Any)

/** A list entry and its detail, side by side. */
public class ListDetailScene<T : Any> internal constructor(
    override val key: Any,
    public val list: NavEntry<T>,
    public val detail: NavEntry<T>?,
    override val previousEntries: List<NavEntry<T>>,
    private val listPaneWidth: Dp,
    override val entries: List<NavEntry<T>>,
) : Scene<T> {
    override val content: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(listPaneWidth).fillMaxHeight()) { list.Content() }
            VerticalDivider(Modifier.fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight()) { detail?.let { key(it.contentKey) { it.Content() } } }
        }
    }
}
