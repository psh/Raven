@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.cinterop.R_DRAG_OPERATION_COPY
import raven.cinterop.R_DRAG_OPERATION_MOVE
import raven.cinterop.R_TRUE
import raven.cinterop.Rdrag_external_is_active
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_drag_end
import raven.compose.foundation.draganddrop.dragAndDropSource
import raven.compose.foundation.draganddrop.dragAndDropTarget
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.draganddrop.DragAndDropEvent
import raven.compose.ui.draganddrop.DragAndDropTarget
import raven.compose.ui.draganddrop.DragAndDropTransferAction
import raven.compose.ui.draganddrop.DragAndDropTransferData
import raven.compose.ui.draganddrop.DragContent
import raven.compose.ui.draganddrop.ExternalDragData
import raven.compose.ui.draganddrop.isExternalDragSupported
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.graphics.RgbaImage
import raven.compose.ui.platform.LocalWindowController
import raven.compose.ui.platform.MimeData
import raven.compose.ui.platform.WindowController
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Dragging out of the window (0425), the drop highlight, and a drag cancelled. The headless window system holds a drag out until the test ends it. */
class DragOutTest {
    private class Target(val highlight: (DragAndDropEvent) -> Rect? = { null }) : DragAndDropTarget {
        val events = mutableListOf<String>()
        var asked = 0

        override fun onEntered(event: DragAndDropEvent) {
            events += "entered"
        }

        override fun onExited(event: DragAndDropEvent) {
            events += "exited"
        }

        override fun onDrop(event: DragAndDropEvent): Boolean {
            events += "dropped"
            return true
        }

        override fun highlightOf(event: DragAndDropEvent): Rect? {
            asked++
            return highlight(event)
        }
    }

    private fun RavenTestScope.sourceAndTarget(data: () -> DragAndDropTransferData, target: Target = Target(), controller: (WindowController) -> Unit = {}) =
        setContent {
            controller(LocalWindowController.current)
            Column {
                Box(Modifier.size(80.dp).testTag("source").dragAndDropSource { data() }) {}
                Box(Modifier.size(80.dp).testTag("target").dragAndDropTarget({ true }, target)) {}
            }
        }

    private fun RavenTestScope.window(): Rid = Rwidget_get_window(onNodeWithTag("source").fetchWidget())

    /** Presses on the source and drags past the window's left edge, the button still held. */
    private fun RavenTestScope.dragOutOfTheWindow() = onNodeWithTag("source").performMouseInput {
        moveTo(center)
        press()
        moveBy(Offset(0f, 20f))
        moveBy(Offset(-200f, 0f))
    }

    /** Presses on the source and drags onto the target, below it, the button still held. */
    private fun RavenTestScope.dragOntoTheTarget() = onNodeWithTag("source").performMouseInput {
        moveTo(center)
        press()
        moveBy(Offset(0f, 20f))
        moveBy(Offset(0f, 60f))
    }

