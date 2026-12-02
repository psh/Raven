@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_TOUCH_DOWN
import raven.cinterop.R_TOUCH_MOVE
import raven.cinterop.R_TOUCH_UP
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_advance_touch
import raven.cinterop.Rwindow_inject_mouse_move
import raven.cinterop.Rwindow_inject_mouse_wheel
import raven.cinterop.Rwindow_inject_touch
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.VerticalScroll
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.nestedscroll.NestedScrollConnection
import raven.compose.ui.input.nestedscroll.NestedScrollSource
import raven.compose.ui.input.nestedscroll.nestedScroll
import raven.compose.ui.test.MouseButton
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NestedScrollTest {
    /** A header of up to 30 dp that collapses before the content scrolls down, and comes back once it is at the top. */
    private class CollapsingHeader : NestedScrollConnection {
        var height by mutableStateOf(30f)
        val sources = mutableListOf<NestedScrollSource>()

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            sources += source
            if (available.y >= 0f) return Offset.Zero
            val taken = maxOf(available.y, -height)
            height += taken
            return Offset(0f, taken)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (available.y <= 0f) return Offset.Zero
            val taken = minOf(available.y, 30f - height)
            height += taken
            return Offset(0f, taken)
        }
    }

    private fun RavenTestScope.list(header: CollapsingHeader, state: ScrollState) = setContent {
        Column(Modifier.nestedScroll(header)) {
            Box(Modifier.size(200.dp, header.height.dp)) {}
            VerticalScroll(Modifier.size(200.dp, 100.dp).testTag("list"), state) {
                repeat(30) { Box(Modifier.size(200.dp, 30.dp)) {} }
            }
        }
    }

    @Test
    fun aHeaderTakesPartOfTheWheelBeforeTheListAndTheRestAfter() = runRavenTest {
        val header = CollapsingHeader()
        val state = ScrollState(0)
        list(header, state)
        // A notch down (48 dp): the header's 30 first, the list the other 18.
        onNodeWithTag("list").performMouseInput {
            moveTo(center)
            scroll(1f)
        }
        assertEquals(0f, header.height)
        assertEquals(18, state.value)
        // A notch up: the list's 18 back, then the header's 30 from what was left.
        onNodeWithTag("list").performMouseInput { scroll(-1f) }
        assertEquals(0, state.value)
        assertEquals(30f, header.height)
        assertTrue(header.sources.all { it == NestedScrollSource.UserInput })
    }

    @Test
    fun aGlidesStepsAreASideEffect() = runRavenTest {
        val header = CollapsingHeader()
        val state = ScrollState(0)
        list(header, state)
        val list = onNodeWithTag("list").fetchWidget()
        val window = Rwidget_get_window(list)
        val rect = widgetRect(list)
        val x = rect.x + 50f
        Rwindow_inject_touch(window, 1, R_TOUCH_DOWN, x, rect.y + 90f)
        Rwindow_advance_touch(window, 0.016)
        Rwindow_inject_touch(window, 1, R_TOUCH_MOVE, x, rect.y + 70f)
        Rwindow_advance_touch(window, 0.016)
        Rwindow_inject_touch(window, 1, R_TOUCH_MOVE, x, rect.y + 50f)
        Rwindow_advance_touch(window, 0.016)
        Rwindow_inject_touch(window, 1, R_TOUCH_MOVE, x, rect.y + 30f)
        Rwindow_inject_touch(window, 1, R_TOUCH_UP, x, rect.y + 30f)
        Rwindow_advance_touch(window, 0.05)
        assertTrue(NestedScrollSource.UserInput in header.sources, "${header.sources}")
        assertTrue(NestedScrollSource.SideEffect in header.sources, "${header.sources}")
    }

    @Test
    fun aScrollbarDragIsNotOffered() = runRavenTest {
        val header = CollapsingHeader()
        val state = ScrollState(0)
        list(header, state)
        onNodeWithTag("list").performMouseInput {
            moveTo(Offset(width - 3f, 6f))
            press(MouseButton.Primary)
            moveBy(Offset(0f, 40f))
            release(MouseButton.Primary)
        }
        assertTrue(state.value > 0)
        assertEquals(emptyList(), header.sources)
        assertEquals(30f, header.height)
    }

    @Test
    fun theValueFollowsTheGlideFrameByFrame() = runRavenTest {
        val state = ScrollState(0)
        setContent {
            VerticalScroll(Modifier.size(200.dp, 100.dp).testTag("list"), state) {
                repeat(30) { Box(Modifier.size(200.dp, 30.dp)) {} }
            }
        }
        val list = onNodeWithTag("list").fetchWidget()
        val rect = widgetRect(list)
        val window = Rwidget_get_window(list)
        Rwindow_inject_mouse_move(window, rect.x + 50f, rect.y + 50f)
        mainClock.autoAdvance = false
        Rwindow_inject_mouse_wheel(window, 0f, -1f)
        frame()
        frame()
        assertTrue(state.value in 1..47, "mid-glide, not ${state.value}")
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(48, state.value)
    }

    @Test
    fun animateScrollToReturnsOnceTheGlideHasSettled() = runRavenTest {
        val state = ScrollState(0)
        var go by mutableStateOf(false)
        val seen = mutableListOf<Int>()
        var returned: Float? = null
        setContent {
            VerticalScroll(Modifier.height(100.dp), state) {
                repeat(30) { Box(Modifier.size(200.dp, 30.dp)) {} }
            }
            if (go) {
                LaunchedEffect(Unit) { returned = state.animateScrollTo(200) }
            }
        }
        go = true
        repeat(60) {
            frame()
            seen += state.value
        }
        assertEquals(200f, returned)
        assertEquals(200, state.value)
        assertTrue(seen.any { it in 1..199 }, "it glided: $seen")
    }
}
