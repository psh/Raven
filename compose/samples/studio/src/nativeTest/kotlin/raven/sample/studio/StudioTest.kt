@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.studio

import kotlin.math.roundToInt
import raven.compose.foundation.NodeGraphView
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_LOOK_RAVEN_DARK
import raven.cinterop.R_LOOK_RAVEN_LIGHT
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_PRESET_AUTO
import raven.cinterop.R_PRESET_BLUEPRINT
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rlook_get
import raven.cinterop.Rnode_graph_find_pin
import raven.cinterop.Rnode_graph_from_canvas
import raven.cinterop.Rnode_graph_get_link_count
import raven.cinterop.Rnode_graph_get_node
import raven.cinterop.Rnode_graph_get_node_content
import raven.cinterop.Rnode_graph_get_node_count
import raven.cinterop.Rnode_graph_get_node_position
import raven.cinterop.Rnode_graph_get_node_size
import raven.cinterop.Rnode_graph_get_node_title
import raven.cinterop.Rnode_graph_get_pin_position
import raven.cinterop.Rnode_graph_get_preset
import raven.cinterop.Rtimeline_get_item_count
import raven.cinterop.Rtimeline_get_preset
import raven.cinterop.Rtimeline_get_track_count
import raven.cinterop.Rtimeline_is_playing
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.GraphLink
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.foundation.PinRef
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import raven.cinterop.R_INVALID_ID

/** samples/studio: each control of Raven's examples/studio. */
class StudioTest {
    private fun RavenTestScope.show(studio: Studio) {
        setApplicationContent { StudioApp(studio, onCloseRequest = {}) }
        // (the Time node's icon loads on a worker thread, and widens the node once it is in)
        repeat(4) { frame() }
    }

    private fun RavenTestScope.graph(): Rid = onNodeWithTag("graph").fetchWidget()

    private fun nodeId(graph: Rid, title: String) =
        (0 until Rnode_graph_get_node_count(graph)).map { Rnode_graph_get_node(graph, it) }.first { Rnode_graph_get_node_title(graph, it).toRavenString() == title }

    private fun pair(call: (kotlinx.cinterop.CPointer<FloatVar>, kotlinx.cinterop.CPointer<FloatVar>) -> Unit) = memScoped {
        val x = alloc<FloatVar>()
        val y = alloc<FloatVar>()
        call(x.ptr, y.ptr)
        Offset(x.value, y.value)
    }

    /** A canvas point of the graph, in the window. */
    private fun inWindow(graph: Rid, canvas: Offset): Offset {
        val rect = widgetRect(graph)
        val at = pair { x, y -> Rnode_graph_from_canvas(graph, canvas.x, canvas.y, x, y) }
        return Offset(rect.x + at.x, rect.y + at.y)
    }

    private fun header(graph: Rid, title: String): Offset {
        val node = nodeId(graph, title)
        val size = pair { w, h -> Rnode_graph_get_node_size(graph, node, w, h) }
        return pair { x, y -> Rnode_graph_get_node_position(graph, node, x, y) } + Offset(size.x / 2, 10f)
    }

    private fun pinAt(graph: Rid, title: String, pin: String) = pair { x, y -> Rnode_graph_get_pin_position(graph, Rnode_graph_find_pin(graph, nodeId(graph, title), pin), x, y) }

