@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.cinterop.Rnode_graph_set_view_changed_callback
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rnode_graph_set_activated_callback
import raven.cinterop.Rnode_graph_set_canvas_activated_callback
import raven.cinterop.Rnode_graph_set_connect_callback
import raven.cinterop.Rnode_graph_set_context_callback
import raven.cinterop.Rnode_graph_set_linked_callback
import raven.cinterop.Rnode_graph_set_moved_callback
import raven.cinterop.Rnode_graph_set_pin_clicked_callback
import raven.cinterop.Rnode_graph_set_removed_callback
import raven.cinterop.Rnode_graph_set_selection_callback
import raven.cinterop.Rnode_graph_set_unlinked_callback
import raven.cinterop.Rnode_graph_set_wire_dropped_callback

// The node graph's controlled model and event kinds. Raven names nodes, pins and links by integers.

/** Asked before the user links an output pin to an input pin: false refuses. */
@InternalComposeRavenApi
public val NodeGraphCanLink: Event<(output: Int, input: Int) -> Boolean> = Event { widget, userData ->
    Rnode_graph_set_connect_callback(widget, onNodeGraphConnect, userData)
}

/** The user made a link. */
@InternalComposeRavenApi
public val NodeGraphLinked: Event<(link: Int) -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rnode_graph_set_linked_callback(widget, onNodeGraphLinked, userData)
}

/** The user is removing a link, whose pins can still be read. */
@InternalComposeRavenApi
public val NodeGraphUnlinked: Event<(link: Int) -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rnode_graph_set_unlinked_callback(widget, onNodeGraphUnlinked, userData)
}

/** The user moved a node, on release. */
@InternalComposeRavenApi
public val NodeGraphMoved: Event<(node: Int) -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rnode_graph_set_moved_callback(widget, onNodeGraphMoved, userData)
}

/** The selection changed: the node just clicked, or 0. */
@InternalComposeRavenApi
public val NodeGraphSelectionChanged: Event<(node: Int) -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rnode_graph_set_selection_callback(widget, onNodeGraphSelection, userData)
}

/** The user is deleting a node (the Delete key), before Raven removes it. Registered only while listened to. */
@InternalComposeRavenApi
public val NodeGraphRemoved: Event<(node: Int) -> Unit> = Event(
    marks = WidgetModelShown,
    unregisterCallback = { Rnode_graph_set_removed_callback(it, null, null) },
) { widget, userData -> Rnode_graph_set_removed_callback(widget, onNodeGraphRemoved, userData) }

/** The user double-clicked a node. */
@InternalComposeRavenApi
public val NodeGraphActivated: Event<(node: Int) -> Unit> = Event { widget, userData ->
    Rnode_graph_set_activated_callback(widget, onNodeGraphActivated, userData)
}

/** A right click on a node, or 0 on the canvas, at a point of the widget. Registered only while listened to. */
@InternalComposeRavenApi
public val NodeGraphContext: Event<(node: Int, x: Float, y: Float) -> Unit> = Event(
    unregisterCallback = { Rnode_graph_set_context_callback(it, null, null) },
) { widget, userData -> Rnode_graph_set_context_callback(widget, onNodeGraphContext, userData) }

/** A double click on the empty canvas, at a point of the canvas. Registered only while listened to. */
@InternalComposeRavenApi
public val NodeGraphCanvasActivated: Event<(x: Float, y: Float) -> Unit> = Event(
    unregisterCallback = { Rnode_graph_set_canvas_activated_callback(it, null, null) },
) { widget, userData -> Rnode_graph_set_canvas_activated_callback(widget, onNodeGraphCanvasActivated, userData) }

/** A wire pulled from a pin was let go on nothing, at a point of the canvas. */
@InternalComposeRavenApi
public val NodeGraphWireDropped: Event<(pin: Int, x: Float, y: Float) -> Unit> = Event { widget, userData ->
    Rnode_graph_set_wire_dropped_callback(widget, onNodeGraphWireDropped, userData)
}

/** The user panned or zoomed: the view the graph goes to (its middle on the canvas, its zoom). */
@InternalComposeRavenApi
public val NodeGraphViewChanged: Event<(x: Float, y: Float, zoom: Float) -> Unit> = Event { widget, userData ->
    Rnode_graph_set_view_changed_callback(widget, onNodeGraphViewChanged, userData)
}

/** Raven's view callback, for a test that sends it as Raven would. */
@InternalComposeRavenApi
public val onNodeGraphViewChanged: kotlinx.cinterop.CPointer<kotlinx.cinterop.CFunction<(Rid, Float, Float, Float, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, x: Float, y: Float, zoom: Float, userData: COpaquePointer? ->
        dispatchEvent(userData, NodeGraphViewChanged) { it(x, y, zoom) }
    }

/** A pin was clicked, not dragged. Registered only while listened to. */
@InternalComposeRavenApi
public val NodeGraphPinClicked: Event<(pin: Int, x: Float, y: Float) -> Unit> = Event(
    unregisterCallback = { Rnode_graph_set_pin_clicked_callback(it, null, null) },
) { widget, userData -> Rnode_graph_set_pin_clicked_callback(widget, onNodeGraphPinClicked, userData) }

private val onNodeGraphConnect = staticCFunction { _: Rid, output: Int, input: Int, userData: COpaquePointer? ->
    var allowed = true
    dispatchEvent(userData, NodeGraphCanLink) { allowed = it(output, input) }
    if (allowed) R_TRUE else R_FALSE
}

private val onNodeGraphLinked = staticCFunction { _: Rid, link: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphLinked) { it(link) }
}

private val onNodeGraphUnlinked = staticCFunction { _: Rid, link: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphUnlinked) { it(link) }
}

private val onNodeGraphMoved = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphMoved) { it(node) }
}

private val onNodeGraphSelection = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphSelectionChanged) { it(node) }
}

private val onNodeGraphRemoved = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphRemoved) { it(node) }
}

private val onNodeGraphActivated = staticCFunction { _: Rid, node: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphActivated) { it(node) }
}

private val onNodeGraphContext = staticCFunction { _: Rid, node: Int, x: Float, y: Float, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphContext) { it(node, x, y) }
}

private val onNodeGraphCanvasActivated = staticCFunction { _: Rid, _: Int, x: Float, y: Float, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphCanvasActivated) { it(x, y) }
}

private val onNodeGraphWireDropped = staticCFunction { _: Rid, pin: Int, x: Float, y: Float, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphWireDropped) { it(pin, x, y) }
}

private val onNodeGraphPinClicked = staticCFunction { _: Rid, pin: Int, x: Float, y: Float, userData: COpaquePointer? ->
    dispatchEvent(userData, NodeGraphPinClicked) { it(pin, x, y) }
}
