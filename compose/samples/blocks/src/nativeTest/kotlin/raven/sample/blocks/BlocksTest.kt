@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.blocks

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rblock_editor_get_position
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.BlockEditorState
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** samples/blocks: a turtle's script picked with a click, run block by block, and its path drawn. */
class BlocksTest {
    private fun close(a: Offset, b: Offset) = abs(a.x - b.x) < 0.01f && abs(a.y - b.y) < 0.01f

    /** The square the starting program draws, from the middle, heading up, then clockwise. */
    private val square = listOf(
        Offset(0f, 0f) to Offset(0f, -80f), Offset(0f, -80f) to Offset(80f, -80f),
        Offset(80f, -80f) to Offset(80f, 0f), Offset(80f, 0f) to Offset(0f, 0f),
    )

    private fun assertSquare(segments: List<Segment>) {
        assertEquals(4, segments.size, "four sides: $segments")
        segments.zip(square).forEach { (segment, side) -> assertTrue(close(segment.from, side.first) && close(segment.to, side.second), "$segment, not $side") }
    }

    @Test
    fun aScriptClickedAndRunDrawsItsPath() = runRavenTest {
        val world = TurtleWorld(BlockEditorState())
        setContent { BlocksScreen(world, stepMillis = 1) }
        frame()
        val script = world.editor.scripts().single()
        assertEquals("start", script.kind)

        // A click on the script's hat picks it (the palette is 210 dp wide, the canvas after it).
        val editor = onNodeWithTag("blocks").fetchWidget()
        val at = memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            Rblock_editor_get_position(editor, script.id, x.ptr, y.ptr)
            Offset(x.value, y.value)
        }
        val view = world.editor.view()
        val rect = widgetRect(editor)
        val window = Rwidget_get_window(editor)
        Rwindow_inject_mouse_move(window, rect.x + 210f + (at.x - view.origin.x + 20f) * view.zoom, rect.y + (at.y - view.origin.y + 20f) * view.zoom)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertEquals(script.id, world.picked)
        onNodeWithTag("hint").assertTextEquals("Run steps through the script clicked last")

        onNodeWithTag("run").performClick()
        waitForIdle()
        var frames = 0
        while (world.run != null && frames++ < 500) mainClock.advanceTimeBy(1)
        assertEquals(null, world.run, "the run ended")
        assertSquare(world.segments)
        // The pen up, a step aside; the condition false, the long move skipped.
        assertTrue(close(Offset(0f, -120f), world.turtle.position), "${world.turtle}")
        assertFalse(world.turtle.penDown)

        onNodeWithTag("clear").performClick()
        waitForIdle()
        assertEquals(emptyList(), world.segments)
    }

    @Test
    fun theTraceUnrollsRepeatsAndReadsConditions() = runRavenTest {
        val world = TurtleWorld(BlockEditorState())
        setContent { BlocksScreen(world) }
        frame()
        val steps = trace(world.editor.scripts().single())
        // start, pen down, repeat, 4 x (move, turn), pen up, move, if.
        assertEquals(1 + 1 + 1 + 8 + 1 + 1 + 1, steps.size)
        assertSquare(steps.mapNotNull { it.segment })
        val condition = generateSequence(world.editor.scripts().single()) { it.next }.first { it.kind == "if" }
        val penDown = trace(condition, Turtle(penDown = true))
        assertTrue(penDown.any { it.turtle.position.y < -900f }, "with the pen down, the condition runs the long move")
    }
}
