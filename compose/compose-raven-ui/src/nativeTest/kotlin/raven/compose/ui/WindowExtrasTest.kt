package raven.compose.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.RPictureInPictureCorner
import raven.cinterop.RWindowEdge
import raven.cinterop.R_EDGE_BOTTOM_RIGHT
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_PIP_TOP_LEFT
import raven.cinterop.R_PIP_BOTTOM_RIGHT
import raven.cinterop.Rid
import raven.cinterop.Rwindow_get_owner
import raven.cinterop.Rwindow_get_theme
import raven.cinterop.Rwindow_has_own_theme
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.painter.BitmapPainter
import raven.compose.ui.platform.LocalWindowController
import raven.compose.ui.platform.WindowController
import raven.compose.ui.platform.WindowEdge
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A window's extras (0420): on top, its own theme and background, Tab, an owner, picture in picture's layout, moving, resizing, the inspector. */
class WindowExtrasTest {
    /** Records the calls whose effect a headless Raven doesn't show; refuses topmost when told to. */
    private class Recorder(private val refuseTopmost: Boolean = false) : WindowCalls() {
        val calls = mutableListOf<String>()

        override fun setTopmost(window: Rid, topmost: Boolean): Boolean {
            calls += "topmost $topmost"
            return !refuseTopmost && super.setTopmost(window, topmost)
        }

        override fun setBackground(window: Rid, texture: Rid) {
            calls += if (texture == R_INVALID_ID) "background none" else "background"
            super.setBackground(window, texture)
        }

        override fun setTabNavigation(window: Rid, enabled: Boolean) {
            calls += "tab $enabled"
            super.setTabNavigation(window, enabled)
        }

        override fun setPictureInPictureLayout(window: Rid, width: Int, height: Int, corner: RPictureInPictureCorner) {
            calls += "pip $width x $height ${if (corner == R_PIP_TOP_LEFT) "top left" else if (corner == R_PIP_BOTTOM_RIGHT) "bottom right" else corner}"
            super.setPictureInPictureLayout(window, width, height, corner)
        }

        override fun beginMove(window: Rid) {
            calls += "move"
        }

        override fun beginResize(window: Rid, edge: RWindowEdge) {
            calls += if (edge == R_EDGE_BOTTOM_RIGHT) "resize bottom right" else "resize $edge"
        }
    }

    private fun withCalls(calls: WindowCalls, block: () -> Unit) {
        val previous = windowCalls
        windowCalls = calls
        try {
            block()
        } finally {
            windowCalls = previous
        }
    }

    private fun warnings(block: () -> Unit): List<String> {
        val warnings = mutableListOf<String>()
        val sink = layoutWarningSink
        layoutWarningSink = { warnings += it }
        try {
            block()
        } finally {
            layoutWarningSink = sink
        }
        return warnings
    }

    @Test
    fun theDefaultsNeedNoCalls() {
        val calls = Recorder()
        withCalls(calls) {
            withHost({ Window(onCloseRequest = {}) {} })
        }
        assertEquals(emptyList(), calls.calls)
    }

    @Test
    fun alwaysOnTopFollowsTheCompositionAndARefusalWarns() {
        val calls = Recorder(refuseTopmost = true)
        var onTop by mutableStateOf(true)
        val warned = warnings {
            withCalls(calls) {
                withHost({ Window(onCloseRequest = {}, alwaysOnTop = onTop) {} }) {
                    onTop = false
                    runUntilIdle()
                }
            }
        }
        assertEquals(listOf("topmost true", "topmost false"), calls.calls)
        assertEquals(
            listOf("Window: the window system refused alwaysOnTop = true", "Window: the window system refused alwaysOnTop = false"),
            warned,
        )
    }

    @Test
    fun aWindowHasItsOwnTheme() {
        var theme by mutableStateOf<String?>("Dark")
        withHost({ Window(onCloseRequest = {}, theme = theme) {} }) {
            val window = windows.single().window
            assertTrue(Rwindow_has_own_theme(window) == raven.cinterop.R_TRUE)
            assertEquals("Dark", Rwindow_get_theme(window).toRavenString())
            theme = "No such theme"
            runUntilIdle()
            assertEquals(1, takeRavenErrors().size, "Raven reports the name")
            assertEquals("Dark", Rwindow_get_theme(window).toRavenString(), "and the window keeps its theme")
            theme = null
            runUntilIdle()
            assertFalse(Rwindow_has_own_theme(window) == raven.cinterop.R_TRUE, "the app's again")
        }
    }

    @Test
    fun aBackgroundImageTabAndThePictureInPictureLayoutReachRaven() {
        val calls = Recorder()
        var image by mutableStateOf(false)
        var tab by mutableStateOf(true)
        var layout by mutableStateOf(PictureInPictureLayout.Default)
        withCalls(calls) {
            withHost({
                val painter = if (image) BitmapPainter(ImageBitmap(2, 2, ByteArray(16) { -1 })) else null
                Window(onCloseRequest = {}, backgroundImage = painter, tabMovesFocus = tab, pictureInPictureLayout = layout) {}
            }) {
                image = true
                tab = false
                layout = PictureInPictureLayout(DpSize(240.dp, 135.dp), PictureInPictureCorner.TopStart)
                runUntilIdle()
                image = false
                tab = true
                layout = PictureInPictureLayout.Default
                runUntilIdle()
            }
        }
        assertEquals(
            listOf("background", "tab false", "pip 240 x 135 top left", "background none", "tab true", "pip 0 x 0 bottom right"),
            calls.calls,
        )
    }

    @Test
    fun aWindowOwnedByItsParentHasItAsOwner() {
        var owned by mutableStateOf(true)
        withHost({
            Window(onCloseRequest = {}, title = "Main") {
                Window(onCloseRequest = {}, title = "Tool", ownedByParent = owned) {}
            }
        }) {
            val (main, tool) = windows.partition { raven.cinterop.Rwindow_get_title(it.window).toRavenString() == "Main" }
            assertEquals(main.single().window, Rwindow_get_owner(tool.single().window))
            owned = false
            runUntilIdle()
            assertEquals(R_INVALID_ID, Rwindow_get_owner(tool.single().window))
        }
    }

    @Test
    fun ownedByParentWithNoParentWarns() {
        val warned = warnings { withHost({ Window(onCloseRequest = {}, ownedByParent = true) {} }) }
        assertEquals(listOf("Window: ownedByParent needs the Window composed inside another window's content"), warned)
    }

    @Test
    fun theControllerMovesResizesAndShowsTheInspector() {
        val calls = Recorder()
        var controller: WindowController? = null
        withCalls(calls) {
            withHost({ Window(onCloseRequest = {}) { controller = LocalWindowController.current } }) {
                controller!!.beginMove()
                controller!!.beginResize(WindowEdge.BottomRight)
                assertFalse(controller!!.isInspectorShown)
                controller!!.isInspectorShown = true
                assertTrue(controller!!.isInspectorShown)
                controller!!.isInspectorShown = false
                assertFalse(controller!!.isInspectorShown)
            }
        }
        assertEquals(listOf("move", "resize bottom right"), calls.calls)
    }
}
