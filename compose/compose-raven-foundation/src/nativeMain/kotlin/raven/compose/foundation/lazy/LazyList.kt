package raven.compose.foundation.lazy

import raven.compose.ui.PaddingValues
import raven.compose.ui.unit.IntOffset
import raven.compose.animation.core.AnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import kotlinx.coroutines.awaitCancellation
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.HorizontalScroll
import raven.compose.foundation.layout.Spacer
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.width
import raven.compose.foundation.layout.VerticalScroll
import raven.compose.ui.Alignment
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.R_WIDGET_OVERLAY
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.offset
import raven.compose.foundation.layout.size
import raven.compose.ui.splitAroundWidget
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.ui.ChildKind
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.unit.dp

/** What an item of a [LazyColumn] or [LazyRow] is composed in. */
public interface LazyItemScope {
    /**
     * Animates the item as Compose's `animateItem`: it glides from its old place when it moves
     * (with [placementSpec]), fades in when inserted ([fadeInSpec]) and out when removed
     * ([fadeOutSpec]), kept composed meanwhile and taking no input; a null spec turns its part off.
     * Over Raven's render transform and opacity; only items composed near the view animate.
     */
    public fun Modifier.animateItem(
        fadeInSpec: AnimationSpec<Float>? = DefaultItemFadeSpec,
        placementSpec: AnimationSpec<IntOffset>? = DefaultItemPlacementSpec,
        fadeOutSpec: AnimationSpec<Float>? = DefaultItemFadeSpec,
    ): Modifier = this

    /**
     * [fraction] of the list's width, as Compose's: in a [LazyRow] that share of the viewport along
     * it, in a [LazyColumn] of its width across. From the list's size read each frame.
     */
    public fun Modifier.fillParentMaxWidth(fraction: Float = 1f): Modifier = this then parentFraction(this@LazyItemScope, fraction, horizontal = true)

    /** [fraction] of the list's height, as [fillParentMaxWidth]: in a [LazyColumn], one screenful at 1. */
    public fun Modifier.fillParentMaxHeight(fraction: Float = 1f): Modifier = this then parentFraction(this@LazyItemScope, fraction, horizontal = false)

    /** [fraction] of the list's width and height. */
    public fun Modifier.fillParentMaxSize(fraction: Float = 1f): Modifier =
        this then parentFraction(this@LazyItemScope, fraction, horizontal = true) then parentFraction(this@LazyItemScope, fraction, horizontal = false)
}

/**
 * That share of the list's size on one axis, from its state's measured size; before the list is
 * measured (or for a sticky header, whose scope doesn't know the list) it fills its item instead.
 */
private fun parentFraction(scope: LazyItemScope, fraction: Float, horizontal: Boolean): Modifier {
    require(fraction in 0f..1f) { "fraction must be from 0 to 1, not $fraction" }
    val state = (scope as? AnimatedItemScope)?.animator?.listState
    val size = if (horizontal) state?.listWidth else state?.listHeight
    return when {
        size != null && size > 0f -> if (horizontal) Modifier.width((size * fraction).dp) else Modifier.height((size * fraction).dp)
        horizontal -> Modifier.fillMaxWidth()
        else -> Modifier.fillMaxHeight()
    }
}

private object LazyItemScopeInstance : LazyItemScope

/** The scope of an item of a list whose items can animate. */
private class AnimatedItemScope(val animator: LazyItemAnimator, val key: Any, val vertical: Boolean) : LazyItemScope {
    override fun Modifier.animateItem(
        fadeInSpec: AnimationSpec<Float>?,
        placementSpec: AnimationSpec<IntOffset>?,
        fadeOutSpec: AnimationSpec<Float>?,
    ): Modifier = this.then(animator.modifier(key, ItemSpecs(fadeInSpec, placementSpec, fadeOutSpec), vertical))
}

/**
 * The DSL of [LazyColumn] and [LazyRow]: the items, in order. A `contentType` is accepted, for
 * Compose's code, and ignored: Raven has no compositions to reuse between items of one type.
 */
public interface LazyListScope {
    /** One item. A [key] keeps it, and what it holds, when the items around it change. */
    public fun item(key: Any? = null, contentType: Any? = null, content: @Composable LazyItemScope.() -> Unit)

