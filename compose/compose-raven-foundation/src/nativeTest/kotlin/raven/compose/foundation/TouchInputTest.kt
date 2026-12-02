@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.foundation.gestures.Orientation
import raven.compose.foundation.gestures.detectDragGestures
import raven.compose.foundation.gestures.draggable
import raven.compose.foundation.gestures.rememberDraggableState
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.LazyListState
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerInputChange
import raven.compose.ui.input.pointer.PointerType
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.test.click
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.stroke
import raven.compose.ui.test.swipe
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Fingers and pens as Raven turns them into the pointer, and the test kit's touch and pen input. */
class TouchInputTest {
    /** A box recording every change its pointerInput sees. */
    private fun recorder(changes: MutableList<PointerInputChange>): Modifier = Modifier.size(200.dp).testTag("box").pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) changes += awaitPointerEvent().changes
        }
    }

    @Test
    fun aTapClicksAndIsATouch() = runRavenTest {
        var clicks = 0
        val changes = mutableListOf<PointerInputChange>()
        setContent { Box(recorder(changes).clickable { clicks++ }) {} }
        onNodeWithTag("box").performTouchInput { click() }
        assertEquals(1, clicks)
        assertTrue(changes.isNotEmpty() && changes.all { it.type == PointerType.Touch }, changes.map { it.type }.toString())
        assertEquals(1f, changes.first { it.pressed }.pressure)
        assertNull(changes.first().penTilt)
    }

    @Test
    fun aDragOutsideAnyScrollDrags() = runRavenTest {
        var dragged = 0f
        setContent {
            Box(Modifier.size(200.dp).testTag("box").draggable(rememberDraggableState { dragged += it }, Orientation.Horizontal)) {}
        }
        onNodeWithTag("box").performTouchInput { swipe(Offset(20f, 100f), Offset(180f, 100f)) }
        assertTrue(dragged > 100f, "dragged $dragged")
    }

    @Test
    fun aSwipeScrollsALazyColumnRatherThanDraggingAChild() = runRavenTest {
        val state = LazyListState()
        var childDragged = false
        setContent {
            LazyColumn(Modifier.size(200.dp).testTag("list"), state) {
                items(100) {
                    Box(Modifier.size(200.dp, 40.dp).pointerInput(Unit) { detectDragGestures { _, _ -> childDragged = true } }) { Text("row $it") }
                }
            }
        }
        onNodeWithTag("list").performTouchInput { swipe(Offset(100f, 180f), Offset(100f, 20f)) }
        assertTrue(state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0, "scrolled")
        assertFalse(childDragged)
    }

    @Test
    fun aPensStrokeHasItsPressureAndTiltAndTheEraserItsType() = runRavenTest {
        val changes = mutableListOf<PointerInputChange>()
        setContent { Box(recorder(changes)) {} }
        onNodeWithTag("box").performPenInput { stroke(Offset(20f, 20f), Offset(120f, 60f), pressure = 0.4f, tilt = Offset(30f, -15f)) }
        val pressed = changes.filter { it.pressed }
        assertTrue(pressed.isNotEmpty())
        assertTrue(pressed.all { it.type == PointerType.Stylus })
        assertEquals(0.4f, pressed.first().pressure, 0.001f)
        assertEquals(Offset(30f, -15f), assertNotNull(pressed.first().penTilt))
        assertEquals(0f, pressed.first().penRotation)
        changes.clear()
        onNodeWithTag("box").performPenInput { eraser { stroke(Offset(20f, 20f), Offset(60f, 20f), pressure = 0.7f) } }
        assertTrue(changes.filter { it.pressed }.all { it.type == PointerType.Eraser } && changes.any { it.pressed })
    }
}
