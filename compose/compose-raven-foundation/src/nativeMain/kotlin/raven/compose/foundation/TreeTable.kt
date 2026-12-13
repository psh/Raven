@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_TREE_TABLE
import raven.cinterop.Rid
import raven.cinterop.Rtable_clear_selection
import raven.cinterop.Rtable_get_row_at
import raven.cinterop.Rtable_get_selected
import raven.cinterop.Rtable_scroll_to_row
import raven.cinterop.Rtable_set_grid_lines
import raven.cinterop.Rtable_set_header_visible
import raven.cinterop.Rtable_set_multi_select
import raven.cinterop.Rtable_set_row_selected
import raven.cinterop.Rtable_set_selected
import raven.cinterop.Rtable_set_striped
import raven.cinterop.Rtree_table_get_node_row
import raven.cinterop.Rtree_table_get_row_node
import raven.cinterop.Rtree_table_is_expanded
import raven.cinterop.Rtree_table_refresh
import raven.cinterop.Rtree_table_set_expanded
import raven.cinterop.Rtree_table_set_guide_lines
import raven.cinterop.Rtree_table_set_type_search
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.TableSortChanged
import raven.compose.ui.TableSortOrder
import raven.compose.ui.TreeTableActivated
import raven.compose.ui.TreeTableExpanded
import raven.compose.ui.TreeTableIcon
import raven.compose.ui.TreeTableModel
import raven.compose.ui.TreeTableNodes
import raven.compose.ui.TreeTableSelectionChanged
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetModel
import raven.compose.ui.WidgetModelShown
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.tableSelection
import raven.compose.ui.treeTableShowing
import raven.compose.ui.treeTableVirtualAgain

private val TreeTableWidget = WidgetDescriptor(
    "TreeTable", R_WIDGET_TREE_TABLE,
    // The nodes first: Rtree_table_set_virtual clears the rows the others are of.
    events = listOf(TreeTableNodes, TreeTableExpanded, TreeTableSelectionChanged, TreeTableActivated, TableSortChanged),
)

/**
 * Raven's TreeTable: a [Table] whose rows nest, as files in folders do. [roots] are the top-level
 * rows and `children(item)` an item's own, each known by its [key], unique in the whole tree; the
 * columns are a [Table]'s, `column("Name") { it.name }`, the first one showing the indentation, the
 * chevron and `nodeIcon(item)`. It is always virtual: Raven asks only for the rows it draws, and for
 * an item's children only once it is open, so a folder can be read when the user opens it.
 *
 * - **Expanding** is controlled: [expanded] holds the keys of the open items, and the user's change
 *   (the chevron, a double click, Left and Right, + and -, `*`) calls [onExpandedChange]; one the
 *   app doesn't take reverts. [hasChildren] draws a chevron before an item's children are known (a
 *   folder not read yet); without it, an item with no children has none.
 * - **The selection** is a controlled set of keys, one at most unless [multiSelect], as a
 *   [TreeView]'s. Only items shown are selected: a key inside a closed item is left out.
 * - **Sorting is the app's**, as in a [Table]: [onSortChange] gets the header clicked and [sort]
 *   shows the arrow; the app sorts each item's children among themselves, and the hierarchy stays.
 * - [onActivate] gets an item double-clicked, or Enter pressed on it (a double click on an item with
 *   children opens it too). [guideLines] joins the children of an item; [typeSearch] goes to the
 *   next row whose first column starts with the letters typed.
 * - [state] reveals an item, opening what is above it, and tells which item lies under a point.
 */
