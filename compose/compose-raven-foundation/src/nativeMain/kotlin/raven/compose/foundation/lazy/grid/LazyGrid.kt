@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation.lazy.grid

import raven.compose.animation.core.AnimationSpec
import raven.compose.foundation.lazy.LazyRow
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.Column
import kotlinx.coroutines.awaitCancellation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_rect
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.sizeIn
import raven.compose.foundation.layout.width
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.LazyListState
import raven.compose.ui.PaddingValues
import raven.compose.ui.ChildKind
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.cinterop.R_WIDGET_OVERLAY
import raven.compose.ui.WidgetFollower
import raven.compose.ui.splitAroundWidget
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.roundToInt

// The lazy grid (section 8, Lazy grids): a lazy list of lines, each a row of cells, so it shares the
// list's window, its keys near the view and its sizes cached by key.

/** How a [LazyVerticalGrid] makes its columns, as Compose's `GridCells`. */
public sealed interface GridCells {
    /** [count] columns of one width, sharing the grid's width. */
    public data class Fixed(val count: Int) : GridCells {
        init {
            require(count > 0) { "a grid has one column at least, not $count" }
        }
    }

    /** As many columns as fit, each at least [minSize] wide, sharing the grid's width. */
    public data class Adaptive(val minSize: Dp) : GridCells {
        init {
            require(minSize.value > 0f) { "a column is wider than 0, not $minSize" }
        }
    }

    /** As many columns of [size] as fit. */
    public data class FixedSize(val size: Dp) : GridCells {
        init {
            require(size.value > 0f) { "a column is wider than 0, not $size" }
        }
    }
}

/** The columns in [width] dp with [gap] dp between them: their count, and a column's width (null before the width is known). */
internal fun GridCells.layout(width: Float, gap: Float): Pair<Int, Float?> {
    fun fitting(size: Float) = floor((width + gap) / (size + gap)).toInt().coerceAtLeast(1)
    val count = when (this) {
        is GridCells.Fixed -> count
        is GridCells.Adaptive -> if (width > 0f) fitting(minSize.value) else 1
        is GridCells.FixedSize -> if (width > 0f) fitting(size.value) else 1
    }
    if (width <= 0f) return count to null
    val cell = if (this is GridCells.FixedSize) size.value else ((width - gap * (count - 1)) / count).coerceAtLeast(0f)
    return count to cell
}

/** How many columns an item takes, as Compose's `GridItemSpan`. */
@Immutable
public class GridItemSpan internal constructor(private val packed: Long) {
    /** The columns it takes. */
    public val currentLineSpan: Int get() = packed.toInt()

    override fun equals(other: Any?): Boolean = other is GridItemSpan && other.packed == packed
    override fun hashCode(): Int = packed.hashCode()
    override fun toString(): String = "GridItemSpan($currentLineSpan)"
}

/** An item taking [currentLineSpan] columns: at least 1, at most the line's. */
public fun GridItemSpan(currentLineSpan: Int): GridItemSpan {
    require(currentLineSpan > 0) { "an item spans one column at least, not $currentLineSpan" }
    return GridItemSpan(currentLineSpan.toLong())
}

/** What a span lambda knows: the columns of a line, and how many are left in the current one. */
public interface LazyGridItemSpanScope {
    public val maxLineSpan: Int
    public val maxCurrentLineSpan: Int
}

/** What an item of a lazy grid is composed in. */
public interface LazyGridItemScope {
    /**
     * Animates the item as Compose's `animateItem`: it glides from its old place when it moves (to
     * another line too) and fades in when inserted; a null spec turns its part off. In a grid, a
     * removed item goes at once: [fadeOutSpec] is accepted for Compose's code.
     */
    public fun Modifier.animateItem(
        fadeInSpec: AnimationSpec<Float>? = DefaultGridFadeSpec,
        placementSpec: AnimationSpec<IntOffset>? = DefaultGridPlacementSpec,
        fadeOutSpec: AnimationSpec<Float>? = DefaultGridFadeSpec,
    ): Modifier = this
}

private object LazyGridItemScopeInstance : LazyGridItemScope

private class GridItemScopeImpl(val animator: GridItemAnimator, val key: Any) : LazyGridItemScope {
    override fun Modifier.animateItem(
        fadeInSpec: AnimationSpec<Float>?,
        placementSpec: AnimationSpec<IntOffset>?,
        fadeOutSpec: AnimationSpec<Float>?,
    ): Modifier = this.then(animator.modifier(key, fadeInSpec, placementSpec))
}