    private fun RavenTestScope.drag(graph: Rid, from: Offset, to: Offset) {
        val window = Rwidget_get_window(graph)
        val start = inWindow(graph, from)
        val end = inWindow(graph, to)
        Rwindow_inject_mouse_move(window, start.x, start.y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        for (step in 1..4) (start + (end - start) * (step / 4f)).let { Rwindow_inject_mouse_move(window, it.x, it.y) }
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
    }

    @Test
    fun theGraphIsTheExamplesWithItsWidgetsInside() = runRavenTest {
        val studio = Studio()
        show(studio)
        val graph = graph()
        assertEquals(6, Rnode_graph_get_node_count(graph))
        assertEquals(6, Rnode_graph_get_link_count(graph))
        assertNotEquals(R_INVALID_ID, Rnode_graph_get_node_content(graph, nodeId(graph, "Noise")), "Noise holds its slider")
        assertNotEquals(R_INVALID_ID, Rnode_graph_get_node_content(graph, nodeId(graph, "Color ramp")), "the ramp its box and checkbox")
        onNodeWithTag("noise knob").assertValueEquals(0.4f.toDouble())
        onNodeWithTag("clamp").performClick()
        waitForIdle()
        assertFalse(studio.clamp)
        onNodeWithTag("ramp").performSelection(2)
        waitForIdle()
        assertEquals(2, studio.ramp)
    }

    @Test
    fun aLinkThatMakesALoopIsRefused() = runRavenTest {
        val studio = Studio()
        assertFalse(studio.canLink(PinRef("mix", "out"), PinRef("noise", "scale")), "Multiply already feeds from Noise")
        assertTrue(studio.canLink(PinRef("time", "seconds"), PinRef("noise", "scale")))
        show(studio)
        val graph = graph()
        drag(graph, pinAt(graph, "Multiply", "out"), pinAt(graph, "Noise", "scale"))
        assertEquals(6, studio.links.size, "refused")
        assertEquals(6, Rnode_graph_get_link_count(graph))
        drag(graph, pinAt(graph, "Time", "seconds"), pinAt(graph, "Noise", "scale"))
        assertEquals(7, studio.links.size)
        assertEquals(7, Rnode_graph_get_link_count(graph))
    }

    @Test
    fun theSelectionIsShownColouredAndDeleted() = runRavenTest {
        val studio = Studio()
        show(studio)
        val graph = graph()
        onNodeWithTag("selected").assertTextEquals("No node selected")
        drag(graph, header(graph, "Noise"), header(graph, "Noise"))
        onNodeWithTag("selected").assertTextEquals("Noise")
        studio.selection = setOf("noise", "mix")
        waitForIdle()
        onNodeWithTag("selected").assertTextEquals("2 nodes selected")

        onNodeWithTag("tint").performColorChange(Color(0xFF30D158))
        waitForIdle()
        assertEquals(listOf(Color(0xFF30D158), Color(0xFF30D158)), studio.nodes.filter { it.key in studio.selection }.map { it.color })
        assertEquals(Color(0xFFFF375F), studio.nodes.first { it.key == "uv" }.color, "a node not selected keeps its colour")

        Rwidget_focus(graph)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(4, Rnode_graph_get_node_count(graph))
        assertEquals(listOf(GraphLink(PinRef("ramp", "color"), PinRef("out", "base"))), studio.links, "their links went with them")
        assertEquals(1, Rnode_graph_get_link_count(graph))
        onNodeWithTag("selected").assertTextEquals("No node selected")
    }

    @Test
    fun aNodeIsAddedAndEveryNodeShown() = runRavenTest {
        val studio = Studio()
        show(studio)
        val graph = graph()
        onNodeWithTag("add").performClick()
        waitForIdle()
        assertEquals(7, Rnode_graph_get_node_count(graph))
        onNodeWithTag("selected").assertTextEquals("Remap 1")
        assertNotEquals(R_INVALID_ID, Rnode_graph_get_node_content(graph, nodeId(graph, "Remap 1")), "with its slider inside")
        assertEquals(0.5f, studio.knobs["remap1"])

        studio.graphState.view = NodeGraphView(Offset(2000f, 2000f), 1.5f)
        waitForIdle()
        onNodeWithTag("zoom").assertTextEquals("150%")
        onNodeWithTag("frame").performClick()
        waitForIdle()
        val view = studio.graphState.view
        assertTrue(view.zoom < 1.5f && view.center.x < 2000f, "framed on every node: $view")
        onNodeWithTag("zoom").assertTextEquals("${(view.zoom * 100f).roundToInt()}%")
    }

    @Test
    fun theZoomReadoutFollowsTheWheel() = runRavenTest {
        val studio = Studio()
        show(studio)
        studio.graphState.view = NodeGraphView(Offset(0f, 0f), 1f)
        waitForIdle()
        onNodeWithTag("zoom").assertTextEquals("100%")
        onNodeWithTag("graph").performMouseInput {
            moveTo(Offset(200f, 150f))
            scroll(-1f)
        }
        waitForIdle()
        assertTrue(studio.graphState.view.zoom > 1f, "zoomed in by the wheel: ${studio.graphState.view}")
        onNodeWithTag("zoom").assertTextEquals("${(studio.graphState.view.zoom * 100f).roundToInt()}%")
    }

    @Test
    fun theTimelinePlaysPausesAndShowsTheTime() = runRavenTest {
        val studio = Studio()
        show(studio)
        val timeline = onNodeWithTag("timeline").fetchWidget()
        assertEquals(4, Rtimeline_get_track_count(timeline))
        assertEquals(16, Rtimeline_get_item_count(timeline), "14 clips and keys, and 2 markers")
        onNodeWithTag("time").assertTextEquals("0:02:12")
        assertEquals("0:11:23", timeText(11.95))

        onNodeWithTag("play").performClick()
        waitForIdle()
        assertEquals(R_TRUE, Rtimeline_is_playing(timeline))
        assertTrue(studio.timelineState.isPlaying)
        onNodeWithTag("play label").assertTextEquals("Pause")
        onNodeWithTag("play").performClick()
        waitForIdle()
        assertFalse(studio.timelineState.isPlaying)
        onNodeWithTag("play label").assertTextEquals("Play")

        // At the end, Play starts again from the start.
        studio.timelineState.seek(Studio.Duration)
        onNodeWithTag("play").performClick()
        waitForIdle()
        assertTrue(studio.timelineState.time < 1.0, "from the start: ${studio.timelineState.time}")
        assertTrue(studio.timelineState.loop)
        studio.timelineState.pause()
    }

    @Test
    fun theLookAndTheThemeAreChosen() = runRavenTest {
        val studio = Studio()
        show(studio)
        val graph = graph()
        val timeline = onNodeWithTag("timeline").fetchWidget()
        assertEquals(R_PRESET_AUTO, Rnode_graph_get_preset(graph))
        onNodeWithTag("look").performSelection(2)
        waitForIdle()
        assertEquals(R_PRESET_BLUEPRINT, Rnode_graph_get_preset(graph))
        assertEquals(R_PRESET_BLUEPRINT, Rtimeline_get_preset(timeline))

        assertEquals(R_LOOK_RAVEN_DARK, Rlook_get())
        onNodeWithTag("theme").performSelection(1)
        waitForIdle()
        assertEquals(StudioTheme.Light, studio.theme)
        assertEquals(R_LOOK_RAVEN_LIGHT, Rlook_get())
    }
}
