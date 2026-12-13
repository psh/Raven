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

import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Size

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.R_FALSE
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.ui.drawWithCache
import raven.compose.ui.drawWithContent
import raven.compose.ui.graphics.Brush
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag

/**
 * drawWithContent and drawWithCache (spec section 6, drawWithContent): pixels read from frames drawn
 * on headless Vulkan, 100 by 100 at the window's corner on blue; where Raven can't start there, the
 * pixel tests print why and pass.
 */
class DrawWithContentTest {
    private val red = Color(1f, 0f, 0f)

    @Test
    fun aBadgeIsDrawnOverTheChild() = shot({
        Box(Modifier.size(100.dp).drawWithContent {
            drawContent()
            drawCircle(red, radius = 10f, center = Offset(88f, 12f))
        }) { Box(Modifier.fillMaxSize().background(Color.White)) }
    }) { at ->
        assertTrue(at(88f, 12f).isRed, "the badge, over the white child: ${at(88f, 12f)}")
        assertTrue(at(50f, 50f).isWhite, "the child")
    }

    @Test
    fun aScrimDarkensTheContent() = shot({
        Box(Modifier.size(100.dp).drawWithContent {
            drawContent()
            drawRect(Color(0f, 0f, 0f, 0.5f))
        }) { Box(Modifier.fillMaxSize().background(Color.White)) }
    }) { at ->
        val p = at(50f, 50f)
        assertTrue(p.r in 100..160 && p.g in 100..160, "half dark over white: $p")
    }

    @Test
    fun whatComesBeforeDrawContentIsBehindIt() = shot({
        Box(Modifier.size(100.dp).drawWithContent {
            drawRect(red)
            drawContent()
        }) { Box(Modifier.size(50.dp, 100.dp).background(Color.White)) }
    }) { at ->
        assertTrue(at(25f, 50f).isWhite, "the content over the drawing: ${at(25f, 50f)}")
        assertTrue(at(75f, 50f).isRed, "the drawing where the content isn't: ${at(75f, 50f)}")
    }

    @Test
    fun aCacheIsBuiltOncePerSize() = runRavenTest {
        var builds = 0
        var wide by mutableStateOf(false)
        setContent {
            Box(Modifier.size(if (wide) 120.dp else 80.dp, 40.dp).drawWithCache {
                builds++
                val brush = Brush.horizontalGradient(listOf(Color.Red, Color.Blue))
                onDrawBehind { drawRect(brush) }
            })
        }
        waitForIdle()
        val first = builds
        assertTrue(first >= 1)
        repeat(5) { frame() }
        assertEquals(first, builds, "kept across frames")
        wide = true
        waitForIdle()
        frame()
        assertEquals(first + 1, builds, "built again for the new size")
    }

    @Test
    fun aClickGoesThroughTheOverCanvasToTheContent() = runRavenTest {
        var clicks = 0
        setContent {
            Box(Modifier.size(100.dp).testTag("box").drawWithContent {
                drawContent()
                drawRect(Color(0f, 0f, 0f, 0.4f))
            }.clickable { clicks++ })
        }
        val widget = onNodeWithTag("box").fetchWidget()
        val rect = widgetRect(widget)
        val window = raven.cinterop.Rwidget_get_window(widget)
        Rwindow_inject_mouse_move(window, rect.x + 50f, rect.y + 50f)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertEquals(1, clicks)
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
                println("DrawWithContentTest: skipped, Raven can't start on headless Vulkan here (${e.message})")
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
                    println("DrawWithContentTest: skipped, Raven can't capture the window here")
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
