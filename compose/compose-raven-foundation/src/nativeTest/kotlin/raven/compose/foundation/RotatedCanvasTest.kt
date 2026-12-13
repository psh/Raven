@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rpixels_free
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_capture
import raven.cinterop.Rwindow_get_scale
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.RavenHost
import raven.compose.ui.Window
import raven.compose.ui.clip
import raven.compose.ui.graphics.CircleShape
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.rememberWindowState
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import raven.compose.ui.graphics.drawscope.rotate
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Size
import raven.compose.ui.unit.sp

/**
 * DrawScope.rotate in a Canvas, read from frames drawn on headless Vulkan (spec section 6,
 * Rotation). The Canvas is 100 by 100 at the window's corner, on blue; where Raven can't start on
 * headless Vulkan, the tests print why and pass.
 */
class RotatedCanvasTest {
    private val red = Color(1f, 0f, 0f)

    @Test
    fun aTurnedRectIsADiamond() = shot({
        Canvas(Modifier.size(100.dp)) {
            rotate(45f) { drawRect(red, topLeft = Offset(25f, 25f), size = Size(50f, 50f)) }
        }
    }) { at ->
        assertTrue(at(50f, 50f).isRed, "the middle")
        assertTrue(at(50f, 18f).isRed, "the top tip, above where the square's top was: ${at(50f, 18f)}")
        assertTrue(!at(28f, 28f).isRed, "a corner of the square, outside the diamond: ${at(28f, 28f)}")
    }

    @Test
    fun turnedTextRunsDownThePage() = shot({
        Canvas(Modifier.size(100.dp)) {
            rotate(90f, pivot = Offset(50f, 50f)) { drawText("MMMMMM", Offset(10f, 40f), Color.White, fontSize = 18.sp) }
        }
    }) { at ->
        fun lit(x0: Int, x1: Int, y0: Int, y1: Int): Int {
            var n = 0
            for (x in x0..x1) for (y in y0..y1) if (at(x.toFloat(), y.toFloat()).let { it.r > 150 && it.g > 150 }) n++
            return n
        }
        assertTrue(lit(40, 62, 12, 38) > 10, "the turned text, in a column above the middle")
        assertTrue(lit(12, 38, 40, 60) == 0, "nothing where the unturned text would be")
    }

    private data class Rgb(val r: Int, val g: Int, val b: Int) {
        val isRed: Boolean get() = r > 200 && g < 60 && b < 60
        val isWhite: Boolean get() = r > 240 && g > 240 && b > 240
    }

    /**
     * Draws [content] at the corner of a 200 by 150 window on headless Vulkan and runs [check] with
     * the colour at a point (logical units from the content's corner).
     */
    private fun shot(content: @Composable () -> Unit, check: (at: (Float, Float) -> Rgb) -> Unit) {
        val host = RavenHost(headless = true, headlessVulkan = true, animationTimeStep = 1.0 / 60, liveReload = false, followSystemAccessibility = false)
        try {
            try {
                host.start {
                    Window(onCloseRequest = {}, title = "Clip", state = rememberWindowState(size = DpSize(200.dp, 150.dp)), resizable = false) {
                        Box(Modifier.fillMaxSize().background(Color(0f, 0f, 1f))) { content() }
                    }
                }
            } catch (e: IllegalStateException) {
                if (!e.message.orEmpty().startsWith("Raven failed to start")) throw e
                println("RotatedCanvasTest: skipped, Raven can't start on headless Vulkan here (${e.message})")
                return
            }
            repeat(10) { host.frame() }
            host.error?.let { throw it }
            val root = host.windowRoots.single().widget
            memScoped {
                val w = alloc<IntVar>()
                val h = alloc<IntVar>()
                val pixels = Rwindow_capture(Rwidget_get_window(root), w.ptr, h.ptr)
                if (pixels == null) {
                    println("RotatedCanvasTest: skipped, Raven can't capture the window here")
                    return
                }
                try {
                    val scale = Rwindow_get_scale(Rwidget_get_window(root))
                    val x0 = alloc<FloatVar>()
                    val y0 = alloc<FloatVar>()
                    Rwidget_get_rect(root, x0.ptr, y0.ptr, null, null)
                    check { x, y ->
                        val px = ((x0.value + x) * scale).toInt()
                        val py = ((y0.value + y) * scale).toInt()
                        assertTrue(px in 0 until w.value && py in 0 until h.value, "($x, $y) is outside the frame")
                        val i = (py * w.value + px) * 4
                        Rgb(pixels[i].toInt() and 0xFF, pixels[i + 1].toInt() and 0xFF, pixels[i + 2].toInt() and 0xFF)
                    }
                } finally {
                    Rpixels_free(pixels)
                }
            }
        } finally {
            host.close()
        }
        host.error?.let { throw it }
        assertEquals(null, host.error)
    }
}