/**
 * The DSL of [LazyVerticalGrid]: the items, in order, as `LazyListScope`'s, each taking one column
 * or the columns its `span` gives. A `contentType` is accepted and ignored.
 */
public interface LazyGridScope {
    /** One item. A [key] keeps it, and what it holds, when the items around it change. */
    public fun item(
        key: Any? = null,
        span: (LazyGridItemSpanScope.() -> GridItemSpan)? = null,
        contentType: Any? = null,
        content: @Composable LazyGridItemScope.() -> Unit,
    )

    /** [count] items, each composed by [itemContent] with its index. */
    public fun items(
        count: Int,
        key: ((index: Int) -> Any)? = null,
        span: (LazyGridItemSpanScope.(index: Int) -> GridItemSpan)? = null,
        contentType: (index: Int) -> Any? = { null },
        itemContent: @Composable LazyGridItemScope.(index: Int) -> Unit,
    )
}

/** An item for each of [items]. */
public inline fun <T> LazyGridScope.items(
    items: List<T>,
    noinline key: ((item: T) -> Any)? = null,
    noinline span: (LazyGridItemSpanScope.(item: T) -> GridItemSpan)? = null,
    crossinline contentType: (item: T) -> Any? = { null },
    crossinline itemContent: @Composable LazyGridItemScope.(item: T) -> Unit,
) {
    val list = if (items is SnapshotStateList<T>) items.toList() else items
    items(
        list.size,
        key?.let { { index: Int -> it(list[index]) } },
        span?.let { { index: Int -> it(this, list[index]) } },
        { contentType(list[it]) },
    ) { itemContent(list[it]) }
}

/** An item for each of [items], with its index. */
public inline fun <T> LazyGridScope.itemsIndexed(
    items: List<T>,
    noinline key: ((index: Int, item: T) -> Any)? = null,
    noinline span: (LazyGridItemSpanScope.(index: Int, item: T) -> GridItemSpan)? = null,
    crossinline contentType: (index: Int, item: T) -> Any? = { _, _ -> null },
    crossinline itemContent: @Composable LazyGridItemScope.(index: Int, item: T) -> Unit,
) {
    val list = if (items is SnapshotStateList<T>) items.toList() else items
    items(
        list.size,
        key?.let { { index: Int -> it(index, list[index]) } },
        span?.let { { index: Int -> it(this, index, list[index]) } },
        { contentType(it, list[it]) },
    ) { itemContent(it, list[it]) }
}

/** [count] items from [start], as one call of the DSL gave them. */
private class GridInterval(
    val start: Int,
    val count: Int,
    val key: ((Int) -> Any)?,
    val span: (LazyGridItemSpanScope.(Int) -> GridItemSpan)?,
    val content: @Composable LazyGridItemScope.(Int) -> Unit,
)

/** The items a grid's DSL declares, as intervals: their keys, spans and content by index, asked for when needed. */
internal class LazyGridContent(content: LazyGridScope.() -> Unit) : LazyGridScope {
    private val intervals = ArrayList<GridInterval>()

    var count: Int = 0
        private set

    /** Whether any item gave a span: the lines are then worked out item by item. */
    var hasSpans: Boolean = false
        private set

    init {
        content()
    }

    override fun item(key: Any?, span: (LazyGridItemSpanScope.() -> GridItemSpan)?, contentType: Any?, content: @Composable LazyGridItemScope.() -> Unit) {
        intervals += GridInterval(count, 1, key?.let { k -> { _: Int -> k } }, span?.let { s -> { _: Int -> s() } }) { content() }
        if (span != null) hasSpans = true
        count++
    }

    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        span: (LazyGridItemSpanScope.(index: Int) -> GridItemSpan)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyGridItemScope.(index: Int) -> Unit,
    ) {
        require(count >= 0) { "count must not be negative, not $count" }
        if (count == 0) return
        intervals += GridInterval(this.count, count, key, span, itemContent)
        if (span != null) hasSpans = true
        this.count += count
    }

    private fun intervalOf(index: Int): GridInterval {
        var low = 0
        var high = intervals.size - 1
        while (low < high) {
            val mid = (low + high + 1) / 2
            if (intervals[mid].start <= index) low = mid else high = mid - 1
        }
        return intervals[low]
    }

    fun keyOf(index: Int): Any {
        val interval = intervalOf(index)
        return interval.key?.invoke(index - interval.start) ?: GridPlaceKey(index)
    }

    fun spanOf(index: Int, scope: LazyGridItemSpanScope): Int {
        val interval = intervalOf(index)
        val span = interval.span?.invoke(scope, index - interval.start)?.currentLineSpan ?: 1
        return span.coerceIn(1, scope.maxLineSpan)
    }

    @Composable
    fun Content(index: Int, scope: LazyGridItemScope = LazyGridItemScopeInstance) {
        val interval = intervalOf(index)
        interval.content(scope, index - interval.start)
    }
}

