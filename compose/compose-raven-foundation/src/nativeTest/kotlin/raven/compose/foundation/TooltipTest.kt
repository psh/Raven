package raven.compose.foundation

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.PopupPositionProvider
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.DpOffset
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** TooltipArea and BasicTooltipBox (spec section 6, Keys and tooltips), on the test clock. */
class TooltipTest {
    @Test
    fun aTooltipShowsAfterTheDelayAndGoesOnLeaving() = runRavenTest {
        setContent {
            Box(Modifier.padding(20.dp)) {
                TooltipArea(tooltip = { Text("Saves the file", Modifier.testTag("tip")) }, delayMillis = 500) {
                    Box(Modifier.size(80.dp, 30.dp).testTag("area"))
                }
            }
        }
        mainClock.autoAdvance = false
        onNodeWithTag("area").performMouseInput { moveTo(Offset(10f, 10f)) }
        mainClock.advanceTimeBy(300)
        onNodeWithTag("tip").assertDoesNotExist()
        mainClock.advanceTimeBy(300)
        onNodeWithTag("tip").assertExists()
        onNodeWithTag("area").performMouseInput { exit() }
        mainClock.advanceTimeByFrame()
        onNodeWithTag("tip").assertDoesNotExist()
    }

    @Test
    fun atTheCursorItIsBelowAndAfterIt() = runRavenTest {
        setContent {
            Box(Modifier.padding(20.dp)) {
                TooltipArea(
                    tooltip = { Text("tip", Modifier.testTag("tip")) }, delayMillis = 100,
                    tooltipPlacement = TooltipPlacement.CursorPoint(offset = DpOffset(0.dp, 16.dp)),
                ) { Box(Modifier.size(80.dp, 30.dp).testTag("area")) }
            }
        }
        mainClock.autoAdvance = false
        onNodeWithTag("area").performMouseInput { moveTo(Offset(10f, 5f)) }
        mainClock.advanceTimeBy(300)
        val area = widgetRect(onNodeWithTag("area").fetchWidget())
        val tip = widgetRect(onNodeWithTag("tip").fetchWidget())
        assertTrue(kotlin.math.abs(tip.x - (area.x + 10f)) <= 2f, "x ${tip.x} by the cursor at ${area.x + 10f}")
        assertTrue(kotlin.math.abs(tip.y - (area.y + 5f + 16f)) <= 2f, "y ${tip.y} 16 below the cursor at ${area.y + 5f}")
    }

    @Test
    fun besideTheComponentItIsBelowItsMiddle() = runRavenTest {
        setContent {
            Box(Modifier.padding(20.dp)) {
                TooltipArea(
                    tooltip = { Box(Modifier.size(40.dp, 10.dp).testTag("tip")) }, delayMillis = 100,
                    tooltipPlacement = TooltipPlacement.ComponentRect(),
                ) { Box(Modifier.size(80.dp, 30.dp).testTag("area")) }
            }
        }
        mainClock.autoAdvance = false
        onNodeWithTag("area").performMouseInput { moveTo(Offset(70f, 20f)) }
        mainClock.advanceTimeBy(300)
        val area = widgetRect(onNodeWithTag("area").fetchWidget())
        val tip = widgetRect(onNodeWithTag("tip").fetchWidget())
        assertTrue(kotlin.math.abs((tip.x + tip.width / 2) - (area.x + area.width / 2)) <= 2f, "centred under it: ${tip.x}")
        assertTrue(kotlin.math.abs(tip.y - (area.y + area.height)) <= 2f, "just below it: ${tip.y} for ${area.y + area.height}")
    }

    @Test
    fun aBasicTooltipBoxFollowsItsState() = runRavenTest {
        lateinit var state: BasicTooltipState
        lateinit var scope: CoroutineScope
        val below = PopupPositionProvider { anchor, _, _, _ -> IntOffset(anchor.left, anchor.bottom) }
        setContent {
            state = rememberBasicTooltipState(isPersistent = true)
            scope = rememberCoroutineScope()
            BasicTooltipBox(below, tooltip = { Text("hint", Modifier.testTag("tip")) }, state = state, enableUserInput = false) {
                Box(Modifier.size(60.dp, 20.dp).testTag("box"))
            }
        }
        onNodeWithTag("tip").assertDoesNotExist()
        scope.launch { state.show() }
        waitForIdle()
        assertTrue(state.isVisible)
        onNodeWithTag("tip").assertExists()
        state.dismiss()
        waitForIdle()
        assertFalse(state.isVisible)
        onNodeWithTag("tip").assertDoesNotExist()
    }

    @Test
    fun aShortLivedTooltipGoesByItself() = runRavenTest {
        lateinit var state: BasicTooltipState
        lateinit var scope: CoroutineScope
        setContent {
            state = rememberBasicTooltipState(isPersistent = false)
            scope = rememberCoroutineScope()
            BasicTooltipBox(PopupPositionProvider { a, _, _, _ -> IntOffset(a.left, a.bottom) }, tooltip = { Text("brief", Modifier.testTag("tip")) }, state = state) {
                Box(Modifier.size(60.dp, 20.dp))
            }
        }
        mainClock.autoAdvance = false
        scope.launch { state.show() }
        mainClock.advanceTimeBy(500)
        onNodeWithTag("tip").assertExists()
        mainClock.advanceTimeBy(1200)
        onNodeWithTag("tip").assertDoesNotExist()
        assertEquals(false, state.isVisible)
    }
}