@Composable
public fun <T> TreeTable(
    roots: List<T>,
    children: (T) -> List<T>,
    key: (T) -> Any,
    selection: Set<Any>,
    onSelectionChange: (Set<Any>) -> Unit,
    expanded: Set<Any>,
    onExpandedChange: (Set<Any>) -> Unit,
    modifier: Modifier = Modifier,
    multiSelect: Boolean = false,
    hasChildren: ((T) -> Boolean)? = null,
    sort: TableSort? = null,
    onSortChange: (TableSort?) -> Unit = {},
    onActivate: (T) -> Unit = {},
    nodeIcon: ((T) -> Painter?)? = null,
    headerVisible: Boolean = true,
    gridLines: Boolean = false,
    striped: Boolean = false,
    guideLines: Boolean = false,
    typeSearch: Boolean = true,
    state: TreeTableState = rememberTreeTableState(),
    columns: TableScope<T>.() -> Unit,
) {
    require(multiSelect || selection.size <= 1) { "a TreeTable without multiSelect selects one item at most, not ${selection.size}" }
    val declared = TableColumns<T>().apply(columns)
    val columnMirror = remember { TableColumnMirror() }
    val mirror = remember { TreeTableMirror<T>() }
    val data = TreeTableData(roots, children, key, hasChildren, declared.texts.toList(), expanded, selection, multiSelect, onExpandedChange)
    mirror.data = data
    state.mirror = mirror
    val model = TreeTableShown(mirror, data)
    RavenWidget(TreeTableWidget, modifier, {
        set(mirror) { it.table = widget }
        // The columns first: the rows, the sort and the selection are of them. Made again, they
        // clear the virtual tree, which is made again too (and shown again by the model, after).
        set(declared.specs.toList()) {
            columnMirror.sync(widget, it)
            treeTableVirtualAgain(widget)
        }
        bind(multiSelect, TreeMultiSelect)
        bind(mirror, TreeTableNodes)
        bind(model, WidgetModelShown) { model }
        bind(sort?.let { it.column to it.descending } ?: (-1 to false), TableSortOrder)
        bind({ column: Int, descending: Boolean -> onSortChange(if (column < 0) null else TableSort(column, descending)) }, TableSortChanged)
        bind({ node: Int, open: Boolean -> mirror.userExpanded(node, open) }, TreeTableExpanded)
        bind({ mirror.userSelected(onSelectionChange) }, TreeTableSelectionChanged)
        bind({ node: Int -> mirror.items[node]?.let(onActivate) ?: Unit }, TreeTableActivated)
        bindRegistered(nodeIcon?.let { icon -> { node: Int -> mirror.items[node]?.let(icon)?.texture ?: R_INVALID_ID } }, TreeTableIcon)
        bind(headerVisible, TreeHeaderVisible)
        bind(gridLines, TreeGridLines)
        bind(striped, TreeStriped)
        bind(guideLines, GuideLines)
        bind(typeSearch, TypeSearch)
    })
}

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

private val TreeMultiSelect = Property<Boolean> { widget, multi -> Rtable_set_multi_select(widget, multi.toRaven()) }
private val TreeHeaderVisible = Property<Boolean> { widget, visible -> Rtable_set_header_visible(widget, visible.toRaven()) }
private val TreeGridLines = Property<Boolean> { widget, visible -> Rtable_set_grid_lines(widget, visible.toRaven()) }
private val TreeStriped = Property<Boolean> { widget, striped -> Rtable_set_striped(widget, striped.toRaven()) }
private val GuideLines = Property<Boolean> { widget, visible -> Rtree_table_set_guide_lines(widget, visible.toRaven()) }
private val TypeSearch = Property<Boolean> { widget, enabled -> Rtree_table_set_type_search(widget, enabled.toRaven()) }

/** What a [TreeTable] is given in one composition. */
internal class TreeTableData<T>(
    val roots: List<T>,
    val children: (T) -> List<T>,
    val key: (T) -> Any,
    val hasChildren: ((T) -> Boolean)?,
    val texts: List<(T) -> String>,
    val expanded: Set<Any>,
    val selection: Set<Any>,
    val multiSelect: Boolean,
    val onExpandedChange: (Set<Any>) -> Unit,
)

/** The tree as composed, shown again after every user change (the app may not have taken it). */
private class TreeTableShown<T>(val mirror: TreeTableMirror<T>, val data: TreeTableData<T>) : WidgetModel {
    override fun show(widget: Rid) = mirror.show(widget, data)
}

/**
 * The numbers Raven names the nodes by, one for each key for as long as the tree table lives (Raven
 * keeps an open node open by its number), and the items they stand for, as last asked for.
 */
internal class TreeTableMirror<T> : TreeTableModel {
    lateinit var data: TreeTableData<T>
    var table: Rid = R_INVALID_ID
    private val ids = HashMap<Any, Int>()
    val items = HashMap<Int, T>()
    val keys = HashMap<Int, Any>()
    private var nextId = 1


    /** The key [TreeTableState.revealItem] asked for, scrolled to once it is shown. */
    var pendingReveal: Any? = null

    fun idOf(item: T): Int {
        val key = data.key(item)
        val id = ids.getOrPut(key) { nextId++ }
        items[id] = item
        keys[id] = key
        return id
    }

    private fun childrenOf(node: Int): List<T> =
        if (node == 0) data.roots else items[node]?.let(data.children) ?: emptyList()

    override fun childCount(node: Int): Int = childrenOf(node).size

    override fun child(parent: Int, index: Int): Int = childrenOf(parent).getOrNull(index)?.let(::idOf) ?: 0

    override fun hasChildren(node: Int): Boolean {
        val item = items[node] ?: return false
        return data.hasChildren?.invoke(item) ?: data.children(item).isNotEmpty()
    }

