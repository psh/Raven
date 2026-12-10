@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.ui.graphics.ravenColor
import raven.cinterop.R_COLOR_SUCCESS
import raven.cinterop.Rtheme_get_color
import raven.cinterop.Rnode_graph_set_pin_style
import raven.cinterop.Rnode_graph_set_node_style
import raven.cinterop.Rnode_graph_set_node_active_color
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.Saver
import raven.compose.ui.NodeGraphViewChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import raven.cinterop.RVisualPreset
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_PRESET_AUTO
import raven.cinterop.R_PRESET_BLENDER
import raven.cinterop.R_PRESET_BLUEPRINT
import raven.cinterop.R_PRESET_MODERN
import raven.cinterop.R_PRESET_NEON
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_NODE_GRAPH
import raven.cinterop.Rid
import raven.cinterop.Rnode_graph_add_input
import raven.cinterop.Rnode_graph_add_node
import raven.cinterop.Rnode_graph_add_output
import raven.cinterop.Rnode_graph_clear_selection
import raven.cinterop.Rnode_graph_connect
import raven.cinterop.Rnode_graph_disconnect
import raven.cinterop.Rnode_graph_frame_all
import raven.cinterop.Rnode_graph_from_canvas
import raven.cinterop.Rnode_graph_get_link
import raven.cinterop.Rnode_graph_get_link_count
import raven.cinterop.Rnode_graph_get_link_input
import raven.cinterop.Rnode_graph_get_link_output
import raven.cinterop.Rnode_graph_get_node
import raven.cinterop.Rnode_graph_get_node_content
import raven.cinterop.Rnode_graph_get_node_count
import raven.cinterop.Rnode_graph_get_node_position
import raven.cinterop.Rnode_graph_get_selected_node
import raven.cinterop.Rnode_graph_get_selection_count
import raven.cinterop.Rnode_graph_get_view
import raven.cinterop.Rnode_graph_remove_node
import raven.cinterop.Rnode_graph_remove_pin
import raven.cinterop.Rnode_graph_select_node
import raven.cinterop.Rnode_graph_set_flow_visible
import raven.cinterop.Rnode_graph_set_grid_visible
import raven.cinterop.Rnode_graph_set_node_active
import raven.cinterop.Rnode_graph_set_node_badge
import raven.cinterop.Rnode_graph_set_node_color
import raven.cinterop.Rnode_graph_set_node_content
import raven.cinterop.Rnode_graph_set_node_deletable
import raven.cinterop.Rnode_graph_set_node_icon
import raven.cinterop.Rnode_graph_set_node_position
import raven.cinterop.Rnode_graph_set_node_title
import raven.cinterop.Rnode_graph_set_pin_multiple
import raven.cinterop.Rnode_graph_set_pin_name
import raven.cinterop.Rnode_graph_set_preset
import raven.cinterop.Rnode_graph_set_pin_label_width
import raven.cinterop.Rnode_graph_set_link_hidden
import raven.cinterop.Rnode_graph_set_link_waypoints
import raven.cinterop.Rnode_graph_set_link_shown
import raven.cinterop.Rnode_graph_set_node_shown
import raven.cinterop.Rnode_graph_set_node_badge_color
import raven.cinterop.Rnode_graph_set_pin_emphasis
import raven.cinterop.Rnode_graph_set_pin_tag_lit
import raven.cinterop.Rnode_graph_set_pin_tag
import raven.cinterop.Rnode_graph_set_read_only
import raven.cinterop.Rnode_graph_set_type_color
import raven.cinterop.Rnode_graph_set_type_style
import raven.cinterop.Rnode_graph_set_view
import raven.cinterop.Rnode_graph_to_canvas
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwidget_remove_child
import raven.compose.ui.ChildKind
import raven.compose.ui.ChildPlacer
import raven.compose.ui.ContentKind
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.NodeGraphActivated
import raven.compose.ui.NodeGraphCanLink
import raven.compose.ui.NodeGraphCanvasActivated
import raven.compose.ui.NodeGraphContext
import raven.compose.ui.NodeGraphLinked
import raven.compose.ui.NodeGraphMoved
import raven.compose.ui.NodeGraphPinClicked
import raven.compose.ui.NodeGraphRemoved
import raven.compose.ui.NodeGraphSelectionChanged
import raven.compose.ui.NodeGraphUnlinked
import raven.compose.ui.NodeGraphWireDropped
import raven.compose.ui.Property
import raven.compose.ui.RavenNode
import raven.compose.ui.RavenPlacedContentNode
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.WidgetModel
import raven.compose.ui.WidgetModelShown
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.layoutWarningSink
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.isSpecified

