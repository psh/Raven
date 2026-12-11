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

/**
 * `clip(shape)` and `Surface(shape)` cutting their content, read from frames drawn on headless
 * Vulkan (spec section 6, Rounded clipping). Each composable is 100 by 100 at the window's corner;
 * the checks are well inside or well outside the corners, away from the anti-aliased edge. Where
 * Raven can't start on headless Vulkan, the tests print why and pass.
 */
class RoundedClipTest {
    private val red = Color(1f, 0f, 0f)

    @Test
    fun aCardsHeaderFollowsItsTopCorners() = shot({
        Column(Modifier.size(100.dp).clip(RoundedCornerShape(24.dp)).background(Color.White)) {
            Box(Modifier.fillMaxWidth().height(40.dp).background(red))
        }
    }) { at ->
        assertTrue(at(50f, 20f).isRed, "the header's middle")
        assertTrue(at(50f, 1f).isRed, "the header's top edge, between the corners")
        assertTrue(!at(2f, 2f).isRed, "cut at the top-left corner: ${at(2f, 2f)}")
        assertTrue(!at(98f, 2f).isRed, "cut at the top-right corner: ${at(98f, 2f)}")
        assertTrue(at(50f, 70f).isWhite, "the card's body")
    }

    @Test
    fun aCircleCutsItsContentToACircle() = shot({
        Box(Modifier.size(100.dp).clip(CircleShape)) { Box(Modifier.fillMaxSize().background(red)) }
    }) { at ->
        assertTrue(at(50f, 50f).isRed)
        assertTrue(at(50f, 2f).isRed && at(2f, 50f).isRed, "the circle reaches the sides' middles")
        for ((x, y) in listOf(8f to 8f, 92f to 8f, 8f to 92f, 92f to 92f)) assertTrue(!at(x, y).isRed, "cut at ($x, $y): ${at(x, y)}")
    }

    @Test
    fun aTopOnlyShapeLeavesTheBottomSquare() = shot({
        Box(Modifier.size(100.dp).clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).background(red))
    }) { at ->
        assertTrue(!at(3f, 3f).isRed && !at(97f, 3f).isRed, "the top corners cut")
        assertTrue(at(1f, 99f).isRed && at(99f, 99f).isRed, "the bottom corners square")
    }

    @Test
    fun rightToLeftPutsTheStartCornerOnTheRight() = shot({
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.size(100.dp).clip(RoundedCornerShape(topStart = 40.dp)).background(red))
        }
    }) { at ->
        assertTrue(!at(97f, 3f).isRed, "the start corner, on the right, cut: ${at(97f, 3f)}")
        assertTrue(at(1f, 1f).isRed, "the end corner, on the left, square")
    }

    @Test
    fun rightToLeftMirrorsABackgroundsCornersToo() = shot({
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.size(100.dp).background(red, RoundedCornerShape(topStart = 40.dp)))
        }
    }) { at ->
        assertTrue(!at(97f, 3f).isRed, "the start corner, on the right, rounded: ${at(97f, 3f)}")
        assertTrue(at(1f, 1f).isRed, "the end corner, on the left, square")
    }

    @Test
    fun aSurfaceCutsItsContentAtItsCorners() = shot({
        Surface(Modifier.size(100.dp), shape = RoundedCornerShape(30.dp), color = Color.White) {
            Box(Modifier.fillMaxSize().background(red))
        }
    }) { at ->
        assertTrue(at(50f, 50f).isRed)
        assertTrue(!at(3f, 3f).isRed && !at(97f, 97f).isRed, "the content cut at the Surface's corners")
    }

    @Test
    fun aClipWithCornersIsADecorationAroundWhatFollowsIt() = shot({
        Box(Modifier.size(100.dp).clip(RoundedCornerShape(50)).background(red))
    }) { at ->
        // A background after the clip is a fill of its own: it is cut only because the clip is around it.
        assertTrue(!at(5f, 5f).isRed, "the background after the clip cut: ${at(5f, 5f)}")
        assertTrue(at(50f, 50f).isRed)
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
                println("RoundedClipTest: skipped, Raven can't start on headless Vulkan here (${e.message})")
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
                    println("RoundedClipTest: skipped, Raven can't capture the window here")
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