    /**
     * A header that sticks to the start of the viewport while its section is scrolled through,
     * until the next header pushes it out, as Compose's `stickyHeader`.
     */
    public fun stickyHeader(key: Any? = null, contentType: Any? = null, content: @Composable LazyItemScope.() -> Unit)

    /** [count] items, each composed by [itemContent] with its index. */
    public fun items(
        count: Int,
        key: ((index: Int) -> Any)? = null,
        contentType: (index: Int) -> Any? = { null },
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    )
}

/** An item for each of [items]. */
public inline fun <T> LazyListScope.items(
    items: List<T>,
    noinline key: ((item: T) -> Any)? = null,
    crossinline contentType: (item: T) -> Any? = { null },
    crossinline itemContent: @Composable LazyItemScope.(item: T) -> Unit,
): Unit {
    // A state list is read as it is now (its immutable snapshot, without copying): the items made
    // from it keep their data, as a removed item's ghost does while it fades.
    val list = if (items is SnapshotStateList<T>) items.toList() else items
    items(list.size, key?.let { { index: Int -> it(list[index]) } }, { contentType(list[it]) }) { itemContent(list[it]) }
}

/** An item for each of [items], with its index. */
public inline fun <T> LazyListScope.itemsIndexed(
    items: List<T>,
    noinline key: ((index: Int, item: T) -> Any)? = null,
    crossinline contentType: (index: Int, item: T) -> Any? = { _, _ -> null },
    crossinline itemContent: @Composable LazyItemScope.(index: Int, item: T) -> Unit,
): Unit {
    val list = if (items is SnapshotStateList<T>) items.toList() else items
    items(list.size, key?.let { { index: Int -> it(index, list[index]) } }, { contentType(it, list[it]) }) { itemContent(it, list[it]) }
}

/** [count] items from [start], as one call of the DSL gave them. */
private class LazyInterval(
    val start: Int,
    val count: Int,
    val key: ((index: Int) -> Any)?,
    val content: @Composable LazyItemScope.(index: Int) -> Unit,
)

/**
 * The items [content] declares, as intervals rather than an object each, so ten thousand of them
 * cost little; each item's key (its place without one) and its index by key.
 */
internal class LazyListItems(content: LazyListScope.() -> Unit, near: Int = 0) : LazyListScope {
    private val intervals = ArrayList<LazyInterval>()

    var count: Int = 0
        private set

    /** The indices of the sticky headers, in order. */
    val headers = ArrayList<Int>()

    fun isHeader(index: Int): Boolean = headers.binarySearch(index) >= 0

    override fun stickyHeader(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        headers += count
        item(key, contentType, content)
    }

    override fun item(key: Any?, contentType: Any?, content: @Composable LazyItemScope.() -> Unit) {
        intervals += LazyInterval(count, 1, key?.let { k -> { _: Int -> k } }) { content() }
        count++
    }

    override fun items(
        count: Int,
        key: ((index: Int) -> Any)?,
        contentType: (index: Int) -> Any?,
        itemContent: @Composable LazyItemScope.(index: Int) -> Unit,
    ) {
        require(count >= 0) { "count must not be negative, not $count" }
        if (count == 0) return
        intervals += LazyInterval(this.count, count, key, itemContent)
        this.count += count
    }

    private val indexOfKey = HashMap<Any, Int>()

    /**
     * The items whose keys are known, as Compose's `NearestRangeKeyIndexMap` knows them: a range of
     * blocks around [near] (the first item in view), so a list of a hundred thousand items asks for a
     * few hundred keys, and the list makes new items when the view leaves the range's middle block.
     */
    val keyRange: IntRange

    // The keys of [keyRange] as they were when these items were made: an app's list can change under
    // them (an item removed) before the frame that composes the new ones, and the state still asks.
    private val keyAt: Array<Any>

    init {
        content()
        keyRange = nearRange(near, count)
        keyAt = Array(keyRange.last - keyRange.first + 1) { liveKeyOf(keyRange.first + it) }
        keyAt.forEachIndexed { i, key ->
            require(indexOfKey.put(key, keyRange.first + i) == null) { "the key $key is used by two items: keys must be unique" }
        }
    }