private val NodeGraphWidget = WidgetDescriptor(
    "NodeGraph", R_WIDGET_NODE_GRAPH, ChildKind.Placed,
    events = listOf(NodeGraphCanLink, NodeGraphLinked, NodeGraphUnlinked, NodeGraphMoved, NodeGraphSelectionChanged, NodeGraphActivated, NodeGraphWireDropped, NodeGraphViewChanged),
)

/**
 * A pin of a [GraphNode], known by its [key] among the node's pins: its [label], and its [type], a
 * free text ("number", "color"...): an output links only to an input of the same type, or to a pin
 * of no type (""). An input takes one link, a new one replacing it, unless it takes [multiple].
 *
 * A [tag] is a chip in the pin's colour outside the node (the name of a net, as a schematic's
 * label stands for a wire), drawn as under the pointer when [tagLit]; [emphasis] steps the pin
 * forward or back (a second click's targets, when linking in two clicks). These three change in
 * place; a change of the others makes the pin again.
 */
@Immutable
public data class GraphPin(
    val key: Any,
    val label: String = "",
    val type: String = "",
    val multiple: Boolean = false,
    val tag: String? = null,
    val tagLit: Boolean = false,
    val emphasis: PinEmphasis = PinEmphasis.Normal,
    val style: Map<String, String> = emptyMap(),
)

/** How much a pin stands out: [Highlighted] as a pin to go to while a wire is pulled, [Dimmed] stepped back. */
public enum class PinEmphasis(internal val raven: Int) {
    Dimmed(-1),
    Normal(0),
    Highlighted(1),
}

/** A pin of a [NodeGraph]: the [nodeKey] of its node and its own [pinKey]. */
@Immutable
public data class PinRef(val nodeKey: Any, val pinKey: Any)

/**
 * A link of a [NodeGraph] from an output pin to an input pin, known by its two ends. A [hidden]
 * link stays (the pins are linked) but isn't drawn or picked: its ends are shown otherwise, by pin
 * tags naming it. Without [animateIn], a new link is drawn whole at once rather than growing from
 * its output. [waypoints] are points of the canvas it goes through, 16 at most: a `Step` link runs
 * through them square, each a lane (its x) and the height it leaves the lane at (its y); the other
 * shapes go from point to point (`Rnode_graph_set_link_waypoints`). They change in place, and stay
 * as given when nodes move.
 */
@Immutable
public data class GraphLink(
    val from: PinRef,
    val to: PinRef,
    val hidden: Boolean = false,
    val animateIn: Boolean = true,
    val waypoints: List<Offset> = emptyList(),
)

/** The most [GraphLink.waypoints] Raven takes. */
private const val MaxWaypoints = 16

/**
 * A node of a [NodeGraph], known by its [key]: its [title], its top-left corner at [position] in
 * canvas units, its [inputs] (on its left) and [outputs] (on its right). An unspecified [color]
 * takes the theme's accent; [icon] is shown before the title and [badge] in a pill on its corner.
 * An [active] node breathes a ring (running, in a live debug); one not [deletable] stays when the
 * user presses Delete. An unspecified [badgeColor] is the look's. Without [animateIn], a new node
 * shows at once rather than popping in (an app that rebuilds its graph). [activeColor] is the ring's
 * colour (unspecified: the theme's success colour). [style] sets properties of the node's look by
 * Raven's names, `"HeaderStyle" to "Gradient"`, `"Glow" to "0.5"` (see `Rnode_graph_set_node_style`);
 * one Raven doesn't know is reported as an error, and one taken out goes back to the graph's.
 */
@Immutable
public data class GraphNode(
    val key: Any,
    val title: String,
    val position: Offset,
    val inputs: List<GraphPin> = emptyList(),
    val outputs: List<GraphPin> = emptyList(),
    val color: Color = Color.Unspecified,
    val icon: Painter? = null,
    val badge: String? = null,
    val active: Boolean = false,
    val deletable: Boolean = true,
    val badgeColor: Color = Color.Unspecified,
    val animateIn: Boolean = true,
    val activeColor: Color = Color.Unspecified,
    val style: Map<String, String> = emptyMap(),
)

/** The shape of a type's pins. */
public enum class PinShape(internal val raven: String) {
    Circle("Circle"),
    Ring("Ring"),
    Square("Square"),
    Diamond("Diamond"),
    Triangle("Triangle"),
    Arrow("Arrow"),
}

/** How the pins of a type, and the links between them, look: an unspecified [color] is one Raven picks from the type's name. */
@Immutable
public data class PinType(val color: Color = Color.Unspecified, val shape: PinShape = PinShape.Circle)

/** The look a [NodeGraph] starts from; the finer parts are the theme's (`<Style Widget="NodeGraph" Part=...>`). */
public enum class NodeGraphPreset(internal val raven: RVisualPreset) {
    Auto(R_PRESET_AUTO),
    Modern(R_PRESET_MODERN),
    Blueprint(R_PRESET_BLUEPRINT),
    Blender(R_PRESET_BLENDER),
    Neon(R_PRESET_NEON),
}

