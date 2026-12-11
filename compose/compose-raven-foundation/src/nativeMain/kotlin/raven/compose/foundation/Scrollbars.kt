package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import raven.compose.foundation.lazy.LazyListState
import raven.compose.foundation.lazy.grid.LazyGridState
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.graphics.Shape
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

// Compose for Desktop's scrollbar API. Every Raven ScrollBox draws its own scrollbars, so these
// compile and draw nothing: where code puts a scrollbar beside its list, the user sees Raven's,
// one bar (spec section 6, Scrolling and lazy lists).

/** What a scrollbar reads of the scrollable it stands beside, as Compose's. */
public interface ScrollbarAdapter

private class StateAdapter(@Suppress("unused") val state: Any) : ScrollbarAdapter

/** An adapter for a `verticalScroll` or `VerticalScroll` state. */
@Composable
public fun rememberScrollbarAdapter(scrollState: ScrollState): ScrollbarAdapter = remember(scrollState) { StateAdapter(scrollState) }

/** An adapter for a lazy list's state. */
@Composable
public fun rememberScrollbarAdapter(scrollState: LazyListState): ScrollbarAdapter = remember(scrollState) { StateAdapter(scrollState) }

/** An adapter for a lazy grid's state. */
@Composable
public fun rememberScrollbarAdapter(scrollState: LazyGridState): ScrollbarAdapter = remember(scrollState) { StateAdapter(scrollState) }

/** How a scrollbar looks, as Compose's; Raven's bars follow the theme instead. */
@Immutable
public data class ScrollbarStyle(
    val minimalHeight: Dp,
    val thickness: Dp,
    val shape: Shape,
    val hoverDurationMillis: Int,
    val unhoverColor: Color,
    val hoverColor: Color,
)

/** Compose's default look, for code that copies it. */
public fun defaultScrollbarStyle(): ScrollbarStyle = ScrollbarStyle(
    minimalHeight = 16.dp,
    thickness = 8.dp,
    shape = RoundedCornerShape(4.dp),
    hoverDurationMillis = 300,
    unhoverColor = Color.Black.copy(alpha = 0.12f),
    hoverColor = Color.Black.copy(alpha = 0.50f),
)

/** The scrollbar style below, as Compose's. */
public val LocalScrollbarStyle: ProvidableCompositionLocal<ScrollbarStyle> = staticCompositionLocalOf { defaultScrollbarStyle() }

/** Compose's vertical scrollbar: draws nothing, as the ScrollBox it stands beside draws its own. */
@Composable
@Suppress("UNUSED_PARAMETER")
public fun VerticalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    reverseLayout: Boolean = false,
    style: ScrollbarStyle = LocalScrollbarStyle.current,
) {
}

/** Compose's horizontal scrollbar: draws nothing, as [VerticalScrollbar]. */
@Composable
@Suppress("UNUSED_PARAMETER")
public fun HorizontalScrollbar(
    adapter: ScrollbarAdapter,
    modifier: Modifier = Modifier,
    reverseLayout: Boolean = false,
    style: ScrollbarStyle = LocalScrollbarStyle.current,
) {
}
