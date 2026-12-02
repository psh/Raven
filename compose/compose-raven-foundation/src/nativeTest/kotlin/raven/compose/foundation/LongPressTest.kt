@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.mutableStateListOf
import raven.compose.foundation.draganddrop.dragAndDropSource
import raven.compose.foundation.draganddrop.dragAndDropTarget
import raven.compose.foundation.gestures.detectDragGesturesAfterLongPress
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.draganddrop.DragAndDropEvent
import raven.compose.ui.draganddrop.DragAndDropTarget
import raven.compose.ui.draganddrop.DragAndDropTransferData
import raven.compose.ui.draganddrop.DragContent
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.test.click
import raven.compose.ui.test.longClick
import raven.compose.ui.test.longPressAndDrag
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.swipe
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A finger's long press: onLongClick, the context menu, long-press drags and touch transfers. */
class LongPressTest {
    @Test
    fun aTouchLongPressIsOnLongClickAndNoMenu() = runRavenTest {
        var long = 0
        var clicks = 0
        setContent {
            ContextMenuArea({ listOf(ContextMenuItem("Copy") {}) }) {
                Box(Modifier.size(100.dp).testTag("box").combinedClickable(onLongClick = { long++ }) { clicks++ }) {}
            }
        }
        onNodeWithTag("box").performTouchInput { longClick() }
        assertEquals(1, long)
        assertEquals(0, clicks)
        assertEquals(0, openMenuCount(), "taken: no context menu")
        onNodeWithTag("box").performTouchInput { click() }
        assertEquals(1, clicks)
    }

    @Test
    fun anUntakenLongPressOpensTheContextMenu() = runRavenTest {
        setContent {
            ContextMenuArea({ listOf(ContextMenuItem("Copy") {}) }) { Box(Modifier.size(100.dp).testTag("box")) {} }
        }
        onNodeWithTag("box").performTouchInput { longClick() }
        assertEquals(1, openMenuCount())
    }

    @Test
    fun aDragAfterALongPressWithAFingerAndAMouse() = runRavenTest {
        val dragged = mutableListOf<Offset>()
        var started = 0
        setContent {
            Box(
                Modifier.size(200.dp).testTag("box").pointerInput(Unit) {
                    detectDragGesturesAfterLongPress(onDragStart = { started++ }) { _, amount -> dragged += amount }
                },
            ) {}
        }
        onNodeWithTag("box").performTouchInput { longPressAndDrag(Offset(50f, 50f), Offset(150f, 50f)) }
        assertEquals(1, started)
        assertEquals(100f, dragged.fold(0f) { sum, it -> sum + it.x }, 0.5f)
        // A swipe without the long press: no drag.
        dragged.clear()
        onNodeWithTag("box").performTouchInput { swipe(Offset(50f, 50f), Offset(150f, 50f)) }
        assertEquals(1, started)
        // The mouse: held still past the long-press time, then moved.
        onNodeWithTag("box").performMouseInput {
            moveTo(Offset(50f, 100f))
            press()
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 50)
            moveBy(Offset(30f, 0f))
            release()
        }
        assertEquals(2, started)
        assertEquals(30f, dragged.fold(0f) { sum, it -> sum + it.x }, 0.5f)
        // Moved before the time: no drag.
        onNodeWithTag("box").performMouseInput {
            moveTo(Offset(50f, 150f))
            press()
            moveBy(Offset(30f, 0f))
            release()
        }
        assertEquals(2, started)
    }

    @Test
    fun aFingerCarriesATransferAfterALongPress() = runRavenTest {
        var dropped: DragContent? = null
        setContent {
            Row {
                Box(Modifier.size(100.dp).testTag("source").dragAndDropSource { DragAndDropTransferData(DragContent.Text("held")) }) {}
                Box(
                    Modifier.size(100.dp).testTag("target").dragAndDropTarget({ true }, object : DragAndDropTarget {
                        override fun onDrop(event: DragAndDropEvent): Boolean {
                            dropped = event.content
                            return true
                        }
                    }),
                ) {}
            }
        }
        val over = widgetRect(onNodeWithTag("target").fetchWidget()).x - widgetRect(onNodeWithTag("source").fetchWidget()).x + 50f
        // A swipe isn't a transfer.
        onNodeWithTag("source").performTouchInput { swipe(Offset(50f, 50f), Offset(over, 50f)) }
        assertEquals(null, dropped)
        onNodeWithTag("source").performTouchInput { longPressAndDrag(Offset(50f, 50f), Offset(over, 50f)) }
        assertEquals(DragContent.Text("held"), dropped)
    }

    @Test
    fun aTreeItemIsDraggedByALongPressWhileASwipeScrolls() = runRavenTest {
        val roots = mutableStateListOf<String>().apply { repeat(40) { add("item $it") } }
        val state = TreeViewState()
        var dropped: DragContent? = null
        setContent {
            Column {
                TreeView(
                    roots, { emptyList() }, { it }, { it }, setOf<Any>("item 0"), {}, emptySet(), {},
                    draggable = true, state = state, modifier = Modifier.size(200.dp, 200.dp).testTag("tree"),
                )
                Box(
                    Modifier.size(200.dp, 80.dp).testTag("bin").dragAndDropTarget({ true }, object : DragAndDropTarget {
                        override fun onDrop(event: DragAndDropEvent): Boolean {
                            dropped = event.content
                            return true
                        }
                    }),
                ) {}
            }
        }
        val first = (1 until 200).first { state.itemAt(Offset(20f, it.toFloat())) == "item 0" }.toFloat() + 4f
        onNodeWithTag("tree").performTouchInput { swipe(Offset(100f, 180f), Offset(100f, 40f)) }
        assertTrue(state.itemAt(Offset(20f, first)) != "item 0", "scrolled")
        assertEquals(null, dropped)
        onNodeWithTag("tree").performTouchInput { swipe(Offset(100f, 40f), Offset(100f, 190f)) }
        val below = widgetRect(onNodeWithTag("bin").fetchWidget()).y - widgetRect(onNodeWithTag("tree").fetchWidget()).y + 40f
        onNodeWithTag("tree").performTouchInput { longPressAndDrag(Offset(20f, first), Offset(60f, below)) }
        assertEquals(listOf<Any>("item 0"), (dropped as DragContent.App).value as List<*>)
    }
}
