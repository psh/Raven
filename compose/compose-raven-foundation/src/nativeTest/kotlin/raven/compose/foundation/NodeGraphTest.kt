package raven.compose.foundation

import kotlinx.cinterop.invoke
import raven.cinterop.Rnode_graph_get_view
import raven.compose.ui.callbackUserData
import raven.compose.ui.onNodeGraphViewChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.RMouseButton
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_MOUSE_RIGHT
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rnode_graph_find_pin
import raven.cinterop.Rnode_graph_from_canvas
import raven.cinterop.Rnode_graph_get_input
import raven.cinterop.Rnode_graph_get_link_at
import raven.cinterop.Rnode_graph_get_pin_label_width
import raven.cinterop.Rnode_graph_get_tag_at
import raven.cinterop.Rnode_graph_get_link
import raven.cinterop.Rnode_graph_get_link_count
import raven.cinterop.Rnode_graph_get_link_waypoints
import raven.cinterop.Rnode_graph_get_node
import raven.cinterop.Rnode_graph_get_node_content
import raven.cinterop.Rnode_graph_get_node_count
import raven.cinterop.Rnode_graph_get_node_position
import raven.cinterop.Rnode_graph_get_node_size
import raven.cinterop.Rnode_graph_get_node_title
import raven.cinterop.Rnode_graph_get_pin_label
import raven.cinterop.Rnode_graph_get_pin_position
import raven.cinterop.Rnode_graph_is_node_selected
import raven.cinterop.Rnode_graph_set_view
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.unit.Dp
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** NodeGraph over Raven's node graph, its edits controlled, and NodeGraphState. */
class NodeGraphTest {
    private fun RavenTestScope.graph(): Rid = onNodeWithTag("graph").fetchWidget()

    private fun nodeIds(graph: Rid) = List(Rnode_graph_get_node_count(graph)) { Rnode_graph_get_node(graph, it) }

    private fun titles(graph: Rid) = nodeIds(graph).map { Rnode_graph_get_node_title(graph, it).toRavenString() }

    private fun node(graph: Rid, title: String) = nodeIds(graph).first { Rnode_graph_get_node_title(graph, it).toRavenString() == title }

    private fun pin(graph: Rid, title: String, pin: String) = Rnode_graph_find_pin(graph, node(graph, title), pin)

    private fun pair(call: (kotlinx.cinterop.CPointer<FloatVar>, kotlinx.cinterop.CPointer<FloatVar>) -> Unit): Offset = memScoped {
        val x = alloc<FloatVar>()
        val y = alloc<FloatVar>()
        call(x.ptr, y.ptr)
        Offset(x.value, y.value)
    }

    private fun position(graph: Rid, title: String) = pair { x, y -> Rnode_graph_get_node_position(graph, node(graph, title), x, y) }

    private fun pinAt(graph: Rid, pin: Int) = pair { x, y -> Rnode_graph_get_pin_position(graph, pin, x, y) }

    /** The middle of a node's header, on the canvas. */
    private fun header(graph: Rid, title: String): Offset {
        val size = pair { w, h -> Rnode_graph_get_node_size(graph, node(graph, title), w, h) }
        return position(graph, title) + Offset(size.x / 2, 10f)
    }

    /** A canvas point in the window. */
    private fun window(graph: Rid, canvas: Offset): Offset {
        val rect = widgetRect(graph)
        val at = pair { x, y -> Rnode_graph_from_canvas(graph, canvas.x, canvas.y, x, y) }
        return Offset(rect.x + at.x, rect.y + at.y)
    }