/** The key of an item given none: its place. */
private data class GridPlaceKey(val index: Int)

/** The key of a line: its first item's. */
private data class GridLineKey(val first: Any)

/**
 * The grid's items in lines of [columns]: without spans, [columns] items a line; with them, worked
 * out item by item once, each line's first item and the spans kept.
 */
internal class GridLines(private val content: LazyGridContent, val columns: Int) {
    private val starts: IntArray?
    private val spans: IntArray?

    init {
        if (!content.hasSpans) {
            starts = null
            spans = null
        } else {
            val lineStarts = ArrayList<Int>()
            val itemSpans = IntArray(content.count)
            var used = columns
            val scope = object : LazyGridItemSpanScope {
                override val maxLineSpan: Int get() = columns
                override val maxCurrentLineSpan: Int get() = if (used >= columns) columns else columns - used
            }
            for (index in 0 until content.count) {
                val span = content.spanOf(index, scope)
                if (used + span > columns) {
                    lineStarts += index
                    used = 0
                }
                itemSpans[index] = span
                used += span
            }
            starts = lineStarts.toIntArray()
            spans = itemSpans
        }
    }

    val count: Int = starts?.size ?: ((content.count + columns - 1) / columns)

    fun start(line: Int): Int = starts?.get(line) ?: (line * columns)

    fun end(line: Int): Int = if (line + 1 < count) start(line + 1) else content.count

    fun spanOf(index: Int): Int = spans?.get(index) ?: 1

    /** The line [index] is on. */
    fun lineOf(index: Int): Int {
        val starts = starts ?: return (index / columns).coerceAtMost((count - 1).coerceAtLeast(0))
        var low = 0
        var high = starts.size - 1
        while (low < high) {
            val mid = (low + high + 1) / 2
            if (starts[mid] <= index) low = mid else high = mid - 1
        }
        return low
    }

    fun keyOfLine(line: Int): Any = GridLineKey(content.keyOf(start(line)))
}

/** An item of a lazy grid composed and in view: its [index], [key], [row] and [column], where it is from the viewport's start, and its size, in dp. */
@Immutable
public data class LazyGridItemInfo(val index: Int, val key: Any, val row: Int, val column: Int, val offset: IntOffset, val size: IntSize)

/** Where a lazy grid's items are, as Compose's: those in view, how many there are, and the viewport, in dp down the grid. */
@Immutable
public data class LazyGridLayoutInfo(
    val visibleItemsInfo: List<LazyGridItemInfo>,
    val totalItemsCount: Int,
    val viewportStartOffset: Int,
    val viewportEndOffset: Int,
)

/** The position of a [LazyVerticalGrid], as Compose's `LazyGridState`: over the list of its lines. */
@Stable
public class LazyGridState(firstVisibleItemIndex: Int = 0, firstVisibleItemScrollOffset: Int = 0) : raven.compose.foundation.gestures.ScrollableState {
    internal val lineState = LazyListState(0, firstVisibleItemScrollOffset)
    private var pendingIndex: Int? = firstVisibleItemIndex.takeIf { it > 0 }
    internal var lines: GridLines? by mutableStateOf(null)
    internal var cellWidth: Float = 0f
    internal var gap: Float = 0f
    internal var content: LazyGridContent? = null

    /** The first item of the first line in view. */
    public val firstVisibleItemIndex: Int get() = lines?.let { it.start(lineState.firstVisibleItemIndex.coerceAtMost((it.count - 1).coerceAtLeast(0))) } ?: pendingIndex ?: 0

    /** How far that line is scrolled past, in dp. */
    public val firstVisibleItemScrollOffset: Int get() = lineState.firstVisibleItemScrollOffset

    override val canScrollForward: Boolean get() = lineState.canScrollForward
    override val canScrollBackward: Boolean get() = lineState.canScrollBackward
    override val isScrollInProgress: Boolean get() = lineState.isScrollInProgress