/** What a [NodeGraph] shows in its middle: a point of the canvas, and how large (1: one canvas unit per dp). */
@Immutable
public data class NodeGraphView(val center: Offset, val zoom: Float)

/**
 * A [NodeGraph]'s view, shared with the user (who pans and zooms it): [view], observable, and the
 * conversions between the widget's points and the canvas's. A view given here ([center] and [zoom]
 * other than the canvas origin at 1, or [view] set) before the graph is shown is applied once it is;
 * otherwise [view] starts as the graph shows it.
 */
@Stable
public class NodeGraphState private constructor(center: Offset, zoom: Float, applied: Boolean) {
    /** A state whose view is the canvas point [center] in the middle at [zoom]. */
    public constructor(center: Offset = Offset.Zero, zoom: Float = 1f) : this(center, zoom, center != Offset.Zero || zoom != 1f)

    internal var graph: Rid? = null
    private val pending = ArrayList<(Rid) -> Unit>()
    private var viewValue by mutableStateOf(NodeGraphView(center, zoom))

    private val shown: Rid? get() = graph?.takeIf { Rwidget_is_valid(it) == R_TRUE }

    init {
        if (applied) pending += { apply(it, viewValue) }
    }

    /**
     * What the graph shows: the user's pans and zooms write it (the view it goes to, not each frame
     * of its glide), and setting it moves the graph there.
     */
    public var view: NodeGraphView
        get() = viewValue
        set(value) {
            viewValue = value
            run { apply(it, value) }
        }

    /** Moves and zooms so that every node shows (`Rnode_graph_frame_all`); [view] reads where to. */
    public fun frameAll(): Unit = run {
        Rnode_graph_frame_all(it)
        read(it)
    }

    private fun apply(graph: Rid, view: NodeGraphView) = Rnode_graph_set_view(graph, view.center.x, view.center.y, view.zoom)

    /** Raven's view callback: the user moved it. */
    internal fun viewChanged(x: Float, y: Float, zoom: Float) {
        val view = NodeGraphView(Offset(x, y), zoom)
        if (view != viewValue) viewValue = view
    }

    /** Reads the graph's view (after a frame of layout, or a command): what Raven's callback doesn't report. */
    internal fun read(graph: Rid) {
        memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            val zoom = alloc<FloatVar>()
            Rnode_graph_get_view(graph, x.ptr, y.ptr, zoom.ptr)
            viewChanged(x.value, y.value, zoom.value)
        }
    }

    /** A point of the widget (from its corner, as a context menu's) on the canvas; the point itself before the graph is shown. */
    public fun toCanvas(point: Offset): Offset = convert(point, ::canvasOf)

    /** A point of the canvas (a node's position) in the widget; the point itself before the graph is shown. */
    public fun fromCanvas(point: Offset): Offset = convert(point, ::widgetOf)

    private fun canvasOf(graph: Rid, x: Float, y: Float, outX: kotlinx.cinterop.CPointer<FloatVar>, outY: kotlinx.cinterop.CPointer<FloatVar>) =
        Rnode_graph_to_canvas(graph, x, y, outX, outY)

    private fun widgetOf(graph: Rid, x: Float, y: Float, outX: kotlinx.cinterop.CPointer<FloatVar>, outY: kotlinx.cinterop.CPointer<FloatVar>) =
        Rnode_graph_from_canvas(graph, x, y, outX, outY)

    private inline fun convert(
        point: Offset,
        call: (Rid, Float, Float, kotlinx.cinterop.CPointer<FloatVar>, kotlinx.cinterop.CPointer<FloatVar>) -> Unit,
    ): Offset {
        val graph = shown ?: return point
        return memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            call(graph, point.x, point.y, x.ptr, y.ptr)
            Offset(x.value, y.value)
        }
    }

    private fun run(move: (Rid) -> Unit) {
        val graph = shown
        if (graph == null) pending += move else move(graph)
    }

    internal fun attached(graph: Rid) {
        this.graph = graph
        pending.forEach { it(graph) }
        pending.clear()
        read(graph)
    }

    internal companion object {
        /** Saves the view; restored, it is applied to the graph. */
        val Saver: Saver<NodeGraphState, List<Float>> = Saver(
            save = { listOf(it.view.center.x, it.view.center.y, it.view.zoom) },
            restore = { NodeGraphState(Offset(it[0], it[1]), it[2], applied = true) },
        )
    }
}

/** A [NodeGraphState] showing [center] in the middle at [zoom], saved and restored wherever saveable state is kept. */
@Composable
public fun rememberNodeGraphState(center: Offset = Offset.Zero, zoom: Float = 1f): NodeGraphState =
    rememberSaveable(saver = NodeGraphState.Saver) { NodeGraphState(center, zoom) }

