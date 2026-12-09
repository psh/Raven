package raven.compose.foundation

import raven.cinterop.Rtile_view_set_section_folded
import raven.compose.ui.setTileViewSections
import raven.compose.ui.TileViewSectionToggled
import raven.compose.ui.TileViewSection
import raven.compose.ui.TileViewFoldedSections
import raven.compose.ui.TileSectionValue
import raven.cinterop.Rtile_view_set_icon_width
import raven.cinterop.R_TOUCH_LONG_PRESS_CLICK
import raven.cinterop.R_TOUCH_LONG_PRESS_DRAG
import raven.cinterop.Rwidget_set_touch_long_press
import raven.cinterop.Rtile_view_get_item_at
import raven.cinterop.Rtile_view_set_drag_type
import raven.cinterop.Rtile_view_get_selection
import raven.cinterop.Rtile_view_get_selection_count
import raven.compose.ui.TileViewDragOut
import raven.compose.ui.bindRegistered
import raven.compose.ui.draganddrop.ExternalDragData
import raven.compose.ui.draganddrop.startExternalDrag
import raven.cinterop.Rtile_view_set_drop_highlight
import raven.compose.ui.draganddrop.DragContent
import raven.compose.ui.draganddrop.registerDragSource
import raven.compose.ui.draganddrop.unregisterDragSource
import raven.compose.ui.geometry.Offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_TILE_VIEW
import raven.cinterop.Rid
import raven.cinterop.Rtile_view_clear_selection
import raven.cinterop.Rtile_view_refresh
import raven.cinterop.Rtile_view_scroll_to
import raven.cinterop.Rtile_view_set_empty_text
import raven.cinterop.Rtile_view_set_selected
import raven.cinterop.Rtile_view_set_tile_size
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwidget_set_attribute
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.TileItemValue
import raven.compose.ui.TileViewActivated
import raven.compose.ui.TileViewContext
import raven.compose.ui.TileViewItem
import raven.compose.ui.TileViewSelection
import raven.compose.ui.TileViewSelectionChanged
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.painter.TextureRegion
import raven.compose.ui.rememberErrorReporter
import raven.compose.ui.setTileViewItems
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp

private val TileViewWidget = WidgetDescriptor(
    "TileView", R_WIDGET_TILE_VIEW, events = listOf(TileViewItem, TileViewSection, TileViewSelectionChanged, TileViewSectionToggled, TileViewActivated, TileViewContext),
)

/**
 * What a [TileView]'s tile shows: its name [text], the [icon] over it, a dimmer second line
 * [detail], and a small [badge] at its top right.
 */
@Immutable
public data class TileContent(val text: String, val icon: Painter? = null, val detail: String? = null, val badge: String? = null)

/** How a [TileView] places its tiles. */
public enum class TileLayout {
    /** A grid of tiles, the icon over the name. */
    Tiles,

    /** One item a line, as wide as the view, the icon on the left. */
    Rows,
}

/**
 * Raven's virtualised grid of tiles, one for each of [items], for collections such as a folder of
 * files: Raven asks for the tiles in view only, while it paints, so ten thousand tiles cost what
 * ten do. [tile] says what an item's tile shows; it isn't `@Composable`, as Raven calls it while
 * painting, reading the latest [items]. Make its painters in composition beforehand.
 *
 * - **The selection** is a controlled set of keys, each item known by its [key], so it survives the
 *   items being reordered: the user's change (a click, Ctrl or Shift and a click, a rubber band,
 *   Ctrl + A, a right click selecting first) calls [onSelectionChange], and one the app doesn't
 *   take reverts. Raven always selects several.
 * - [onActivate] gets a tile double-clicked or Enter pressed on it; [contextMenuItems], given the
 *   tile right-clicked or null for the empty space, lists the menu opened at the pointer.
 * - [tileSize], [iconSize], [spacing] (null: Raven's), [layout] and [emptyText] are Raven's. [state]
 *   reveals items, tells which item lies under a point and highlights where a drop would go.
 * - With [draggable], the selected tiles can be dragged (Raven's own drag): drop targets receive
 *   `DragContent.App` of a list of their keys, of the type [TileViewDragType].
 * - With [dragOut], they can be dragged out of the window, to other applications: given the
 *   selected items, it returns their data there (the files they stand for, a picture), or null to
 *   keep them in. With [draggable] too, the drag goes to the app's drop targets first and leaves
 *   with the pointer. Where the window system can't drag out of its windows, it isn't asked.
 */