    private fun intervalOf(index: Int): LazyInterval {
        var low = 0
        var high = intervals.size - 1
        while (low < high) {
            val mid = (low + high + 1) / 2
            if (intervals[mid].start <= index) low = mid else high = mid - 1
        }
        return intervals[low]
    }

    /**
     * The item's key, or its place when the DSL gave none: as it was when these items were made in
     * [keyRange], asked of the app outside it.
     */
    fun keyOf(index: Int): Any = if (index in keyRange) keyAt[index - keyRange.first] else liveKeyOf(index)

    /** The item's key when it is in [keyRange], without asking the app; null outside it. */
    fun keyNear(index: Int): Any? = if (index in keyRange) keyAt[index - keyRange.first] else null

    private fun liveKeyOf(index: Int): Any {
        val interval = intervalOf(index)
        return interval.key?.invoke(index - interval.start) ?: PlaceKey(index)
    }

    /** The index of [key] in [keyRange]; null for a key outside it, or not in the list. */
    fun indexOf(key: Any): Int? = indexOfKey[key]

    @Composable
    fun Content(index: Int, scope: LazyItemScope = LazyItemScopeInstance) {
        val interval = intervalOf(index)
        interval.content(scope, index - interval.start)
    }
}

/** The keys a lazy list knows come in blocks of this many items. */
internal const val LazyKeyBlock: Int = 100

/** The block [near] is in, with one block before it and one after, within [count]. */
internal fun nearRange(near: Int, count: Int): IntRange {
    if (count == 0) return IntRange.EMPTY
    val block = (near.coerceIn(0, count - 1) / LazyKeyBlock) * LazyKeyBlock
    return (block - LazyKeyBlock).coerceAtLeast(0)..(block + 2 * LazyKeyBlock - 1).coerceAtMost(count - 1)
}

/** The key of a removed item's ghost slot. */
private data class GhostKey(val key: Any)

/** Each ghost, with the position among the window's slots it goes before: the slot of the item now at its index, else the end. */
private fun ghostPositions(window: LazyWindow, ghosts: List<LazyGhost>): List<Pair<Int, LazyGhost>> = ghosts.map { ghost ->
    val position = window.slots.indexOfFirst { it is LazySlot.Item && it.index >= ghost.index }.let { if (it < 0) window.slots.size else it }
    position to ghost
}.sortedBy { it.first }

/** The key of the [n]th Spacer of a list's scroll box. */
private data class SpaceKey(val n: Int)

/**
 * Composes [window]'s slots: a Spacer for the items not composed, and each item composed in a
 * group of its key, in its Box, so when the items move the composition moves its widgets with
 * `Rwidget_move_child`. An item's `rememberSaveable` is kept by [holder] under its key while it is
 * scrolled away.
 */