/** Points a [NodeGraphState] at its graph while the graph's node holds it. */
private class NodeGraphFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: NodeGraphState? = null
        set(value) {
            if (value === field) return
            widget?.let { graph ->
                if (field?.graph == graph) field?.graph = null
                value?.attachTo(graph)
            }
            field = value
        }

    private fun NodeGraphState.attachTo(graph: Rid) {
        if (this.graph != null && this.graph != graph) warnSecondScrollable("NodeGraphState") else attached(graph)
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    fun viewChanged(x: Float, y: Float, zoom: Float) {
        state?.takeIf { it.graph == widget }?.viewChanged(x, y, zoom)
    }

    // (the view the graph shows before the user moves it depends on its size: read once laid out)
    override fun follow(widget: Rid) {
        state?.takeIf { it.graph == widget }?.read(widget)
    }

    override fun detach(widget: Rid) {
        if (state?.graph == widget) state?.graph = null
        this.widget = null
    }
}

/** What one composition gives the graph: the app's model, equal to another of the same data, so a recomposition with the same lists changes nothing. */
internal data class GraphModel(
    val nodes: List<GraphNode>,
    val links: List<GraphLink>,
    val selection: Set<Any>,
    val pinTypes: Map<String, PinType>,
    val mirror: NodeGraphMirror,
) : WidgetModel {
    override fun show(widget: Rid) = mirror.sync(widget, this)
}

/**
 * Raven's nodes and pins by key, as the last sync made them, and the composed body of each node.
 * Raven's links, positions and selection, which the user edits, are read back at each sync and
 * changed where they differ from the app's; a node the user deleted is made again if the app keeps
 * it. Raven appends pins: from the first pin out of place, a side's pins are made again.
 */
internal class NodeGraphMirror : ChildPlacer {
    private class Pin(var pin: GraphPin, val id: Int)

    /** What makes a pin: a change of these makes it again. */
    private fun GraphPin.identity() = copy(tag = null, tagLit = false, emphasis = PinEmphasis.Normal)

    private class Node(val key: Any, val id: Int, var node: GraphNode, val inputs: MutableList<Pin> = ArrayList(), val outputs: MutableList<Pin> = ArrayList())

    /** The graph's widget, once its node is made. */
    var graph: Rid = R_INVALID_ID

    private val nodes = LinkedHashMap<Any, Node>()
    private val nodeKeys = HashMap<Int, Any>()
    private val pinRefs = HashMap<Int, PinRef>()
    private var pinTypes: Map<String, PinType> = emptyMap()

    // The links that couldn't be made, warned about once.
    private val warnedLinks = HashSet<GraphLink>()

    // Each node's body, by node key, placed in the node while both are there.
    private val contents = HashMap<Any, RavenNode>()

    fun keyOf(node: Int): Any? = nodeKeys[node]

    fun pinOf(pin: Int): PinRef? = pinRefs[pin]

    fun position(graph: Rid, node: Int): Offset = memScoped {
        val x = alloc<FloatVar>()
        val y = alloc<FloatVar>()
        Rnode_graph_get_node_position(graph, node, x.ptr, y.ptr)
        Offset(x.value, y.value)
    }

    fun selection(graph: Rid): Set<Any> =
        (0 until Rnode_graph_get_selection_count(graph)).mapNotNullTo(LinkedHashSet()) { nodeKeys[Rnode_graph_get_selected_node(graph, it)] }

    /** Before Raven deletes a node the user deleted, which would destroy its body with it: the body leaves it. */
    fun beforeUserDelete(graph: Rid, node: Int) = detachContent(graph, node)

    fun sync(graph: Rid, model: GraphModel) {
        if (Rwidget_is_valid(graph) != R_TRUE) return
        syncTypes(graph, model.pinTypes)
        forgetDeleted(graph)
        val wanted = model.nodes.associateBy { it.key }
        require(wanted.size == model.nodes.size) { "two nodes of a NodeGraph have the same key: keys must be unique" }
        for (node in nodes.values.toList()) if (node.key !in wanted) remove(graph, node)
        for (node in model.nodes) {
            val pinKeys = (node.inputs + node.outputs).map { it.key }
            require(pinKeys.size == pinKeys.toSet().size) { "two pins of the node ${node.key} have the same key: keys must be unique within a node" }
            val mirrored = nodes[node.key]
            if (mirrored == null || (!node.color.isSpecified && mirrored.node.color.isSpecified)) {
                // (Raven can't take a node's colour back: it is made again)
                mirrored?.let { remove(graph, it) }
                add(graph, node)
            } else {
                update(graph, mirrored, node)
            }
        }
        syncLinks(graph, model.links)
        syncSelection(graph, model.selection)
    }