    /** Scrolls by [delta] dp at once, as far as the content allows, and returns how far it moved. */
    override fun dispatchRawDelta(delta: Float): Float = lineState.dispatchRawDelta(delta)

    /** Scrolls by [delta] dp with the box's glide and returns how far it moved once it settles. */
    public suspend fun animateScrollBy(delta: Float): Float = lineState.animateScrollBy(delta)

    /** Puts the line of the item at [index] at the start, [scrollOffset] dp past it. */
    public suspend fun scrollToItem(index: Int, scrollOffset: Int = 0) {
        val lines = lines ?: run {
            pendingIndex = index
            return
        }
        lineState.scrollToItem(lines.lineOf(index), scrollOffset)
    }

    /** As [scrollToItem], gliding to a line composed now. */
    public suspend fun animateScrollToItem(index: Int, scrollOffset: Int = 0) {
        val lines = lines ?: return scrollToItem(index, scrollOffset)
        lineState.animateScrollToItem(lines.lineOf(index), scrollOffset)
    }

    /** The items in view, with their rows and columns, read from the lines in view. */
    public val layoutInfo: LazyGridLayoutInfo
        get() {
            val lines = lines
            val content = content
            val info = lineState.layoutInfo
            if (lines == null || content == null) return LazyGridLayoutInfo(emptyList(), 0, info.viewportStartOffset, info.viewportEndOffset)
            val items = info.visibleItemsInfo.flatMap { line ->
                var column = 0
                (lines.start(line.index) until lines.end(line.index)).map { index ->
                    val span = lines.spanOf(index)
                    val x = (column * (cellWidth + gap)).roundToInt()
                    val width = (cellWidth * span + gap * (span - 1)).roundToInt()
                    LazyGridItemInfo(index, content.keyOf(index), line.index, column, IntOffset(x, line.offset), IntSize(width, line.size)).also { column += span }
                }
            }
            return LazyGridLayoutInfo(items, content.count, info.viewportStartOffset, info.viewportEndOffset)
        }

    /** The lines made in composition: a first item asked for before them is put at the start. */
    internal fun linesMade(lines: GridLines) {
        this.lines = lines
        pendingIndex?.let { index ->
            pendingIndex = null
            lineState.jumpTo(lines.lineOf(index), firstVisibleItemScrollOffset)
        }
    }

    public companion object {
        /** Saves the first item in view and its offset. */
        public val Saver: Saver<LazyGridState, List<Int>> = Saver(
            save = { listOf(it.firstVisibleItemIndex, it.firstVisibleItemScrollOffset) },
            restore = { LazyGridState(it[0], it[1]) },
        )
    }
}

/** A [LazyGridState], saved and restored wherever saveable state is kept. */
@Composable
public fun rememberLazyGridState(initialFirstVisibleItemIndex: Int = 0, initialFirstVisibleItemScrollOffset: Int = 0): LazyGridState =
    rememberSaveable(saver = LazyGridState.Saver) { LazyGridState(initialFirstVisibleItemIndex, initialFirstVisibleItemScrollOffset) }

/**
 * A scrolling grid of the items [content] declares, in [columns], left to right then top to bottom,
 * with Compose's DSL, as a lazy list of lines: only the lines near the view are composed. A line is
 * as tall as its tallest item, each item fills its cell, at least [minCellSize]; an item's `span`
 * takes several columns. [horizontalArrangement] and [verticalArrangement] give the gaps.
 */
@Composable
public fun LazyVerticalGrid(
    columns: GridCells,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    minCellSize: DpSize? = null,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: LazyGridScope.() -> Unit,
) {
    LazyGrid(true, columns, modifier, state, contentPadding, minCellSize, verticalArrangement.spacing.value, horizontalArrangement.spacing.value, content)
}

/**
 * A grid scrolling sideways, as [LazyVerticalGrid] scrolls down, with the axes swapped: the items in
 * [rows], top to bottom then left to right, a line as wide as its widest item.
 */
@Composable
public fun LazyHorizontalGrid(
    rows: GridCells,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    minCellSize: DpSize? = null,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyGridScope.() -> Unit,
) {
    LazyGrid(false, rows, modifier, state, contentPadding, minCellSize, horizontalArrangement.spacing.value, verticalArrangement.spacing.value, content)
}

