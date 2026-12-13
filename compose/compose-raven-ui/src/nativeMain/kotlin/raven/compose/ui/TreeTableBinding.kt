@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rtable_set_activated_callback
import raven.cinterop.Rtable_set_selection_changed_callback
import raven.cinterop.Rtree_table_get_row_node
import raven.cinterop.Rtree_table_set_expanded_callback
import raven.cinterop.Rtree_table_set_icon_callback
import raven.cinterop.Rtree_table_set_virtual
import raven.cinterop.Rwidget_get_user_handle

// A tree table (Raven 0.3.1's TreeTable) bound virtual: Raven stores no node and asks the app's
// model for the rows it draws. Its nodes are named by positive numbers the binding gives each key.

/**
 * True while the binding opens, closes and selects a tree table's nodes itself: Raven's expanded and
 * selection callbacks are then not the user's, and aren't dispatched (they would mark a user change
 * while the host is checking the marked ones).
 */
@InternalComposeRavenApi
public var treeTableShowing: Boolean = false

/** What a virtual tree table asks of the app, node 0 being the invisible root above the top level. */
@InternalComposeRavenApi
public interface TreeTableModel {
    public fun childCount(node: Int): Int

    /** The number naming the child of [parent] at [index] (> 0). */
    public fun child(parent: Int, index: Int): Int

    public fun hasChildren(node: Int): Boolean

    public fun cellText(node: Int, column: Int): String
}

/** The tree table's nodes, asked of the model as Raven draws (`Rtree_table_set_virtual`). */
@InternalComposeRavenApi
public val TreeTableNodes: Event<TreeTableModel> = Event { widget, userData ->
    Rtree_table_set_virtual(widget, onTreeTableChildCount, onTreeTableChild, onTreeTableHasChildren, onTreeTableCellText, userData)
}

/**
 * Makes the tree table virtual again, asking [TreeTableNodes]: after its columns are made again,
 * which clears its rows and with them the virtual tree (`Rtable_clear_columns`).
 */
@InternalComposeRavenApi
public fun treeTableVirtualAgain(widget: Rid) {
    Rtree_table_set_virtual(widget, onTreeTableChildCount, onTreeTableChild, onTreeTableHasChildren, onTreeTableCellText, Rwidget_get_user_handle(widget))
}

/** A node opened or closed, by the user (or the binding, which ignores its own): the node, and whether it is open now. */
@InternalComposeRavenApi
public val TreeTableExpanded: Event<(node: Int, expanded: Boolean) -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rtree_table_set_expanded_callback(widget, onTreeTableExpanded, userData)
}

/** The user changed the selection: Raven's rows, which the handler reads (one or several). */
@InternalComposeRavenApi
public val TreeTableSelectionChanged: Event<() -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rtable_set_selection_changed_callback(widget, onTreeTableSelectionChanged, userData)
}

/** A node activated: double-clicked, or Enter pressed on its row. */
@InternalComposeRavenApi
public val TreeTableActivated: Event<(node: Int) -> Unit> = Event { widget, userData ->
    Rtable_set_activated_callback(widget, onTreeTableActivated, userData)
}

/** A node's icon, a texture (R_INVALID_ID for none); registered only while there is a handler. */
@InternalComposeRavenApi
public val TreeTableIcon: Event<(node: Int) -> Rid> = Event(
    unregisterCallback = { Rtree_table_set_icon_callback(it, null, null) },
) { widget, userData ->
    Rtree_table_set_icon_callback(widget, onTreeTableIcon, userData)
}

private val onTreeTableChildCount = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    var count = 0
    dispatchEvent(userData, TreeTableNodes) { count = it.childCount(node) }
    count
}

private val onTreeTableChild = staticCFunction { _: Rid, parent: Int, index: Int, userData: COpaquePointer? ->
    var child = 0
    dispatchEvent(userData, TreeTableNodes) { child = it.child(parent, index) }
    child
}

private val onTreeTableHasChildren = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    var has = false
    dispatchEvent(userData, TreeTableNodes) { has = it.hasChildren(node) }
    if (has) R_TRUE else R_FALSE
}

private val onTreeTableCellText = staticCFunction { _: Rid, node: Int, column: Int, userData: COpaquePointer? ->
    var text = ""
    dispatchEvent(userData, TreeTableNodes) { text = it.cellText(node, column) }
    lastTextCopy(text)
}

private val onTreeTableExpanded = staticCFunction { _: Rid, node: Int, expanded: Int, userData: COpaquePointer? ->
    if (!treeTableShowing) dispatchEvent(userData, TreeTableExpanded) { it(node, expanded == R_TRUE) }
}

private val onTreeTableSelectionChanged = staticCFunction { _: Rid, _: Int, userData: COpaquePointer? ->
    if (!treeTableShowing) dispatchEvent(userData, TreeTableSelectionChanged) { it() }
}

private val onTreeTableActivated = staticCFunction { table: Rid, row: Int, userData: COpaquePointer? ->
    val node = Rtree_table_get_row_node(table, row)
    if (node > 0) dispatchEvent(userData, TreeTableActivated) { it(node) }
}

private val onTreeTableIcon = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    var texture: Rid = R_INVALID_ID
    dispatchEvent(userData, TreeTableIcon) { texture = it(node) }
    texture
}