    private fun syncTypes(graph: Rid, types: Map<String, PinType>) {
        for ((name, type) in types) {
            val before = pinTypes[name]
            if (type.color.isSpecified && type.color != before?.color) Rnode_graph_set_type_color(graph, name, type.color.red, type.color.green, type.color.blue)
            if (type.shape != (before?.shape ?: PinShape.Circle)) Rnode_graph_set_type_style(graph, name, "Shape", type.shape.raven)
        }
        // A type left out goes back to Raven's shape; its colour stays (Raven has no default to give back).
        for ((name, before) in pinTypes) if (name !in types && before.shape != PinShape.Circle) Rnode_graph_set_type_style(graph, name, "Shape", PinShape.Circle.raven)
        pinTypes = types
    }

    /** Drops the nodes Raven no longer has: the user deleted them. */
    private fun forgetDeleted(graph: Rid) {
        val live = HashSet<Int>()
        for (i in 0 until Rnode_graph_get_node_count(graph)) live += Rnode_graph_get_node(graph, i)
        for (node in nodes.values.toList()) if (node.id !in live) forget(node)
    }

    private fun forget(node: Node) {
        nodes.remove(node.key)
        nodeKeys.remove(node.id)
        (node.inputs + node.outputs).forEach { pinRefs.remove(it.id) }
    }

    private fun remove(graph: Rid, node: Node) {
        detachContent(graph, node.id)
        Rnode_graph_remove_node(graph, node.id)
        forget(node)
    }

    private fun detachContent(graph: Rid, node: Int) {
        val content = Rnode_graph_get_node_content(graph, node)
        if (content != R_INVALID_ID) Rwidget_remove_child(graph, content)
    }

    private fun add(graph: Rid, node: GraphNode) {
        val id = Rnode_graph_add_node(graph, node.title, node.position.x, node.position.y)
        val mirrored = Node(node.key, id, node)
        nodes[node.key] = mirrored
        nodeKeys[id] = node.key
        if (node.color.isSpecified) Rnode_graph_set_node_color(graph, id, node.color.red, node.color.green, node.color.blue)
        node.icon?.let { setIcon(graph, id, it) }
        node.badge?.let { Rnode_graph_set_node_badge(graph, id, it) }
        if (node.active) Rnode_graph_set_node_active(graph, id, R_TRUE)
        if (!node.deletable) Rnode_graph_set_node_deletable(graph, id, R_FALSE)
        if (node.badgeColor.isSpecified) setBadgeColor(graph, id, node.badgeColor)
        if (!node.animateIn) Rnode_graph_set_node_shown(graph, id)
        if (node.activeColor.isSpecified) setActiveColor(graph, id, node.activeColor)
        syncStyle(emptyMap(), node.style) { property, value -> Rnode_graph_set_node_style(graph, id, property, value) }
        syncPins(graph, mirrored, node.inputs, mirrored.inputs, output = false)
        syncPins(graph, mirrored, node.outputs, mirrored.outputs, output = true)
        contents[node.key]?.let { Rnode_graph_set_node_content(graph, id, it.widget) }
    }

    private fun update(graph: Rid, mirrored: Node, node: GraphNode) {
        val before = mirrored.node
        val id = mirrored.id
        if (node.title != before.title) Rnode_graph_set_node_title(graph, id, node.title)
        if (node.color.isSpecified && node.color != before.color) Rnode_graph_set_node_color(graph, id, node.color.red, node.color.green, node.color.blue)
        if (node.icon != before.icon) node.icon?.let { setIcon(graph, id, it) } ?: Rnode_graph_set_node_icon(graph, id, R_INVALID_ID)
        if (node.badge != before.badge) Rnode_graph_set_node_badge(graph, id, node.badge)
        if (node.active != before.active) Rnode_graph_set_node_active(graph, id, if (node.active) R_TRUE else R_FALSE)
        if (node.deletable != before.deletable) Rnode_graph_set_node_deletable(graph, id, if (node.deletable) R_TRUE else R_FALSE)
        if (node.badgeColor != before.badgeColor) setBadgeColor(graph, id, node.badgeColor)
        if (node.activeColor != before.activeColor) setActiveColor(graph, id, node.activeColor)
        syncStyle(before.style, node.style) { property, value -> Rnode_graph_set_node_style(graph, id, property, value) }
        // The user moves nodes: Raven's position is read back.
        if (position(graph, id) != node.position) Rnode_graph_set_node_position(graph, id, node.position.x, node.position.y)
        syncPins(graph, mirrored, node.inputs, mirrored.inputs, output = false)
        syncPins(graph, mirrored, node.outputs, mirrored.outputs, output = true)
        mirrored.node = node
    }

    /** An unspecified colour gives back the look's: Raven takes a negative component for it. */
    private fun setBadgeColor(graph: Rid, node: Int, color: Color) =
        if (color.isSpecified) Rnode_graph_set_node_badge_color(graph, node, color.red, color.green, color.blue) else Rnode_graph_set_node_badge_color(graph, node, -1f, -1f, -1f)