    private fun RavenTestScope.drag(graph: Rid, from: Offset, to: Offset) {
        val window = Rwidget_get_window(graph)
        val start = window(graph, from)
        val end = window(graph, to)
        Rwindow_inject_mouse_move(window, start.x, start.y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        for (step in 1..4) {
            val at = start + (end - start) * (step / 4f)
            Rwindow_inject_mouse_move(window, at.x, at.y)
        }
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
    }

    private fun RavenTestScope.click(graph: Rid, canvas: Offset, button: RMouseButton = R_MOUSE_LEFT, times: Int = 1) {
        val window = Rwidget_get_window(graph)
        val at = window(graph, canvas)
        Rwindow_inject_mouse_move(window, at.x, at.y)
        repeat(times) {
            Rwindow_inject_mouse_button(window, button, R_TRUE)
            Rwindow_inject_mouse_button(window, button, R_FALSE)
        }
        waitForIdle()
    }

    private val noise = GraphNode(
        "noise", "Noise", Offset(40f, 60f),
        inputs = listOf(GraphPin("scale", "Scale", "number")),
        outputs = listOf(GraphPin("value", "Value", "number")),
    )
    private val blend = GraphNode(
        "blend", "Blend", Offset(360f, 90f),
        inputs = listOf(GraphPin("a", "A", "number"), GraphPin("b", "B", "number")),
        outputs = listOf(GraphPin("out", "Result", "number")),
    )
    private val color = GraphNode("color", "Color", Offset(40f, 260f), outputs = listOf(GraphPin("rgb", "RGB", "color")))
    private val toBlend = GraphLink(PinRef("noise", "value"), PinRef("blend", "a"))

    @Test
    fun nodesPinsAndLinksAreDiffedByKey() = runRavenTest {
        var nodes by mutableStateOf(listOf(noise, blend))
        var links by mutableStateOf(listOf(toBlend))
        setContent { NodeGraph(nodes, links, Modifier.size(800.dp, 500.dp).testTag("graph")) }
        val graph = graph()
        assertEquals(listOf("Noise", "Blend"), titles(graph))
        assertEquals(1, Rnode_graph_get_link_count(graph))
        val blendId = node(graph, "Blend")
        assertEquals("B", Rnode_graph_get_pin_label(graph, Rnode_graph_get_input(graph, blendId, 1)).toRavenString())

        // Changed in place: the same Raven node.
        nodes = listOf(noise, blend.copy(title = "Mix", inputs = listOf(GraphPin("a", "A", "number"), GraphPin("c", "C", "number"))))
        waitForIdle()
        assertEquals(listOf("Noise", "Mix"), titles(graph))
        assertEquals(blendId, node(graph, "Mix"))
        assertEquals("C", Rnode_graph_get_pin_label(graph, Rnode_graph_get_input(graph, blendId, 1)).toRavenString())
        assertEquals(1, Rnode_graph_get_link_count(graph), "the link to the kept pin stays")

        // Added, removed, and a link to a pin that went.
        nodes = listOf(blend, color)
        links = listOf(GraphLink(PinRef("noise", "value"), PinRef("blend", "b")))
        waitForIdle()
        assertEquals(listOf("Blend", "Color"), titles(graph))
        assertEquals(blendId, node(graph, "Blend"), "Blend changed back in place")
        assertEquals(0, Rnode_graph_get_link_count(graph), "its output went with Noise")

        nodes = listOf(noise, blend, color)
        links = listOf(toBlend, GraphLink(PinRef("noise", "value"), PinRef("blend", "b")))
        waitForIdle()
        assertEquals(2, Rnode_graph_get_link_count(graph), "an output feeds several inputs")
        links = listOf(toBlend)
        waitForIdle()
        assertEquals(1, Rnode_graph_get_link_count(graph))
    }

    @Test
    fun aLinksWaypointsChangeInPlace() = runRavenTest {
        var points by mutableStateOf(listOf(Offset(250f, 300f), Offset(330f, 300f)))
        setContent { NodeGraph(listOf(noise, blend), listOf(toBlend.copy(waypoints = points)), Modifier.size(800.dp, 500.dp).testTag("graph")) }
        val graph = graph()
        val link = Rnode_graph_get_link(graph, 0)
        fun read(): List<Offset> = memScoped {
            val xy = allocArray<FloatVar>(32)
            val count = Rnode_graph_get_link_waypoints(graph, link, xy, 16)
            List(count) { Offset(xy[it * 2], xy[it * 2 + 1]) }
        }
        assertEquals(points, read())

        points = listOf(Offset(200f, 40f))
        waitForIdle()
        assertEquals(link, Rnode_graph_get_link(graph, 0), "the same link")
        assertEquals(points, read())

        points = emptyList()
        waitForIdle()
        assertEquals(link, Rnode_graph_get_link(graph, 0))
        assertEquals(emptyList(), read())
    }

    @Test
    fun aMoveIsControlled() = runRavenTest {
        var nodes by mutableStateOf(listOf(noise, blend))
        var take = true
        val moved = mutableListOf<Pair<Any, Offset>>()
        setContent {
            NodeGraph(
                nodes, emptyList(), Modifier.size(800.dp, 500.dp).testTag("graph"),
                onNodeMove = { key, at ->
                    moved += key to at
                    if (take) nodes = nodes.map { if (it.key == key) it.copy(position = at) else it }
                },
            )
        }
        val graph = graph()
        frame()
        val start = header(graph, "Noise")
        drag(graph, start, start + Offset(60f, 30f))
        assertEquals("noise", moved.single().first)
        val reported = moved.single().second
        assertTrue(abs(reported.x - 100f) < 2f && abs(reported.y - 90f) < 2f, "moved by about (60, 30): $reported")
        assertEquals(reported, position(graph, "Noise"))

        take = false
        drag(graph, header(graph, "Noise"), header(graph, "Noise") + Offset(80f, 0f))
        assertEquals(2, moved.size)
        assertEquals(reported, position(graph, "Noise"), "refused, it goes back")
    }

    @Test
    fun aLinkIsAskedForThenControlled() = runRavenTest {
        var links by mutableStateOf(emptyList<GraphLink>())
        var allow = false
        var take = true
        val made = mutableListOf<Pair<PinRef, PinRef>>()
        val unlinked = mutableListOf<GraphLink>()
        setContent {
            NodeGraph(
                listOf(noise, blend), links, Modifier.size(800.dp, 500.dp).testTag("graph"),
                canLink = { _, _ -> allow },
                onLink = { from, to -> made += from to to; if (take) links = links + GraphLink(from, to) },
                onUnlink = { link -> unlinked += link; if (take) links = links - link },
            )
        }
        val graph = graph()
        frame()
        val output = pinAt(graph, pin(graph, "Noise", "value"))
        val input = pinAt(graph, pin(graph, "Blend", "a"))
        drag(graph, output, input)
        assertEquals(emptyList(), made, "canLink refused it")
        assertEquals(0, Rnode_graph_get_link_count(graph))

        allow = true
        drag(graph, output, input)
        assertEquals(listOf(PinRef("noise", "value") to PinRef("blend", "a")), made)
        assertEquals(listOf(toBlend), links)
        assertEquals(1, Rnode_graph_get_link_count(graph))

        // Pulled away from its input and let go: the app is asked to unlink, and refuses.
        take = false
        drag(graph, input, input + Offset(0f, 150f))
        assertEquals(listOf(toBlend), unlinked)
        assertEquals(1, Rnode_graph_get_link_count(graph), "refused, the link is made again")

        take = true
        drag(graph, input, input + Offset(0f, 150f))
        assertEquals(emptyList(), links)
        assertEquals(0, Rnode_graph_get_link_count(graph))
    }

    @Test
    fun theSelectionIsControlled() = runRavenTest {
        var selection by mutableStateOf(emptySet<Any>())
        var take = true
        val reported = mutableListOf<Set<Any>>()
        setContent {
            NodeGraph(
                listOf(noise, blend), emptyList(), Modifier.size(800.dp, 500.dp).testTag("graph"),
                selection = selection, onSelectionChange = { reported += it; if (take) selection = it },
            )
        }
        val graph = graph()
        frame()
        click(graph, header(graph, "Blend"))
        assertEquals(setOf<Any>("blend"), reported.last())
        assertEquals(R_TRUE, Rnode_graph_is_node_selected(graph, node(graph, "Blend")))

        take = false
        click(graph, header(graph, "Noise"))
        assertEquals(setOf<Any>("noise"), reported.last())
        assertEquals(R_FALSE, Rnode_graph_is_node_selected(graph, node(graph, "Noise")), "refused, it goes back")
        assertEquals(R_TRUE, Rnode_graph_is_node_selected(graph, node(graph, "Blend")))

        selection = setOf("noise", "blend")
        waitForIdle()
        assertEquals(R_TRUE, Rnode_graph_is_node_selected(graph, node(graph, "Noise")), "the app's own selection")
    }

    @Test
    fun deletingIsTheAppsAndABodySurvivesARefusal() = runRavenTest {
        var nodes by mutableStateOf(listOf(noise, blend))
        var listen by mutableStateOf(false)
        var take = false
        val deleted = mutableListOf<Any>()
        setContent {
            NodeGraph(
                nodes, listOf(toBlend), Modifier.size(800.dp, 500.dp).testTag("graph"),
                selection = setOf("noise"),
                onNodeDelete = if (listen) { key -> deleted += key; if (take) nodes = nodes.filter { it.key != key } } else null,
            ) { node -> Text("body of ${node.title}", Modifier.testTag("body-${node.key}")) }
        }
        val graph = graph()
        frame()
        assertNotEquals(R_INVALID_ID, Rnode_graph_get_node_content(graph, node(graph, "Noise")), "the body is composed in the node")
        assertEquals("body of Noise", onNodeWithTag("body-noise").fetchText())

        Rwidget_focus(graph)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(2, Rnode_graph_get_node_count(graph), "without onNodeDelete, Delete removes no node")

        listen = true
        waitForIdle()
        Rwidget_focus(graph)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(listOf<Any>("noise"), deleted)
        assertEquals(listOf("Noise", "Blend").toSet(), titles(graph).toSet(), "refused, it is made again")
        val body = onNodeWithTag("body-noise").fetchWidget()
        assertEquals(R_TRUE, Rwidget_is_valid(body), "its body lives on")
        assertNotEquals(R_INVALID_ID, Rnode_graph_get_node_content(graph, node(graph, "Noise")), "and is placed in it again")
        assertEquals(1, Rnode_graph_get_link_count(graph), "with its link")

        take = true
        Rwidget_focus(graph)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(listOf("Blend"), titles(graph))
        assertEquals(0, Rnode_graph_get_link_count(graph))
    }

    @Test
    fun theEventsReportKeysAndPoints() = runRavenTest {
        val activated = mutableListOf<Any>()
        val menus = mutableListOf<Any?>()
        val canvas = mutableListOf<Offset>()
        val drops = mutableListOf<PinRef>()
        val pins = mutableListOf<PinRef>()
        var clicks by mutableStateOf(false)
        setContent {
            NodeGraph(
                listOf(noise, blend), emptyList(), Modifier.size(800.dp, 500.dp).testTag("graph"),
                onNodeActivate = { activated += it },
                onContextMenu = { key, _ -> menus += key },
                onCanvasActivate = { canvas += it },
                onWireDrop = { from, _ -> drops += from },
                onPinClick = if (clicks) { pin -> pins += pin } else null,
            )
        }
        val graph = graph()
        frame()
        click(graph, header(graph, "Blend"), times = 2)
        assertEquals(listOf<Any>("blend"), activated)
        click(graph, header(graph, "Noise"), R_MOUSE_RIGHT)
        click(graph, Offset(250f, 420f), R_MOUSE_RIGHT)
        assertEquals(listOf<Any?>("noise", null), menus)
        click(graph, Offset(250f, 420f), times = 2)
        assertEquals(1, canvas.size)
        assertTrue(abs(canvas.single().x - 250f) < 2f && abs(canvas.single().y - 420f) < 2f, "on the canvas: $canvas")

        val output = pinAt(graph, pin(graph, "Noise", "value"))
        drag(graph, output, Offset(250f, 420f))
        assertEquals(listOf(PinRef("noise", "value")), drops)

        clicks = true
        waitForIdle()
        click(graph, pinAt(graph, pin(graph, "Blend", "out")))
        assertEquals(listOf(PinRef("blend", "out")), pins)
    }

    /** The pin whose tag is somewhere left of [pin]'s dot, scanning the widget's points: an input's tag is outside its node, on the left. */
    private fun tagLeftOf(graph: Rid, pin: Int): Int {
        val canvas = pinAt(graph, pin)
        val at = pair { x, y -> Rnode_graph_from_canvas(graph, canvas.x, canvas.y, x, y) }
        for (dx in 4..120 step 2) {
            val found = Rnode_graph_get_tag_at(graph, at.x - dx, at.y)
            if (found != 0) return found
        }
        return 0
    }

    /** A link found on the vertical line halfway between two pins (a wire hangs and curves), or 0. */
    private fun linkBetween(graph: Rid, output: Int, input: Int): Int {
        val mid = (pinAt(graph, output) + pinAt(graph, input)) / 2f
        val at = pair { x, y -> Rnode_graph_from_canvas(graph, mid.x, mid.y, x, y) }
        for (dy in -150..250 step 2) {
            val found = Rnode_graph_get_link_at(graph, at.x, at.y + dy)
            if (found != 0) return found
        }
        return 0
    }

    @Test
    fun theExtrasChangeInPlace() = runRavenTest {
        var tag by mutableStateOf<String?>(null)
        var lit by mutableStateOf(false)
        var emphasis by mutableStateOf(PinEmphasis.Normal)
        var hidden by mutableStateOf(false)
        var badge by mutableStateOf(Color.Unspecified)
        var width by mutableStateOf(Dp.Unspecified)
        val unlinked = mutableListOf<GraphLink>()
        setContent {
            val a = GraphPin("a", "A long label for A", "number", tag = tag, tagLit = lit, emphasis = emphasis)
            NodeGraph(
                listOf(noise, blend.copy(inputs = listOf(a, GraphPin("b", "B", "number")), badge = "1", badgeColor = badge, animateIn = false)),
                listOf(toBlend.copy(hidden = hidden, animateIn = false)),
                Modifier.size(800.dp, 500.dp).testTag("graph"),
                pinLabelWidth = width,
                onUnlink = { unlinked += it },
            )
        }
        val graph = graph()
        frame()
        val input = pin(graph, "Blend", "a")
        val output = pin(graph, "Noise", "value")
        assertEquals(0, tagLeftOf(graph, input), "no tag yet")
        assertNotEquals(0, linkBetween(graph, output, input), "the link is drawn")

        tag = "NET1"
        lit = true
        emphasis = PinEmphasis.Highlighted
        badge = Color(0xFF30A46C)
        waitForIdle()
        frame()
        assertEquals(input, pin(graph, "Blend", "a"), "the pin changed in place, not made again")
        assertEquals(input, tagLeftOf(graph, input), "its tag is beside it")

        hidden = true
        waitForIdle()
        frame()
        assertEquals(1, Rnode_graph_get_link_count(graph), "a hidden link stays")
        assertEquals(0, linkBetween(graph, output, input), "but is never under the pointer")
        hidden = false
        waitForIdle()
        frame()
        assertNotEquals(0, linkBetween(graph, output, input))
        assertEquals(emptyList(), unlinked)

        tag = null
        emphasis = PinEmphasis.Normal
        badge = Color.Unspecified
        width = 40.dp
        waitForIdle()
        assertEquals(40f, Rnode_graph_get_pin_label_width(graph))
        width = Dp.Unspecified
        waitForIdle()
        assertEquals(0f, Rnode_graph_get_pin_label_width(graph), "unspecified: every label whole")
        frame()
        assertEquals(0, tagLeftOf(graph, input), "the tag taken away")
    }

    @Test
    fun anUnlinkReportsTheAppsOwnLink() = runRavenTest {
        val hiddenLink = GraphLink(PinRef("noise", "value"), PinRef("blend", "b"), hidden = true)
        var links by mutableStateOf(listOf(toBlend, hiddenLink))
        setContent {
            NodeGraph(
                listOf(noise, blend), links, Modifier.size(800.dp, 500.dp).testTag("graph"),
                onUnlink = { links = links - it },
            )
        }
        val graph = graph()
        frame()
        assertEquals(2, Rnode_graph_get_link_count(graph))
        val input = pinAt(graph, pin(graph, "Blend", "a"))
        drag(graph, input, input + Offset(0f, 150f))
        assertEquals(listOf(hiddenLink), links, "the app's link, its hidden flag and all, is the one removed")
        assertEquals(1, Rnode_graph_get_link_count(graph))
    }

    @Test
    fun theStateMovesTheView() = runRavenTest {
        val state = NodeGraphState()
        state.view = NodeGraphView(Offset(100f, 50f), 2f)
        assertEquals(NodeGraphView(Offset(100f, 50f), 2f), state.view, "not shown yet: kept")
        setContent { NodeGraph(listOf(noise, blend), emptyList(), Modifier.size(800.dp, 500.dp).testTag("graph"), state = state) }
        val graph = graph()
        frame()
        assertEquals(NodeGraphView(Offset(100f, 50f), 2f), raven(graph), "set before it was shown, applied once it is")
        assertEquals(NodeGraphView(Offset(100f, 50f), 2f), state.view)
        val widget = state.fromCanvas(Offset(100f, 50f))
        val back = state.toCanvas(widget)
        assertTrue(abs(back.x - 100f) < 0.01f && abs(back.y - 50f) < 0.01f)
        state.frameAll()
        assertNotEquals(NodeGraphView(Offset(100f, 50f), 2f), state.view, "framed on the nodes")
        assertEquals(raven(graph), state.view, "read from Raven after frameAll")
    }

    private fun raven(graph: Rid): NodeGraphView = memScoped {
        val x = alloc<FloatVar>()
        val y = alloc<FloatVar>()
        val zoom = alloc<FloatVar>()
        Rnode_graph_get_view(graph, x.ptr, y.ptr, zoom.ptr)
        NodeGraphView(Offset(x.value, y.value), zoom.value)
    }

    @Test
    fun theViewFollowsRavensCallbackAndWhatTheAppSetsIsntEchoed() = runRavenTest {
        val state = NodeGraphState()
        val seen = mutableListOf<NodeGraphView>()
        setContent {
            seen += state.view
            NodeGraph(listOf(noise, blend), emptyList(), Modifier.size(800.dp, 500.dp).testTag("graph"), state = state)
        }
        val graph = graph()
        frame()
        assertEquals(raven(graph), state.view, "the graph's own view to start with")
        // The user zooms: Raven's callback, as Raven sends it.
        Rnode_graph_set_view(graph, 40f, 30f, 1.5f)
        val node = onNodeWithTag("graph").fetchNode()
        onNodeGraphViewChanged.invoke(graph, 40f, 30f, 1.5f, node.callbackUserData)
        waitForIdle()
        assertEquals(NodeGraphView(Offset(40f, 30f), 1.5f), state.view)
        assertEquals(NodeGraphView(Offset(40f, 30f), 1.5f), seen.last(), "observed: the composition read it again")
        // The app sets it: the graph goes there, and nothing comes back.
        val before = seen.size
        state.view = NodeGraphView(Offset(-10f, 5f), 0.5f)
        waitForIdle()
        frame()
        assertEquals(NodeGraphView(Offset(-10f, 5f), 0.5f), raven(graph))
        assertEquals(NodeGraphView(Offset(-10f, 5f), 0.5f), state.view)
        assertEquals(before + 1, seen.size, "one recomposition, for the app's own change")
    }

    @Test
    fun aRememberedStateStartsAtItsView() = runRavenTest {
        lateinit var state: NodeGraphState
        setContent {
            state = rememberNodeGraphState(center = Offset(200f, 120f), zoom = 2f)
            NodeGraph(listOf(noise, blend), emptyList(), Modifier.size(800.dp, 500.dp).testTag("graph"), state = state)
        }
        frame()
        assertEquals(NodeGraphView(Offset(200f, 120f), 2f), raven(graph()))
        assertEquals(NodeGraphView(Offset(200f, 120f), 2f), state.view)
    }
}
