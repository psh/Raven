@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.awaitFirstDown
import raven.compose.ui.input.pointer.changedToUp
import raven.compose.ui.input.pointer.claimPointer
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.input.pointer.positionChange
import raven.compose.ui.test.MouseButton
import raven.compose.ui.test.click
import raven.compose.ui.test.longClick
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class PointerInputTest {
    @Test
    fun aGestureAwaitsTheEventsAndTheirChanges() = runRavenTest {
        val seen = mutableListOf<String>()
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area").pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.single()
                            seen += when (event.type) {
                                PointerEventType.Move -> "move ${change.position} by ${change.positionChange()} pressed=${change.pressed}"
                                PointerEventType.Press -> "press ${event.button} at ${change.position} primary=${event.buttons.isPrimaryPressed}"
                                PointerEventType.Release -> "release ${event.button} up=${change.changedToUp()}"
                                PointerEventType.Scroll -> "scroll ${change.scrollDelta}"
                                else -> event.type.name.lowercase()
                            }
                        }
                    }
                },
            ) {}
        }
        onNodeWithTag("area").performMouseInput {
            moveTo(Offset(10f, 10f))
            moveTo(Offset(20f, 12f))
            press()
            moveBy(Offset(5f, 0f))
            release()
            scroll(1f)
        }
        // The first event starts the gesture and reaches it. Raven's first move into the window has no delta.
        assertEquals(
            listOf(
                "enter",
                "move Offset(x=10.0, y=10.0) by Offset(x=0.0, y=0.0) pressed=false",
                "move Offset(x=20.0, y=12.0) by Offset(x=10.0, y=2.0) pressed=false",
                "press Primary at Offset(x=20.0, y=12.0) primary=true",
                "move Offset(x=25.0, y=12.0) by Offset(x=5.0, y=0.0) pressed=true",
                "release Primary up=true",
                "scroll Offset(x=0.0, y=1.0)",
            ),
            seen,
        )
    }

    @Test
    fun everyButtonReachesAGesture() = runRavenTest {
        val buttons = mutableListOf<PointerButton?>()
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area").pointerInput(Unit) {
                    awaitPointerEventScope { while (true) awaitFirstDown().also { buttons += currentEvent.button } }
                },
            ) {}
        }
        onNodeWithTag("area").performMouseInput {
            moveTo(center)
            press(MouseButton.Secondary)
            release(MouseButton.Secondary)
            press(MouseButton.Tertiary)
            release(MouseButton.Tertiary)
        }
        assertEquals(listOf<PointerButton?>(PointerButton.Secondary, PointerButton.Tertiary), buttons)
    }

    @Test
    fun aConsumedEventStillReachesTheAncestorsGestures() = runRavenTest {
        val outer = mutableListOf<String>()
        setContent {
            Box(
                Modifier.size(80.dp).pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            outer += "down consumed=${down.isConsumed}"
                        }
                    }
                }.pointerInput(Unit) {
                    // The default awaitFirstDown leaves a consumed press alone.
                    awaitPointerEventScope { while (true) awaitFirstDown().also { outer += "unconsumed down" } }
                },
            ) {
                Box(
                    Modifier.size(40.dp).testTag("inner").pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitFirstDown().consume() }
                    },
                ) {}
            }
        }
        onNodeWithTag("inner").performMouseInput { click() }
        assertEquals(listOf("down consumed=true"), outer)
    }

    @Test
    fun handlersOnOneNodeSeeTheEventInnermostFirst() = runRavenTest {
        val order = mutableListOf<String>()
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area")
                    .pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitFirstDown(requireUnconsumed = false).also { order += "first, consumed=${it.isConsumed}" } }
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitFirstDown().also { order += "last"; it.consume() } }
                    },
            ) {}
        }
        onNodeWithTag("area").performMouseInput { click() }
        assertEquals(listOf("last", "first, consumed=true"), order)
    }

    @Test
    fun aClaimHandsTheOtherGesturesAConsumedEventAndKeepsThePointer() = runRavenTest {
        val outer = mutableListOf<String>()
        val inner = mutableListOf<Offset>()
        setContent {
            Box(
                Modifier.size(200.dp).pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitFirstDown(requireUnconsumed = false)
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.single().isConsumed) {
                                    outer += "cancelled"
                                    break
                                }
                                if (event.type == PointerEventType.Release) {
                                    outer += "released"
                                    break
                                }
                            }
                        }
                    }
                },
            ) {
                Box(
                    Modifier.size(40.dp).testTag("inner").pointerInput(Unit) {
                        awaitPointerEventScope {
                            awaitFirstDown()
                            awaitPointerEvent()
                            claimPointer()
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Move || event.type == PointerEventType.Release) inner += event.changes.single().position
                            }
                        }
                    },
                ) {}
            }
        }
        onNodeWithTag("inner").performMouseInput {
            moveTo(Offset(20f, 20f))
            press()
            moveBy(Offset(2f, 0f))
            // Far outside the inner widget: it still has the pointer.
            moveBy(Offset(100f, 0f))
            release()
        }
        assertEquals(listOf("cancelled"), outer)
        assertEquals(listOf(Offset(122f, 20f), Offset(122f, 20f)), inner)
    }

    @Test
    fun aGestureRestartsWhenItsKeyChangesAndEndsWhenItsNodeLeaves() = runRavenTest {
        var key by mutableStateOf(1)
        var shown by mutableStateOf(true)
        val log = mutableListOf<String>()
        setContent {
            if (shown) {
                Box(
                    Modifier.size(80.dp).testTag("area").pointerInput(key) {
                        val started = key
                        log += "start $started"
                        try {
                            awaitPointerEventScope { while (true) awaitPointerEvent() }
                        } finally {
                            log += "end $started"
                        }
                    },
                ) {}
            }
        }
        onNodeWithTag("area").performMouseInput { click() }
        key = 2
        onNodeWithTag("area").performMouseInput { click() }
        shown = false
        waitForIdle()
        assertEquals(listOf("start 1", "end 1", "start 2", "end 2"), log)
    }

    @Test
    fun aTimeoutFollowsTheTestClock() = runRavenTest {
        val results = mutableListOf<String>()
        setContent {
            Box(
                Modifier.size(80.dp).testTag("area").pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitFirstDown()
                            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                while (awaitPointerEvent().type != PointerEventType.Release) Unit
                                true
                            }
                            results += if (released == null) "long" else "short"
                            if (released == null) while (awaitPointerEvent().type != PointerEventType.Release) Unit
                        }
                    }
                },
            ) {}
        }
        onNodeWithTag("area").performMouseInput { click() }
        onNodeWithTag("area").performMouseInput {
            press()
            advanceEventTime(300)
        }
        assertEquals(listOf("short"), results)
        onNodeWithTag("area").performMouseInput {
            advanceEventTime(150)
            release()
        }
        assertEquals(listOf("short", "long"), results)
        onNodeWithTag("area").performMouseInput { longClick() }
        assertEquals(listOf("short", "long", "long"), results)
    }

    @Test
    fun aClickNeedsItsReleaseOverTheWidget() = runRavenTest {
        var clicks = 0
        setContent { Box(Modifier.size(80.dp).testTag("area").clickable { clicks++ }) {} }
        onNodeWithTag("area").performMouseInput {
            moveTo(center)
            press()
            moveTo(Offset(200f, 200f))
            release()
        }
        assertEquals(0, clicks)
        onNodeWithTag("area").performMouseInput { click() }
        assertEquals(1, clicks)
    }
}