    /** Raven can't go back to its default ring: an unspecified colour is the theme's success colour, which it is. */
    private fun setActiveColor(graph: Rid, node: Int, color: Color) {
        val shown = if (color.isSpecified) color else ravenColor { r, g, b, a -> Rtheme_get_color(R_COLOR_SUCCESS, r, g, b, a) }
        Rnode_graph_set_node_active_color(graph, node, shown.red, shown.green, shown.blue)
    }

    private fun setIcon(graph: Rid, node: Int, icon: Painter) {
        Rnode_graph_set_node_icon(graph, node, icon.texture)
        icon.addViewer(graph)
    }

    private fun syncPins(graph: Rid, node: Node, wanted: List<GraphPin>, pins: MutableList<Pin>, output: Boolean) {
        var kept = 0
        while (kept < pins.size && kept < wanted.size && pins[kept].pin.identity() == wanted[kept].identity()) kept++
        for (i in 0 until kept) {
            syncPinExtras(graph, pins[i].id, pins[i].pin, wanted[i])
            pins[i].pin = wanted[i]
        }
        if (kept == pins.size && kept == wanted.size) return
        for (i in pins.indices.reversed()) if (i >= kept) {
            Rnode_graph_remove_pin(graph, pins[i].id)
            pinRefs.remove(pins[i].id)
            pins.removeAt(i)
        }
        for (i in kept until wanted.size) {
            val pin = wanted[i]
            val type = pin.type.ifEmpty { null }
            val id = if (output) Rnode_graph_add_output(graph, node.id, pin.label, type) else Rnode_graph_add_input(graph, node.id, pin.label, type)
            Rnode_graph_set_pin_name(graph, id, pin.key.toString())
            if (pin.multiple) Rnode_graph_set_pin_multiple(graph, id, R_TRUE)
            syncPinExtras(graph, id, GraphPin(pin.key), pin)
            pins += Pin(pin, id)
            pinRefs[id] = PinRef(node.key, pin.key)
        }
    }

    private fun syncPinExtras(graph: Rid, id: Int, before: GraphPin, pin: GraphPin) {
        if (pin.tag != before.tag) Rnode_graph_set_pin_tag(graph, id, pin.tag)
        if (pin.tagLit != before.tagLit) Rnode_graph_set_pin_tag_lit(graph, id, if (pin.tagLit) R_TRUE else R_FALSE)
        if (pin.emphasis != before.emphasis) Rnode_graph_set_pin_emphasis(graph, id, pin.emphasis.raven)
        syncStyle(before.style, pin.style) { property, value -> Rnode_graph_set_pin_style(graph, id, property, value) }
    }

    private fun pinId(ref: PinRef, output: Boolean): Int? {
        val node = nodes[ref.nodeKey] ?: return null
        return (if (output) node.outputs else node.inputs).firstOrNull { it.pin.key == ref.pinKey }?.id
    }

    /** A link's ends, which make it. */
    private fun GraphLink.ends() = GraphLink(from, to)

    // The app's links as last composed, by their ends, so an unlink reports the app's own.
    private var links: Map<GraphLink, GraphLink> = emptyMap()

    // Raven's links that were hidden, by id.
    private val hiddenLinks = HashSet<Int>()

    // The points Raven's links were given, by id (none: not there).
    private val linkWaypoints = HashMap<Int, List<Offset>>()

    /** The app's link with the ends of Raven's [link], or a link of those ends when the app has none. */
    fun linkOf(graph: Rid, link: Int): GraphLink? {
        val from = pinRefs[Rnode_graph_get_link_output(graph, link)] ?: return null
        val to = pinRefs[Rnode_graph_get_link_input(graph, link)] ?: return null
        return GraphLink(from, to).let { links[it] ?: it }
    }

    private fun syncLinks(graph: Rid, wantedLinks: List<GraphLink>) {
        val wanted = LinkedHashMap<GraphLink, GraphLink>()
        wantedLinks.forEach { link -> link.ends().let { if (it !in wanted) wanted[it] = link } }
        links = wanted
        val shown = HashMap<GraphLink, Int>()
        val live = HashSet<Int>()
        for (i in Rnode_graph_get_link_count(graph) - 1 downTo 0) {
            val link = Rnode_graph_get_link(graph, i)
            val ends = linkOf(graph, link)?.ends()
            if (ends == null || ends !in wanted || ends in shown) Rnode_graph_disconnect(graph, link) else {
                shown[ends] = link
                live += link
            }
        }
        hiddenLinks.retainAll(live)
        linkWaypoints.keys.retainAll(live)
        for ((ends, link) in wanted) {
            val id = shown[ends] ?: run {
                val from = pinId(link.from, output = true)
                val to = pinId(link.to, output = false)
                val made = if (from == null || to == null) 0 else Rnode_graph_connect(graph, from, to)
                if (made == 0) {
                    if (warnedLinks.add(ends)) layoutWarningSink("NodeGraph: the link from ${link.from} to ${link.to} can't be made (no such pins, or of different types), so it is left out")
                    return@run null
                }
                if (!link.animateIn) Rnode_graph_set_link_shown(graph, made)
                made
            } ?: continue
            if (link.hidden != (id in hiddenLinks)) {
                Rnode_graph_set_link_hidden(graph, id, if (link.hidden) R_TRUE else R_FALSE)
                if (link.hidden) hiddenLinks += id else hiddenLinks -= id
            }
            syncWaypoints(graph, id, link)
        }
    }