@Composable
public fun <T> TileView(
    items: List<T>,
    key: (T) -> Any,
    selection: Set<Any>,
    onSelectionChange: (Set<Any>) -> Unit,
    modifier: Modifier = Modifier,
    tileSize: DpSize = DpSize(112.dp, 112.dp),
    iconSize: Dp = 64.dp,
    spacing: Dp? = null,
    layout: TileLayout = TileLayout.Tiles,
    emptyText: String? = null,
    onActivate: (T) -> Unit = {},
    contextMenuItems: ((T?) -> List<ContextMenuItem>)? = null,
    draggable: Boolean = false,
    state: TileViewState = rememberTileViewState(),
    sections: List<TileSection> = emptyList(),
    foldedSections: Set<Int> = emptySet(),
    onFoldedSectionsChange: (Set<Int>) -> Unit = {},
    iconWidth: Dp? = null,
    dragOut: ((List<T>) -> ExternalDragData?)? = null,
    tile: (T) -> TileContent,
) {
    val keys = items.map(key)
    val indexOfKey = HashMap<Any, Int>(keys.size * 2)
    keys.forEachIndexed { index, k -> require(indexOfKey.put(k, index) == null) { "the key $k is used by two items: keys must be unique" } }
    // A key the items haven't is left out.
    val selected = selection.mapNotNullTo(LinkedHashSet()) { indexOfKey[it] }
    // The sections whose first item is there, in the items' order; Raven's index of each, and back.
    val placed = sections.withIndex()
        .mapNotNull { (i, section) -> indexOfKey[section.firstKey]?.let { first -> Triple(i, first, section) } }
        .sortedBy { it.second }
        .distinctBy { it.second }
    val shownSections = placed.map { (_, first, section) -> TileSectionValue(first, section.title, section.detail) }
    val ravenOfSection = placed.withIndex().associate { (raven, entry) -> entry.first to raven }
    val sectionOfRaven = placed.map { it.first }
    val folded = foldedSections.mapNotNullTo(LinkedHashSet()) { ravenOfSection[it] }
    val mirror = remember { TileMirror() }
    mirror.keys = keys
    state.keyOf = { index -> mirror.keys.getOrNull(index) }
    state.indexOf = { k -> mirror.keys.indexOf(k).takeIf { it >= 0 } }
    DisposableEffect(mirror) { onDispose { mirror.tileView?.let(::unregisterDragSource) } }
    val follower = remember { TileViewFollower() }
    val reportError = rememberErrorReporter()
    val menu = remember(reportError) { ContextMenu(reportError) }
    DisposableEffect(menu) { onDispose { menu.discard() } }
    val describe: (Int) -> TileItemValue? = describe@{ index ->
        val item = items.getOrNull(index) ?: return@describe null
        val content = tile(item)
        val icon = content.icon
        if (icon != null) mirror.tileView?.let(icon::addViewer)
        TileItemValue(content.text, content.detail, content.badge, icon?.texture ?: R_INVALID_ID, icon?.region ?: TextureRegion.Whole)
    }
    val onContext: (Int, Float, Float) -> Unit = { index, x, y ->
        val entries = contextMenuItems?.invoke(items.getOrNull(index)).orEmpty()
        mirror.tileView?.let { menu.open(entries, Rwidget_get_window(it), x, y) }
    }
    RavenWidget(TileViewWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(describe, TileViewItem)
        // The tiles before the selection, which is of their indices; a copy, so a list changed in
        // place is seen to change.
        bind({ index: Int -> shownSections.getOrNull(index) }, TileViewSection)
        set(TileItems(items.toList(), selected, shownSections, folded)) { mirror.sync(widget, it) }
        bind(selected, TileViewSelection)
        bind(folded, TileViewFoldedSections)
        bind({ ravenFolded: Set<Int> -> onFoldedSectionsChange(ravenFolded.mapNotNullTo(LinkedHashSet()) { sectionOfRaven.getOrNull(it) }) }, TileViewSectionToggled)
        bind(iconWidth, IconWidthProperty)
        bind({ indices: Set<Int> -> onSelectionChange(indices.mapNotNullTo(LinkedHashSet()) { keys.getOrNull(it) }) }, TileViewSelectionChanged)
        bind({ index: Int -> items.getOrNull(index)?.let(onActivate) ?: Unit }, TileViewActivated)
        bind(if (contextMenuItems != null) onContext else null, TileViewContext)
        bind(TileSize(tileSize, iconSize), TileSizeProperty)
        bind(spacing, SpacingProperty)
        bind(layout, LayoutProperty)
        bind(emptyText, EmptyTextProperty)
        bind(TileDrag(draggable, mirror), TileDraggable)
        bindRegistered(
            if (dragOut == null) null else { _: Int ->
                val tileView = mirror.tileView
                if (tileView != null) {
                    val dragged = List(Rtile_view_get_selection_count(tileView)) { Rtile_view_get_selection(tileView, it) }.mapNotNull(items::getOrNull)
                    dragOut(dragged)?.let { startExternalDrag(tileView, it) }
                }
            },
            TileViewDragOut,
        )
    })
}