@Composable
private fun LazySlots(
    vertical: Boolean,
    items: LazyListItems,
    window: LazyWindow,
    holder: SaveableStateHolder,
    stuck: StuckHeader?,
    headerContent: ((Int) -> @Composable () -> Unit)?,
    animator: LazyItemAnimator,
    ghostsBefore: List<Pair<Int, LazyGhost>>,
) {
    // An animating list's items are movable content, so a removed one keeps its composition as a
    // ghost. Each reads where its item is now from a holder the list updates while the item is in it;
    // a ghost's keeps the last.
    val moving = remember { HashMap<Any, @Composable () -> Unit>() }
    val places = remember { HashMap<Any, MutableState<Pair<LazyListItems, Int>>>() }
    val itemContent: (Int, Any) -> @Composable () -> Unit = { index, key ->
        val place = places.getOrPut(key) { mutableStateOf(items to index) }
        if (place.value.first !== items || place.value.second != index) place.value = items to index
        moving.getOrPut(key) {
            movableContentOf {
                val (where, at) = place.value
                holder.SaveableStateProvider(key) { where.Content(at, AnimatedItemScope(animator, key, vertical)) }
            }
        }
    }
    if (animator.active) {
        val inUse = window.slots.mapNotNullTo(HashSet<Any>()) { (it as? LazySlot.Item)?.index?.let(items::keyOf) }
        ghostsBefore.forEach { inUse += it.second.key }
        moving.keys.retainAll { it in inUse }
        places.keys.retainAll { it in inUse }
    }
    var ghost = 0
    var spaces = 0
    for ((position, slot) in window.slots.withIndex()) {
        while (ghost < ghostsBefore.size && ghostsBefore[ghost].first == position) {
            val removed = ghostsBefore[ghost++].second
            // A slot of no size where it was: it is drawn from there as it fades, and takes no input.
            key(GhostKey(removed.key)) { LazyItemBox(vertical, Modifier.size(0.dp)) { moving[removed.key]?.invoke() } }
        }
        // One keyed group a child, so the composition can move them among each other.
        val slotKey = when (slot) {
            is LazySlot.Space -> SpaceKey(spaces++)
            is LazySlot.Item -> items.keyOf(slot.index)
        }
        key(slotKey) {
            when (slot) {
                is LazySlot.Space -> Spacer(if (vertical) Modifier.height(slot.size.dp) else Modifier.width(slot.size.dp))
                // A stuck header is composed in the layer only: its place here is a Spacer of its size.
                is LazySlot.Item -> if (stuck?.index == slot.index) {
                    LazyItemBox(vertical) { Spacer(if (vertical) Modifier.height(stuck.size.dp) else Modifier.width(stuck.size.dp)) }
                } else if (headerContent != null && items.isHeader(slot.index)) {
                    LazyItemBox(vertical) { headerContent(slot.index)() }
                } else if (animator.active) {
                    LazyItemBox(vertical) { itemContent(slot.index, slotKey)() }
                } else {
                    holder.SaveableStateProvider(slotKey) { LazyItemBox(vertical) { items.Content(slot.index, AnimatedItemScope(animator, slotKey, vertical)) } }
                }
            }
        }
    }
    while (ghost < ghostsBefore.size) {
        val removed = ghostsBefore[ghost++].second
        key(GhostKey(removed.key)) { LazyItemBox(vertical, Modifier.size(0.dp)) { moving[removed.key]?.invoke() } }
    }
}

/** A list over [state]: its items, read again whenever [content] reads state that changes, and its window. */
@Composable
private fun LazyList(
    vertical: Boolean,
    state: LazyListState,
    spacing: Float,
    content: LazyListScope.() -> Unit,
    modifier: Modifier,
    scroll: @Composable (Modifier, @Composable () -> Unit) -> Unit,
) {
    val latest = rememberUpdatedState(content)
    // New items only when the view leaves the middle block of the range whose keys they know.
    val near by remember { derivedStateOf { state.firstVisibleItemIndex / LazyKeyBlock * LazyKeyBlock } }
    val items by remember { derivedStateOf { LazyListItems(latest.value, near) } }
    val holder = rememberSaveableStateHolder()
    val owner = remember { Any() }
    val window = state.windowFor(items, spacing)
    val animator = remember { LazyItemAnimator() }
    // The animations run in this effect's scope, which lives as long as the list.
    LaunchedEffect(animator) {
        animator.scope = this
        awaitCancellation()
    }
    state.onPlaced = animator::placed
    animator.listState = state
    // The ghosts of removed items go before the slot of the item now at their index (or last).
    val windowKeys = window.slots.mapNotNull { (it as? LazySlot.Item)?.let { slot -> items.keyOf(slot.index) to slot.index } }.toMap()
    val ghostsBefore = ghostPositions(window, animator.ghostsFor(items, windowKeys))
    SideEffect {
        state.composed(owner, items, window, spacing, ghostsBefore.map { it.first })
        animator.composed(items, windowKeys)
    }
    DisposableEffect(state) { onDispose { state.released(owner) } }
    if (items.headers.isEmpty()) {
        scroll(modifier) { LazySlots(vertical, items, window, holder, stuck = null, headerContent = null, animator, ghostsBefore) }
        return
    }
    // A layer over the scroll box holds the header of the section in view: layout to the Box around
    // both, what identifies the list (its tag, semantics, input) to the scroll box.
    val stuck = stuckHeader(items, state)
    // Each header's content is movable content, called in the list or in the layer, so moving
    // between them keeps all its state rather than composing it afresh in each.
    val moving = remember { HashMap<Any, @Composable () -> Unit>() }
    val latestItems = rememberUpdatedState(items)
    val headerContent: (Int) -> @Composable () -> Unit = { index ->
        val key = items.keyOf(index)
        moving.getOrPut(key) {
            movableContentOf {
                val now = latestItems.value
                val at = now.indexOf(key) ?: index
                holder.SaveableStateProvider(key) { now.Content(at) }
            }
        }
    }
    val inUse = window.slots.mapNotNullTo(HashSet()) { (it as? LazySlot.Item)?.index?.takeIf(items::isHeader)?.let(items::keyOf) }
    stuck?.let { inUse += it.key }
    moving.keys.retainAll { it in inUse }
    val (outer, inner) = modifier.splitAroundWidget()
    Box(outer) {
        scroll(inner.fillMaxSize()) { LazySlots(vertical, items, window, holder, stuck, headerContent, animator, ghostsBefore) }
        if (stuck != null) {
            val push = if (vertical) Modifier.fillMaxWidth().offset(y = stuck.push.dp) else Modifier.fillMaxHeight().offset(x = stuck.push.dp)
            Box(push) { headerContent(stuck.index)() }
        }
    }
}