    override fun cellText(node: Int, column: Int): String {
        val item = items[node] ?: return ""
        return data.texts.getOrNull(column)?.invoke(item) ?: ""
    }

    /** Shows [data]: the nodes asked for again, then what is open, then the selection. */
    fun show(table: Rid, data: TreeTableData<T>) {
        this.data = data
        treeTableShowing = true
        try {
            Rtree_table_refresh(table, 0)
            // Parents before their children: Raven opens a virtual node only once its row is shown.
            fun walk(list: List<T>) {
                for (item in list) {
                    val id = idOf(item)
                    val wanted = data.key(item) in data.expanded
                    if ((Rtree_table_is_expanded(table, id) == R_TRUE) != wanted) Rtree_table_set_expanded(table, id, wanted.toRaven())
                    if (wanted) walk(data.children(item))
                }
            }
            walk(data.roots)
            showSelection(table, data)
        } finally {
            treeTableShowing = false
        }
        pendingReveal?.let { key ->
            val row = ids[key]?.let { Rtree_table_get_node_row(table, it) } ?: -1
            if (row >= 0) {
                Rtable_scroll_to_row(table, row)
                pendingReveal = null
            }
        }
    }

    /** The rows of the selected keys that are shown, in the table's selection, if it has others. */
    private fun showSelection(table: Rid, data: TreeTableData<T>) {
        val wanted = data.selection.mapNotNullTo(LinkedHashSet()) { key -> ids[key]?.let { Rtree_table_get_node_row(table, it) }?.takeIf { it >= 0 } }
        if (data.multiSelect) {
            if (tableSelection(table) == wanted) return
            Rtable_clear_selection(table)
            wanted.forEach { Rtable_set_row_selected(table, it, R_TRUE) }
        } else {
            val row = wanted.firstOrNull() ?: -1
            if (Rtable_get_selected(table) != row) Rtable_set_selected(table, row)
        }
    }

    /** The keys of the rows Raven has selected. */
    private fun selectedKeys(table: Rid): Set<Any> {
        val rows = if (data.multiSelect) tableSelection(table) else setOf(Rtable_get_selected(table)).filter { it >= 0 }
        return rows.mapNotNullTo(LinkedHashSet()) { keys[Rtree_table_get_row_node(table, it)] }
    }

    fun userSelected(onSelectionChange: (Set<Any>) -> Unit) {
        if (table == R_INVALID_ID) return
        onSelectionChange(selectedKeys(table))
    }

    fun userExpanded(node: Int, open: Boolean) {
        val key = keys[node] ?: return
        val expanded = data.expanded
        if ((key in expanded) != open) data.onExpandedChange(if (open) expanded + key else expanded - key)
    }

    /** The keys above [target] from the roots, or null when the tree hasn't it. */
    fun pathTo(target: Any): List<Any>? {
        fun search(list: List<T>, path: List<Any>): List<Any>? {
            for (item in list) {
                val key = data.key(item)
                if (key == target) return path
                search(data.children(item), path + key)?.let { return it }
            }
            return null
        }
        return search(data.roots, emptyList())
    }

    fun reveal(target: Any) {
        val path = pathTo(target) ?: return
        pendingReveal = target
        val closed = path.filterNot { it in data.expanded }
        if (closed.isNotEmpty()) data.onExpandedChange(data.expanded + closed)
        else if (table != R_INVALID_ID && Rwidget_is_valid(table) == R_TRUE) show(table, data)
    }

    fun keyAt(position: Offset): Any? {
        if (table == R_INVALID_ID || Rwidget_is_valid(table) != R_TRUE) return null
        val row = Rtable_get_row_at(table, position.x, position.y)
        return if (row < 0) null else keys[Rtree_table_get_row_node(table, row)]
    }
}

/**
 * What an app can ask of a [TreeTable]: [revealItem], and [itemAt] a point. On a state not given to
 * a tree table, both do nothing.
 */
@Stable
public class TreeTableState internal constructor() {
    internal var mirror: TreeTableMirror<*>? = null

    /**
     * Shows the item of [key]: one inside closed items calls `onExpandedChange` with the items above
     * it added, and is scrolled to once they are open; a shown one is scrolled to at once. It
     * searches the tree from the roots, through `children`.
     */
    public suspend fun revealItem(key: Any) {
        mirror?.reveal(key)
    }

    /** The key of the item at [position] in the tree table (a pointer or drop event's), or null. */
    public fun itemAt(position: Offset): Any? = mirror?.keyAt(position)
}

/** A [TreeTableState]. */
@Composable
public fun rememberTreeTableState(): TreeTableState = remember { TreeTableState() }