/** A grid along [vertical] (lines down) or across: [lineGap] between lines, [cellGap] between cells in one. */
@Composable
private fun LazyGrid(
    vertical: Boolean,
    cells: GridCells,
    modifier: Modifier,
    state: LazyGridState,
    contentPadding: PaddingValues,
    minCellSize: DpSize?,
    lineGap: Float,
    cellGap: Float,
    content: LazyGridScope.() -> Unit,
) {
    val latest = rememberUpdatedState(content)
    val gridContent by remember { derivedStateOf { LazyGridContent(latest.value) } }
    val extent = remember { ExtentFollower(vertical) }
    // the cells share what the padding across leaves
    val across = if (vertical) contentPadding.start.value + contentPadding.end.value else contentPadding.top.value + contentPadding.bottom.value
    val (count, cellSize) = cells.layout((extent.extent - across).coerceAtLeast(0f), cellGap)
    val lines = remember(gridContent, count) { GridLines(gridContent, count) }
    val animator = remember { GridItemAnimator() }
    LaunchedEffect(animator) {
        animator.scope = this
        awaitCancellation()
    }
    animator.contentChanged(gridContent)
    state.content = gridContent
    state.cellWidth = cellSize ?: 0f
    state.gap = cellGap
    if (state.lines !== lines) state.linesMade(lines)
    // Layout to the Box measuring the extent, what identifies the grid to its scroll box.
    val (outer, inner) = modifier.splitAroundWidget()
    val cell: @Composable (Int) -> Unit = { index ->
        val itemKey = gridContent.keyOf(index)
        key(itemKey) {
            val span = lines.spanOf(index)
            val across = cellSize?.let { (it * span + cellGap * (span - 1)).dp }
            val size = across?.let { if (vertical) Modifier.width(it) else Modifier.height(it) } ?: Modifier
            val min = minCellSize?.let { Modifier.sizeIn(minWidth = it.width, minHeight = it.height) } ?: Modifier
            val follower = remember(itemKey) { CellFollower(animator, itemKey) }
            // The item fills its cell, as the cell's size constrains it in Compose.
            RavenWidget(CellWidget, size.then(min).then(if (vertical) Modifier.fillMaxHeight() else Modifier.fillMaxWidth()), {
                bind(PanelLayout.Fill)
                bind(follower)
            }) { gridContent.Content(index, GridItemScopeImpl(animator, itemKey)) }
        }
    }
    MeasuredBox(outer, extent) {
        if (vertical) {
            LazyColumn(inner.fillMaxSize(), state.lineState, contentPadding, verticalArrangement = Arrangement.spacedBy(lineGap.dp)) {
                items(lines.count, key = { lines.keyOfLine(it) }) { line ->
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(cellGap.dp)) {
                        for (index in lines.start(line) until lines.end(line)) cell(index)
                    }
                }
            }
        } else {
            LazyRow(inner.fillMaxSize(), state.lineState, contentPadding, horizontalArrangement = Arrangement.spacedBy(lineGap.dp)) {
                items(lines.count, key = { lines.keyOfLine(it) }) { line ->
                    Column(Modifier.fillMaxHeight(), Arrangement.spacedBy(cellGap.dp)) {
                        for (index in lines.start(line) until lines.end(line)) cell(index)
                    }
                }
            }
        }
    }
}

/** Follows its widget's width (or, across a horizontal grid, its height) once a frame. */
private class ExtentFollower(private val vertical: Boolean) : WidgetFollower {
    var extent by mutableFloatStateOf(0f)

    private fun read(widget: Rid): Float = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_get_rect(widget, null, null, w.ptr, h.ptr)
        if (vertical) w.value else h.value
    }

    override fun attach(widget: Rid) {}

    override fun follow(widget: Rid) {
        val now = read(widget)
        if (now != extent) extent = now
    }

    override fun isSettling(widget: Rid): Boolean = read(widget) != extent

    override fun detach(widget: Rid) {}
}

@Composable
private fun MeasuredBox(modifier: Modifier, follower: ExtentFollower, content: @Composable () -> Unit) {
    RavenWidget(MeasuredWidget, modifier, {
        bind(PanelLayout.Box)
        bind(follower)
    }) { content() }
}

private val CellWidget = WidgetDescriptor("LazyGridCell", R_WIDGET_OVERLAY, ChildKind.Many)

private val MeasuredWidget = WidgetDescriptor("LazyVerticalGrid", R_WIDGET_OVERLAY, ChildKind.Many)