    private fun syncWaypoints(graph: Rid, id: Int, link: GraphLink) {
        var points = link.waypoints
        if (points.size > MaxWaypoints) {
            if (warnedLinks.add(link.ends())) layoutWarningSink("NodeGraph: the link from ${link.from} to ${link.to} has ${points.size} waypoints, more than $MaxWaypoints, so it goes through none")
            points = emptyList()
        }
        if (points == (linkWaypoints[id] ?: emptyList<Offset>())) return
        val xy = FloatArray(points.size * 2) { if (it % 2 == 0) points[it / 2].x else points[it / 2].y }
        if (xy.isEmpty()) Rnode_graph_set_link_waypoints(graph, id, null, 0)
        else xy.usePinned { Rnode_graph_set_link_waypoints(graph, id, it.addressOf(0), points.size) }
        if (points.isEmpty()) linkWaypoints -= id else linkWaypoints[id] = points
    }

    private fun syncSelection(graph: Rid, selection: Set<Any>) {
        val wanted = selection.filter { it in nodes }.toSet()
        if (selection(graph) == wanted) return
        Rnode_graph_clear_selection(graph)
        wanted.forEach { Rnode_graph_select_node(graph, nodes.getValue(it).id, R_TRUE) }
    }

    override fun place(parent: RavenNode, child: RavenNode) {
        val key = child.slotKey ?: return
        contents[key] = child
        nodes[key]?.let { Rnode_graph_set_node_content(parent.widget, it.id, child.widget) }
    }

    override fun unplace(parent: RavenNode, child: RavenNode, slotKey: Any?) {
        if (slotKey != null && contents[slotKey] === child) contents.remove(slotKey)
        if (Rwidget_is_valid(child.widget) == R_TRUE && Rwidget_get_parent(child.widget) == parent.widget) Rwidget_remove_child(parent.widget, child.widget)
    }
}

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

private val Preset = Property<NodeGraphPreset> { widget, preset -> Rnode_graph_set_preset(widget, preset.raven) }
private val ReadOnly = Property<Boolean> { widget, readOnly -> Rnode_graph_set_read_only(widget, readOnly.toRaven()) }
private val Grid = Property<Boolean> { widget, grid -> Rnode_graph_set_grid_visible(widget, grid.toRaven()) }
private val PinLabelWidth = Property<Dp> { widget, width -> Rnode_graph_set_pin_label_width(widget, if (width.isSpecified) width.value else 0f) }
private val Flow = Property<Boolean?> { widget, flow -> if (flow != null) Rnode_graph_set_flow_visible(widget, flow.toRaven()) }

/**
 * Raven's node graph over the app's [nodes] and [links]: nodes with input and output pins on a
 * canvas the user pans and zooms, and wires between the pins. The user's edits are proposals the
 * app takes, as a `ListView`'s selection is: a node moved calls [onNodeMove] on release, a link
 * made calls [canLink] first and then [onLink], a link pulled away calls [onUnlink], and the Delete
 * key removes nodes, calling [onNodeDelete], only when it is given (it otherwise removes selected
 * links only). The [selection] is a set of node keys. An edit the app doesn't take reverts.
 *
 * [content] is composed in each node, under its pins. [onNodeActivate] is a double click on a node;
 * [onContextMenu] a right click on a node (its key) or the canvas (null), at a point of the widget,
 * which does nothing without it; [onCanvasActivate] a double click on the empty canvas, at a point
 * of the canvas, which frames every node without it; [onWireDrop] a wire let go on nothing, to add
 * a node linked to it there; [onPinClick] a click on a pin, which with it neither detaches an
 * input's wire nor counts as a wire dropped.
 *
 * [state] moves the view. The look starts from [preset], and [pinTypes] colour and shape the pins
 * of each type and their links; the finer parts are the theme's. [readOnly] lets the user look but
 * not edit; [grid] shows the dots; [flow] runs the pulses along the links always (true), never
 * (false), or while the pointer is over the graph (null, Raven's). Pin labels wider than
 * [pinLabelWidth] are cut short with an ellipsis, and the nodes laid out so (unspecified: whole).
 */
