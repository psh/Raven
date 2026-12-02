package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.gestures.Orientation
import raven.compose.foundation.gestures.detectDragGestures
import raven.compose.foundation.gestures.detectHorizontalDragGestures
import raven.compose.foundation.gestures.detectTapGestures
import raven.compose.foundation.gestures.detectVerticalDragGestures
import raven.compose.foundation.gestures.draggable
import raven.compose.foundation.gestures.rememberDraggableState
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.test.click
import raven.compose.ui.test.doubleClick
import raven.compose.ui.test.longClick
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class GesturesTest {
    @Test
    fun aTapIsReportedWhereItWas() = runRavenTest {
        val taps = mutableListOf<Offset>()
        setContent { Box(Modifier.size(80.dp).testTag("area").pointerInput(Unit) { detectTapGestures(onTap = { taps += it }) }) {} }
        onNodeWithTag("area").performMouseInput { click(Offset(10f, 20f)) }
        assertEquals(listOf(Offset(10f, 20f)), taps)
    }

    @Test
    fun aDoubleTapWaitsForTheSecondTap() = runRavenTest {
        val events = mutableListOf<String>()
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area").pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { events += "double" }, onTap = { events += "tap" })
                },
            ) {}
        }
        onNodeWithTag("area").performMouseInput { doubleClick() }
        assertEquals(listOf("double"), events)
        // A single tap is one once the double-tap time has passed.
        onNodeWithTag("area").performMouseInput {
            advanceEventTime(500)
            click()
        }
        assertEquals(listOf("double"), events)
        onNodeWithTag("area").performMouseInput { advanceEventTime(450) }
        assertEquals(listOf("double", "tap"), events)
    }

    @Test
    fun aLongPressIsNotATap() = runRavenTest {
        val events = mutableListOf<String>()
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area").pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { events += "long" },
                        onPress = {
                            events += "press"
                            events += "released ${tryAwaitRelease()}"
                        },
                        onTap = { events += "tap" },
                    )
                },
            ) {}
        }
        onNodeWithTag("area").performMouseInput { click() }
        // The press's coroutine resumes on the next dispatch, after the tap.
        assertEquals(listOf("press", "tap", "released true"), events)
        events.clear()
        onNodeWithTag("area").performMouseInput { longClick() }
        assertEquals(listOf("press", "long", "released true"), events)
    }

    @Test
    fun aDragStartsPastTheSlopAndKeepsThePointer() = runRavenTest {
        val events = mutableListOf<String>()
        var total = Offset.Zero
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area").pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { events += "start $it" },
                        onDragEnd = { events += "end" },
                        onDragCancel = { events += "cancel" },
                    ) { _, amount -> total += amount }
                },
            ) {}
        }
        onNodeWithTag("area").performMouseInput {
            moveTo(Offset(40f, 40f))
            press()
            moveBy(Offset(5f, 0f))
            assertEquals(emptyList(), events)
            // Past the slop of 8 from where it was pressed: 12 beyond it.
            moveBy(Offset(15f, 0f))
            // Far outside the widget: the drag still has the pointer.
            moveBy(Offset(100f, 0f))
            release()
        }
        assertEquals(listOf("start Offset(x=40.0, y=40.0)", "end"), events)
        assertEquals(Offset(112f, 0f), total)
    }

    @Test
    fun aDragFollowsItsOrientation() = runRavenTest {
        var horizontal = 0f
        var vertical = 0f
        setContent {
            Column {
                Box(Modifier.size(80.dp).testTag("h").pointerInput(Unit) { detectHorizontalDragGestures { _, amount -> horizontal += amount } }) {}
                Box(Modifier.size(80.dp).testTag("v").pointerInput(Unit) { detectVerticalDragGestures { _, amount -> vertical += amount } }) {}
            }
        }
        onNodeWithTag("h").performMouseInput {
            moveTo(Offset(40f, 40f))
            press()
            moveBy(Offset(0f, 30f))
            release()
            moveTo(Offset(20f, 40f))
            press()
            moveBy(Offset(30f, 5f))
            moveBy(Offset(-10f, 0f))
            release()
        }
        assertEquals(12f, horizontal)
        onNodeWithTag("v").performMouseInput {
            moveTo(Offset(40f, 20f))
            press()
            moveBy(Offset(30f, 0f))
            release()
            moveTo(Offset(40f, 20f))
            press()
            moveBy(Offset(0f, 20f))
            release()
        }
        assertEquals(12f, vertical)
    }

    @Test
    fun aParentsDragCancelsAChildsClick() = runRavenTest {
        var clicks = 0
        var dragged = 0f
        setContent {
            Box(Modifier.size(200.dp).pointerInput(Unit) { detectDragGestures { _, amount -> dragged += amount.x } }) {
                Box(Modifier.size(80.dp).testTag("child").clickable { clicks++ }) {}
            }
        }
        onNodeWithTag("child").performMouseInput { click() }
        assertEquals(1, clicks)
        assertEquals(0f, dragged)
        onNodeWithTag("child").performMouseInput {
            moveTo(center)
            press()
            moveBy(Offset(20f, 0f))
            release()
        }
        assertEquals(1, clicks)
        assertEquals(12f, dragged)
    }

    @Test
    fun aLongClickIsNotAClick() = runRavenTest {
        val events = mutableListOf<String>()
        setContent {
            Box(Modifier.size(80.dp).testTag("area").combinedClickable(onLongClick = { events += "long" }) { events += "click" }) {}
        }
        onNodeWithTag("area").performMouseInput { longClick() }
        assertEquals(listOf("long"), events)
        onNodeWithTag("area").performMouseInput { click() }
        assertEquals(listOf("long", "click"), events)
    }

    @Test
    fun draggableHandsItsDeltasToItsState() = runRavenTest {
        var offset by mutableStateOf(0f)
        var reverse by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        val log = mutableListOf<String>()
        setContent {
            val state = rememberDraggableState { offset += it }
            Box(
                Modifier.size(80.dp).testTag("area").draggable(
                    state, Orientation.Horizontal, enabled = enabled, reverseDirection = reverse,
                    onDragStarted = { log += "started $it" }, onDragStopped = { log += "stopped $it" },
                ),
            ) {}
        }
        fun drag() = onNodeWithTag("area").performMouseInput {
            moveTo(Offset(10f, 40f))
            press()
            moveBy(Offset(20f, 0f))
            moveBy(Offset(10f, 3f))
            release()
        }
        drag()
        assertEquals(22f, offset)
        assertEquals(listOf("started Offset(x=10.0, y=40.0)", "stopped 0.0"), log)
        reverse = true
        drag()
        assertEquals(0f, offset)
        enabled = false
        drag()
        assertEquals(0f, offset)
    }
}
