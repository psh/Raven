@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_LEFT_ALT
import raven.cinterop.R_MOD_ALT
import raven.cinterop.R_TRUE
import raven.cinterop.Rtext_input_select_all
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.foundation.draganddrop.dragAndDropSource
import raven.compose.foundation.draganddrop.dragAndDropTarget
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.items
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.draganddrop.DragAndDropEvent
import raven.compose.ui.draganddrop.DragAndDropTarget
import raven.compose.ui.draganddrop.DragAndDropTransferAction
import raven.compose.ui.draganddrop.DragAndDropTransferData
import raven.compose.ui.draganddrop.DragContent
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DragAndDropTest {
    /** What a target saw: its events, as words, and what was dropped. */
    private class Recorder(private val accept: Boolean = true) : DragAndDropTarget {
        val events = mutableListOf<String>()
        var dropped: DragContent? = null
        var action: DragAndDropTransferAction? = null

        override fun onEntered(event: DragAndDropEvent) {
            events += "entered"
        }

        override fun onExited(event: DragAndDropEvent) {
            events += "exited"
        }

        override fun onDrop(event: DragAndDropEvent): Boolean {
            events += "dropped"
            dropped = event.content
            action = event.action
            return accept
        }
    }

    private class Card(val number: Int)

    /** A source above a target, 100 units apart. */
    private fun RavenTestScope.sourceAndTarget(
        content: () -> DragContent,
        target: Recorder,
        shouldStart: (DragAndDropEvent) -> Boolean = { true },
        completed: MutableList<DragAndDropTransferAction?>,
    ) = setContent {
        Column {
            Box(
                Modifier.size(80.dp).testTag("source").dragAndDropSource {
                    DragAndDropTransferData(content(), onTransferCompleted = { completed += it })
                },
            ) {}
            Box(Modifier.size(80.dp).testTag("target").dragAndDropTarget(shouldStart, target)) {}
        }
    }

    /** Presses on the source and drags down onto the target, the button still held. */
    private fun RavenTestScope.dragOntoTarget() {
        val down = widgetRect(onNodeWithTag("target").fetchWidget()).y - widgetRect(onNodeWithTag("source").fetchWidget()).y
        onNodeWithTag("source").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(0f, 20f))
            moveBy(Offset(0f, down - 20f))
        }
    }

    private fun RavenTestScope.release() = onNodeWithTag("source").performMouseInput { release() }

    @Test
    fun aTransferGoesFromItsSourceToATarget() = runRavenTest {
        val target = Recorder()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragContent.Text("hello") }, target, completed = completed)
        dragOntoTarget()
        assertEquals(listOf("entered"), target.events)
        release()
        assertEquals(listOf("entered", "dropped"), target.events)
        assertEquals(DragContent.Text("hello"), target.dropped)
        assertEquals(DragAndDropTransferAction.Move, target.action)
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Move), completed)
    }

    @Test
    fun aTargetCanRefuseATransfer() = runRavenTest {
        val target = Recorder()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragContent.Text("hello") }, target, shouldStart = { false }, completed = completed)
        dragOntoTarget()
        release()
        assertEquals(emptyList(), target.events)
        assertEquals(listOf<DragAndDropTransferAction?>(null), completed)
    }

    @Test
    fun escapeCancelsATransfer() = runRavenTest {
        val target = Recorder()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragContent.Text("hello") }, target, completed = completed)
        dragOntoTarget()
        pressKey(Key.Escape)
        assertEquals(listOf<DragAndDropTransferAction?>(null), completed)
        release()
        assertEquals(listOf("entered", "exited"), target.events)
        assertEquals(listOf<DragAndDropTransferAction?>(null), completed)
    }

    @Test
    fun altMakesATransferACopy() = runRavenTest {
        val target = Recorder()
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragContent.Text("hello") }, target, completed = completed)
        dragOntoTarget()
        val window = Rwidget_get_window(onNodeWithTag("source").fetchWidget())
        Rwindow_inject_key(window, R_KEY_LEFT_ALT, R_TRUE, R_MOD_ALT)
        release()
        Rwindow_inject_key(window, R_KEY_LEFT_ALT, R_FALSE, 0u)
        assertEquals(DragAndDropTransferAction.Copy, target.action)
        assertEquals(listOf<DragAndDropTransferAction?>(DragAndDropTransferAction.Copy), completed)
    }

    @Test
    fun anAppValueArrivesAsItself() = runRavenTest {
        val target = Recorder()
        val card = Card(7)
        val completed = mutableListOf<DragAndDropTransferAction?>()
        sourceAndTarget({ DragContent.App(card, "card") }, target, completed = completed)
        dragOntoTarget()
        release()
        val dropped = target.dropped as DragContent.App
        assertSame(card, dropped.value)
        assertEquals("card", dropped.type)
    }

    @Test
    fun filesFromAnotherApplicationReachANode() = runRavenTest {
        val target = Recorder()
        setContent { Box(Modifier.size(80.dp).testTag("target").dragAndDropTarget({ true }, target)) {} }
        assertTrue(onNodeWithTag("target").performExternalDrop(paths = listOf("/tmp/a.txt", "/tmp/b.txt")))
        assertEquals(DragContent.Files(listOf("/tmp/a.txt", "/tmp/b.txt")), target.dropped)
        assertTrue(onNodeWithTag("target").performExternalDrop(text = "dropped text"))
        assertEquals(DragContent.Text("dropped text"), target.dropped)
    }

    @Test
    fun textMovesBetweenTwoControlledTextFields() = runRavenTest {
        var first by mutableStateOf("moved")
        var second by mutableStateOf("")
        setContent {
            Column {
                TextField(first, { first = it }, Modifier.testTag("first"))
                TextField(second, { second = it }, Modifier.testTag("second"))
            }
        }
        Rtext_input_select_all(onNodeWithTag("first").fetchWidget())
        val down = widgetRect(onNodeWithTag("second").fetchWidget()).y - widgetRect(onNodeWithTag("first").fetchWidget()).y
        onNodeWithTag("first").performMouseInput {
            moveTo(Offset(10f, height / 2))
            press()
            moveBy(Offset(0f, down))
            release()
        }
        assertEquals("", first)
        assertEquals("moved", second)
    }

    @Test
    fun aLazyColumnReordersWithPlainModifiers() = runRavenTest {
        val rows = mutableStateListOf("a", "b", "c", "d")
        setContent {
            LazyColumn(Modifier.size(200.dp, 300.dp)) {
                items(rows, key = { it }) { row ->
                    Box(
                        Modifier.size(200.dp, 40.dp).testTag(row)
                            .dragAndDropSource { DragAndDropTransferData(DragContent.App(row, "row")) }
                            .dragAndDropTarget(
                                { (it.content as? DragContent.App)?.type == "row" },
                                object : DragAndDropTarget {
                                    override fun onDrop(event: DragAndDropEvent): Boolean {
                                        val moved = (event.content as DragContent.App).value as String
                                        rows.remove(moved)
                                        rows.add(rows.indexOf(row) + 1, moved)
                                        return true
                                    }
                                },
                            ),
                    ) {}
                }
            }
        }
        val down = widgetRect(onNodeWithTag("c").fetchWidget()).y - widgetRect(onNodeWithTag("a").fetchWidget()).y
        onNodeWithTag("a").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(0f, 20f))
            moveBy(Offset(0f, down - 20f))
            release()
        }
        assertEquals(listOf("b", "c", "a", "d"), rows.toList())
    }
}