@Composable
public fun NodeGraph(
    nodes: List<GraphNode>,
    links: List<GraphLink>,
    modifier: Modifier = Modifier,
    state: NodeGraphState = rememberNodeGraphState(),
    selection: Set<Any> = emptySet(),
    onSelectionChange: (Set<Any>) -> Unit = {},
    onNodeMove: (key: Any, position: Offset) -> Unit = { _, _ -> },
    canLink: (from: PinRef, to: PinRef) -> Boolean = { _, _ -> true },
    onLink: (from: PinRef, to: PinRef) -> Unit = { _, _ -> },
    onUnlink: (GraphLink) -> Unit = {},
    onNodeDelete: ((key: Any) -> Unit)? = null,
    onNodeActivate: (key: Any) -> Unit = {},
    onContextMenu: ((nodeKey: Any?, position: Offset) -> Unit)? = null,
    onCanvasActivate: ((position: Offset) -> Unit)? = null,
    onWireDrop: (from: PinRef, position: Offset) -> Unit = { _, _ -> },
    onPinClick: ((pin: PinRef) -> Unit)? = null,
    preset: NodeGraphPreset = NodeGraphPreset.Auto,
    pinTypes: Map<String, PinType> = emptyMap(),
    readOnly: Boolean = false,
    grid: Boolean = true,
    flow: Boolean? = null,
    pinLabelWidth: Dp = Dp.Unspecified,
    content: (@Composable (GraphNode) -> Unit)? = null,
) {
    val mirror = remember { NodeGraphMirror() }
    val follower = remember { NodeGraphFollower() }
    val model = GraphModel(nodes, links, selection, pinTypes, mirror)
    RavenWidget(NodeGraphWidget, modifier, {
        set(mirror) {
            childPlacer = it
            it.graph = widget
        }
        bind(follower)
        set(state) { follower.state = it }
        bind(preset, Preset)
        bind(readOnly, ReadOnly)
        bind(grid, Grid)
        bind(flow, Flow)
        bind(pinLabelWidth, PinLabelWidth)
        bind(model, WidgetModelShown) { model }
        bind({ output: Int, input: Int ->
            val from = mirror.pinOf(output)
            val to = mirror.pinOf(input)
            from != null && to != null && canLink(from, to)
        }, NodeGraphCanLink)
        bind({ link: Int -> mirror.linkOf(mirror.graph, link)?.let { onLink(it.from, it.to) } ?: Unit }, NodeGraphLinked)
        bind({ link: Int -> mirror.linkOf(mirror.graph, link)?.let(onUnlink) ?: Unit }, NodeGraphUnlinked)
        bind({ node: Int -> mirror.keyOf(node)?.let { onNodeMove(it, mirror.position(mirror.graph, node)) } ?: Unit }, NodeGraphMoved)
        bind({ _: Int -> onSelectionChange(mirror.selection(mirror.graph)) }, NodeGraphSelectionChanged)
        bind({ node: Int -> mirror.keyOf(node)?.let(onNodeActivate) ?: Unit }, NodeGraphActivated)
        bind({ pin: Int, x: Float, y: Float -> mirror.pinOf(pin)?.let { onWireDrop(it, Offset(x, y)) } ?: Unit }, NodeGraphWireDropped)
        bind({ x: Float, y: Float, zoom: Float -> follower.viewChanged(x, y, zoom) }, NodeGraphViewChanged)
        bindRegistered(onNodeDelete?.let { delete ->
            { node: Int ->
                mirror.beforeUserDelete(mirror.graph, node)
                mirror.keyOf(node)?.let(delete) ?: Unit
            }
        }, NodeGraphRemoved)
        bindRegistered(onContextMenu?.let { menu -> { node: Int, x: Float, y: Float -> menu(mirror.keyOf(node), Offset(x, y)) } }, NodeGraphContext)
        bindRegistered(onCanvasActivate?.let { activate -> { x: Float, y: Float -> activate(Offset(x, y)) } }, NodeGraphCanvasActivated)
        bindRegistered(onPinClick?.let { click -> { pin: Int, _: Float, _: Float -> mirror.pinOf(pin)?.let(click) ?: Unit } }, NodeGraphPinClicked)
    }) {
        if (content != null) {
            for (node in nodes) key(node.key) { RavenPlacedContentNode(ContentKind.Box, node.key) { content(node) } }
        }
    }
}

/**
 * Sets the style properties of [after] that [before] hadn't, or had otherwise, by Raven's names, and
 * gives back the default ("") of those [after] dropped. Raven reports a name or value it refuses.
 */
internal fun syncStyle(before: Map<String, String>, after: Map<String, String>, set: (property: String, value: String) -> Unit) {
    for ((property, value) in after) if (before[property] != value) set(property, value)
    for (property in before.keys) if (property !in after) set(property, "")
}