/** The type of [DragContent.App] a draggable [TileView] drags its selected tiles as: a list of their keys. */
public const val TileViewDragType: String = "TileView"

private data class TileDrag(val draggable: Boolean, val mirror: TileMirror)

/** Raven's own drag of the selected tiles, their indices turned back into keys for the drop targets. */
private val TileDraggable = Property<TileDrag> { widget, (draggable, mirror) ->
    // A finger's long press drags the tiles, a swipe scrolls them.
    Rwidget_set_touch_long_press(widget, if (draggable) R_TOUCH_LONG_PRESS_DRAG else R_TOUCH_LONG_PRESS_CLICK)
    if (draggable) {
        Rtile_view_set_drag_type(widget, TileViewDragType)
        registerDragSource(widget, TileViewDragType) { data ->
            DragContent.App(data.split(' ').mapNotNull { it.toIntOrNull()?.let(mirror.keys::getOrNull) }, TileViewDragType)
        }
    } else {
        Rtile_view_set_drag_type(widget, null)
        unregisterDragSource(widget)
    }
}

/** The items a composition gives, with the indices it selects and its sections. */
private data class TileItems(val items: List<Any?>, val selected: Set<Int>, val sections: List<TileSectionValue>, val folded: Set<Int>)

private val IconWidthProperty = Property<Dp?> { widget, width -> Rtile_view_set_icon_width(widget, width?.value ?: 0f) }

/**
 * A section of a [TileView]: a header with [title], and [detail] dimmer after it ("12 items"), over
 * the tiles from the item whose key is [firstKey] to the next section. A section whose item isn't
 * among the items is left out.
 */
public data class TileSection(val firstKey: Any, val title: String, val detail: String? = null)

/**
 * Gives Raven the tiles: the same number redraws them (`Rtile_view_refresh`), a new number gives
 * them again (`Rtile_view_set_items`), which clears Raven's selection, so the app's is shown again.
 */
private class TileMirror {
    var tileView: Rid? = null
        private set

    /** The keys of the items, as the last composition gave them. */
    var keys: List<Any> = emptyList()
    private var count = -1
    private var sections: List<TileSectionValue> = emptyList()