/** The header held at the start: its index and key, its size along the axis, and how far the next header pushes it back (≤ 0). */
private data class StuckHeader(val index: Int, val key: Any, val size: Float, val push: Float)

/**
 * The header of the section in view, once it has scrolled up to the start (the last header at or
 * before the first item in view, past its own place), pushed out by the next header as it arrives;
 * null while the section's header is in its place.
 */
private fun stuckHeader(items: LazyListItems, state: LazyListState): StuckHeader? {
    val first = state.firstVisibleItemIndex
    val header = items.headers.lastOrNull { it <= first } ?: return null
    if (header == first && state.firstVisibleItemScrollOffset <= 0) return null
    val key = items.keyOf(header)
    val size = state.sizeOf(key)
    val next = items.headers.firstOrNull { it > header }
    val nextOffset = next?.let { n -> state.layoutInfo.visibleItemsInfo.firstOrNull { it.index == n }?.offset }
    val push = if (nextOffset != null && nextOffset < size) nextOffset - size else 0f
    return StuckHeader(header, key, size, push.toFloat())
}

/**
 * The internal Box each item is in, as each item of Compose's lazy layouts is a node of its own:
 * where it starts is where the item starts, for [LazyListState]. It fills the list across.
 */
private val LazyItemWidget = WidgetDescriptor("LazyItem", R_WIDGET_OVERLAY, ChildKind.Many, role = R_ROLE_NONE)

@Composable
private fun LazyItemBox(vertical: Boolean, modifier: Modifier? = null, content: @Composable () -> Unit) {
    RavenWidget(LazyItemWidget, modifier ?: if (vertical) Modifier.fillMaxWidth() else Modifier.fillMaxHeight(), {
        bind(PanelLayout.Box)
    }) { content() }
}

/** The key of an item given none: its place, which can't be equal to a key the app gives. */
private data class PlaceKey(val index: Int)

/**
 * A scrolling column of the items [content] declares, with Compose's DSL: `items(list, key = { it.id })
 * { item -> }`. [state] holds its position. Only the items in view are composed, and one past each
 * edge, so a list of thousands of rows is cheap: an item scrolled away is disposed, its `remember`
 * lost and its `rememberSaveable` kept under its key. Items are measured once composed; one never
 * measured counts as the average of those that were. For rows of text only, Raven's
 * [raven.compose.foundation.ListView] draws them without a widget each.
 */
@Composable
public fun LazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: LazyListScope.() -> Unit,
) {
    state.padding(contentPadding.top.value, contentPadding.bottom.value)
    LazyList(vertical = true, state, verticalArrangement.spacing.value, content, modifier) { scrollModifier, slots ->
        VerticalScroll(scrollModifier, state, verticalArrangement, horizontalAlignment, contentPadding) { slots() }
    }
}

/** A scrolling row of the items [content] declares, as [LazyColumn] is a column. */
@Composable
public fun LazyRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: LazyListScope.() -> Unit,
) {
    state.padding(contentPadding.start.value, contentPadding.end.value)
    LazyList(vertical = false, state, horizontalArrangement.spacing.value, content, modifier) { scrollModifier, slots ->
        HorizontalScroll(scrollModifier, state, horizontalArrangement, verticalAlignment, contentPadding) { slots() }
    }
}
