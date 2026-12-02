package raven.sample.sketch

import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_LEFT_CTRL
import raven.cinterop.R_MOD_CTRL
import raven.cinterop.R_TRUE
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerType
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.longClick
import raven.compose.ui.test.pinch
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.stroke
import raven.compose.ui.test.swipe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The sketch pad, headless: a pen, its eraser, a finger, two fingers and a trackpad. */
class SketchTest {
    private val sketch = Sketch()

    private fun RavenTestScope.show() = setContent { SketchApp(sketch) }

    @Test
    fun aPenDrawsWithItsPressureAndItsTilt() = runRavenTest {
        show()
        onNodeWithTag("page").performPenInput { stroke(Offset(100f, 100f), Offset(300f, 100f), pressure = 0.5f, tilt = Offset(30f, 0f)) }
        val stroke = sketch.strokes.single()
        assertEquals(PointerType.Stylus, stroke.type)
        assertTrue(stroke.points.size >= 4)
        assertTrue(stroke.points.all { it.width == 5f }, stroke.points.toString())
        assertEquals(0.7f, stroke.shade, 0.001f, "half of the lean that shades the most")
        onNodeWithTag("count").assertTextEquals("1 strokes")
    }

    @Test
    fun theEraserErasesWhatItTouches() = runRavenTest {
        show()
        onNodeWithTag("page").performPenInput {
            stroke(Offset(100f, 100f), Offset(300f, 100f))
            stroke(Offset(100f, 300f), Offset(300f, 300f))
        }
        assertEquals(2, sketch.strokes.size)
        onNodeWithTag("page").performPenInput { eraser { stroke(Offset(200f, 60f), Offset(200f, 140f)) } }
        assertEquals(1, sketch.strokes.size)
        assertEquals(300f, sketch.strokes.single().points.first().y)
    }

    @Test
    fun aFingerDrawsToo() = runRavenTest {
        show()
        onNodeWithTag("page").performTouchInput { swipe(Offset(100f, 200f), Offset(300f, 220f)) }
        val stroke = sketch.strokes.single()
        assertEquals(PointerType.Touch, stroke.type)
        assertTrue(stroke.points.all { it.width == Sketch.PEN_WIDTH / 2 })
    }

    @OptIn(InternalComposeRavenApi::class)
    @Test
    fun thePageZoomsWithTwoFingersATrackpadAndCtrlWithTheWheel() = runRavenTest {
        show()
        onNodeWithTag("page").performTouchInput { pinch(Offset(240f, 200f), Offset(180f, 200f), Offset(260f, 200f), Offset(320f, 200f)) }
        assertTrue(sketch.zoom > 2f, "pinched: ${sketch.zoom}")
        assertEquals(0, sketch.strokes.size, "two fingers draw nothing")
        sketch.zoom = 1f
        onNodeWithTag("page").performTrackpadInput { pinch(2f) }
        assertEquals(2f, sketch.zoom, 0.01f)
        onNodeWithTag("zoom").assertTextEquals("Zoom 200%")
        val window = Rwidget_get_window(onNodeWithTag("page").fetchWidget())
        Rwindow_inject_key(window, R_KEY_LEFT_CTRL, R_TRUE, R_MOD_CTRL)
        onNodeWithTag("page").performMouseInput { scroll(3f) }
        Rwindow_inject_key(window, R_KEY_LEFT_CTRL, R_FALSE, 0u)
        assertTrue(sketch.zoom < 2f, "zoomed out: ${sketch.zoom}")
    }

    @Test
    fun aLongPressOnAStrokeOffersDelete() = runRavenTest {
        show()
        onNodeWithTag("page").performPenInput {
            stroke(Offset(100f, 100f), Offset(300f, 100f))
            // Out of reach: while a pen is near the screen, Raven takes a finger for the palm resting on it.
            leave()
        }
        onNodeWithTag("page").performTouchInput { longClick(Offset(400f, 400f)) }
        assertEquals(0, openMenuCount(), "nothing there")
        onNodeWithTag("page").performTouchInput { longClick(Offset(200f, 102f)) }
        assertEquals(1, openMenuCount())
        clickOpenMenuItem("Delete")
        waitForIdle()
        assertEquals(0, sketch.strokes.size)
    }
}