    @Test
    fun textLeavesTheWindowAndItsSourceIsToldWhatTheOtherApplicationDid() = runRavenTest {
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({
            DragAndDropTransferData(DragContent.Text("hello"), onTransferCompleted = { completed += it }, dragImage = RgbaImage(2, 2, ByteArray(16) { -1 }))
        })
        assertTrue(isExternalDragSupported, "headless holds it")
        dragOntoTheTarget()
        assertEquals(R_TRUE, Rdrag_external_is_active(), "given its data for outside, waiting for the pointer to leave")
        onNodeWithTag("source").performMouseInput { moveBy(Offset(-200f, -60f)) }
        assertEquals(R_TRUE, Rwindow_inject_drag_end(window(), R_DRAG_OPERATION_COPY), "the window system has it")
        waitForIdle()
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Copy), completed)
    }

    @Test
    fun droppedInTheWindowItNeverLeaves() = runRavenTest {
        val target = Target()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragAndDropTransferData(DragContent.Text("hello"), onTransferCompleted = { completed += it }) }, target)
        dragOntoTheTarget()
        onNodeWithTag("source").performMouseInput { release() }
        assertEquals(listOf("entered", "dropped"), target.events)
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Move), completed)
        assertFalse(Rdrag_external_is_active() == R_TRUE)
    }

    @Test
    fun anAppsValueAndAnEmptyListStayIn() = runRavenTest {
        var data = DragAndDropTransferData(DragContent.App(42, "number"))
        sourceAndTarget({ data })
        dragOutOfTheWindow()
        assertFalse(Rdrag_external_is_active() == R_TRUE, "an app's value has no data outside")
        onNodeWithTag("source").performMouseInput { release() }
        data = DragAndDropTransferData(DragContent.Text("hello"), externalData = emptyList())
        dragOutOfTheWindow()
        assertFalse(Rdrag_external_is_active() == R_TRUE, "kept in")
        onNodeWithTag("source").performMouseInput { release() }
    }

    @Test
    fun anAppsValueGoesOutWithItsOwnData() = runRavenTest {
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({
            DragAndDropTransferData(
                DragContent.App(42, "number"), onTransferCompleted = { completed += it },
                externalData = listOf(MimeData.text("42"), MimeData("application/json", "{\"n\":42}".encodeToByteArray())),
            )
        })
        dragOutOfTheWindow()
        assertEquals(R_TRUE, Rwindow_inject_drag_end(window(), R_DRAG_OPERATION_MOVE))
        waitForIdle()
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Move), completed)
    }

    @Test
    fun theWindowCancelsADrag() = runRavenTest {
        val target = Target()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        var controller: WindowController? = null
        sourceAndTarget({ DragAndDropTransferData(DragContent.Text("hello"), onTransferCompleted = { completed += it }) }, target) { controller = it }
        dragOntoTheTarget()
        controller!!.cancelDragAndDrop()
        waitForIdle()
        assertEquals(listOf("entered", "exited"), target.events)
        assertEquals(listOf<DragAndDropTransferAction?>(null), completed)
        onNodeWithTag("source").performMouseInput { release() }
        controller!!.cancelDragAndDrop() // none: nothing
    }

    /**
     * The highlight a target chooses reaches Raven: the harness fails a test on any error Raven
     * reports, and Raven refuses a rect outside a drop's enter or move, or one not finite or of a
     * negative size. A headless capture shows no drop highlight, not even Raven's own, so what is
     * drawn isn't checked.
     */
    private fun RavenTestScope.dropWithHighlight(target: Target) {
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragAndDropTransferData(DragContent.Text("hello"), onTransferCompleted = { completed += it }) }, target)
        dragOntoTheTarget()
        onNodeWithTag("source").performMouseInput { release() }
        assertTrue(target.asked >= 1, "asked as it entered")
        assertEquals(listOf("entered", "dropped"), target.events, "the highlight doesn't change what is accepted")
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Move), completed)
    }

    @Test
    fun aTargetHighlightsAPartOfItself() = runRavenTest {
        val seen = mutableListOf<Offset>()
        dropWithHighlight(Target { seen += it.position; Rect(0f, 0f, 80f, 40f) })
        assertTrue(seen.first().y in 0f..80f, "in the target's own coordinates: ${seen.first()}")
    }

    @Test
    fun anEmptyHighlightShowsNoneAndStillAccepts() = runRavenTest { dropWithHighlight(Target { Rect.Zero }) }

    @Test
    fun anUpsideDownHighlightIsGivenAsEmpty() = runRavenTest { dropWithHighlight(Target { Rect(10f, 10f, 0f, 0f) }) }

    @Test
    fun selectedTilesAreDraggedOut() = runRavenTest {
        val asked = mutableListOf<List<String>>()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        val items = listOf("a.png", "b.png", "c.png")
        setContent {
            TileView(
                items, key = { it }, selection = setOf("a.png", "c.png"), onSelectionChange = {},
                modifier = Modifier.size(400.dp, 200.dp).testTag("tiles"),
                dragOut = { dragged ->
                    asked += dragged
                    ExternalDragData(listOf(MimeData.files(dragged.map { "/tmp/$it" })), allowedActions = setOf(DragAndDropTransferAction.Move), onCompleted = { completed += it })
                },
            ) { TileContent(it) }
        }
        // The first tile, at the top left.
        onNodeWithTag("tiles").performMouseInput {
            moveTo(Offset(40f, 40f))
            press()
            moveBy(Offset(30f, 0f))
            moveBy(Offset(30f, 0f))
        }
        assertEquals(listOf(listOf("a.png", "c.png")), asked)
        assertEquals(R_TRUE, Rdrag_external_is_active())
        assertEquals(R_TRUE, Rwindow_inject_drag_end(Rwidget_get_window(onNodeWithTag("tiles").fetchWidget()), R_DRAG_OPERATION_MOVE))
        waitForIdle()
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Move), completed)
    }

    @Test
    fun filesGoOutAsAUriList() {
        assertFailsWith<IllegalArgumentException> { RgbaImage(2, 2, ByteArray(15)) }
        assertFailsWith<IllegalArgumentException> { DragAndDropTransferData(DragContent.Text("x"), dragImage = RgbaImage(5000, 1, ByteArray(20000))) }
        assertEquals("file:///tmp/a%20b/%C3%A9.txt\r\n", MimeData.files(listOf("/tmp/a b/é.txt")).bytes.decodeToString())
        assertEquals(listOf(MimeData.text("hi")), raven.compose.ui.draganddrop.defaultExternalData(DragContent.Text("hi")))
    }
}