    fun sync(widget: Rid, data: TileItems) {
        tileView = widget
        if (data.items.size == count) {
            if (data.sections != sections) giveSections(widget, data.sections, data.folded)
            Rtile_view_refresh(widget)
            return
        }
        count = data.items.size
        setTileViewItems(widget, count)
        Rtile_view_clear_selection(widget)
        data.selected.forEach { Rtile_view_set_selected(widget, it, R_TRUE) }
        // Giving the tiles removes the sections: they are given again, after them.
        giveSections(widget, data.sections, data.folded)
    }

    /** The sections, which Raven gives unfolded, then those folded folded again. */
    private fun giveSections(widget: Rid, given: List<TileSectionValue>, folded: Set<Int>) {
        sections = given
        setTileViewSections(widget, given.size)
        folded.forEach { if (it in given.indices) Rtile_view_set_section_folded(widget, it, R_TRUE) }
    }
}

private data class TileSize(val size: DpSize, val icon: Dp)

private val TileSizeProperty = Property<TileSize> { widget, (size, icon) ->
    Rtile_view_set_tile_size(widget, size.width.value, size.height.value, icon.value)
}

// Raven has no C setter for these: they go through its XML attributes.
private val SpacingProperty = Property<Dp?> { widget, spacing -> Rwidget_set_attribute(widget, "Spacing", "${(spacing ?: 8.dp).value}") }

private val LayoutProperty = Property<TileLayout> { widget, layout -> Rwidget_set_attribute(widget, "Layout", layout.name) }

private val EmptyTextProperty = Property<String?> { widget, text -> Rtile_view_set_empty_text(widget, text.orEmpty()) }

/**
 * What an app can ask of a [TileView]'s position: [revealItem]. Raven can't report the position,
 * so it isn't saved; on a state not attached to a tile view, [revealItem] does nothing.
 */
@Stable
public class TileViewState internal constructor() {
    internal var tileView: Rid? = null
    internal var keyOf: (Int) -> Any? = { null }
    internal var indexOf: (Any) -> Int? = { null }

    /** The key of the tile at [position] in the view (a drop event's), or null in the empty space. */
    public fun itemAt(position: Offset): Any? =
        tileView?.takeIf { Rwidget_is_valid(it) == R_TRUE }?.let { keyOf(Rtile_view_get_item_at(it, position.x, position.y)) }

    /** Highlights the tile of [key] a drop would go to; null clears it (`Rtile_view_set_drop_highlight`). */
    public fun showDropHighlight(key: Any?) {
        val view = tileView?.takeIf { Rwidget_is_valid(it) == R_TRUE } ?: return
        tileCalls.setDropHighlight(view, key?.let(indexOf) ?: -1)
    }

    /** Scrolls just enough to show the tile at [index] (`Rtile_view_scroll_to`). */
    public suspend fun revealItem(index: Int) {
        tileView?.takeIf { Rwidget_is_valid(it) == R_TRUE }?.let { Rtile_view_scroll_to(it, index) }
    }
}

/** The tile view's drop highlight call. Raven has no getter for it, so the tests replace [tileCalls] to see it. */
internal open class TileCalls {
    open fun setDropHighlight(view: Rid, index: Int) = Rtile_view_set_drop_highlight(view, index)
}

internal var tileCalls: TileCalls = TileCalls()

/** A [TileViewState]. */
@Composable
public fun rememberTileViewState(): TileViewState = remember { TileViewState() }

/** Points a [TileViewState] at its tile view while the view's node holds it. */
private class TileViewFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: TileViewState? = null
        set(value) {
            if (value === field) return
            widget?.let { view ->
                if (field?.tileView == view) field?.tileView = null
                value?.attachTo(view)
            }
            field = value
        }

    private fun TileViewState.attachTo(view: Rid) {
        if (tileView != null && tileView != view) warnSecondScrollable("TileViewState") else tileView = view
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    override fun follow(widget: Rid) = Unit

    override fun detach(widget: Rid) {
        if (state?.tileView == widget) state?.tileView = null
        this.widget = null
    }
}
