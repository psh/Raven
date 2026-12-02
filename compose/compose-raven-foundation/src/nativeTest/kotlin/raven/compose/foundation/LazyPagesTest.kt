@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.runBlocking
import raven.cinterop.Rwidget_focus
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.foundation.pager.HorizontalPager
import raven.compose.foundation.pager.PagerState
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Lazy pages: a pager composes the page shown and those beside it, the others empty Boxes. */
class LazyPagesTest {
    @Test
    fun onlyThePagesNearTheOneShownAreComposed() = runRavenTest {
        val composed = mutableSetOf<Int>()
        var beyond by mutableIntStateOf(0)
        val state = PagerState { 20 }
        setContent {
            HorizontalPager(state, Modifier.size(300.dp, 200.dp).testTag("pager"), beyondViewportPageCount = beyond) { page ->
                DisposableEffect(page) {
                    composed += page
                    onDispose { composed -= page }
                }
                Text("page $page")
            }
        }
        assertEquals(setOf(0, 1), composed)
        runBlocking { state.scrollToPage(10) }
        waitForIdle()
        assertEquals(setOf(9, 10, 11), composed)
        beyond = 2
        waitForIdle()
        assertEquals((7..13).toSet(), composed)
    }

    @Test
    fun aSwipeFindsTheNextPageReady() = runRavenTest {
        val state = PagerState { 5 }
        setContent { HorizontalPager(state, Modifier.size(300.dp, 200.dp).testTag("pager")) { Text("page $it") } }
        onNodeWithText("page 1").assertExists()
        onNodeWithTag("pager").performMouseInput {
            moveTo(Offset(250f, 100f))
            press()
            moveBy(Offset(-100f, 0f))
            moveBy(Offset(-100f, 0f))
            release()
            advanceEventTime(600)
        }
        assertEquals(1, state.currentPage)
        onNodeWithText("page 2").assertExists()
        onNodeWithText("page 0").assertExists()
    }

    @Test
    fun homeAndEndShowTheirPage() = runRavenTest {
        val state = PagerState { 30 }
        setContent { HorizontalPager(state, Modifier.size(300.dp, 200.dp).testTag("pager")) { Text("page $it") } }
        Rwidget_focus(onNodeWithTag("pager").fetchWidget())
        pressKey(Key.MoveEnd)
        assertEquals(29, state.currentPage)
        onNodeWithText("page 29").assertExists()
        pressKey(Key.MoveHome)
        assertEquals(0, state.currentPage)
        onNodeWithText("page 0").assertExists()
    }

    @Test
    fun aPagesSavedStateComesBackUnderItsKey() = runRavenTest {
        val state = PagerState { 10 }
        setContent {
            HorizontalPager(state, Modifier.size(300.dp, 200.dp), key = { "p$it" }) { page ->
                var taps by rememberSaveable { mutableIntStateOf(0) }
                Box(Modifier.size(100.dp).testTag("tap $page").clickable { taps++ }) { Text("page $page: $taps") }
            }
        }
        onNodeWithTag("tap 0").performClick()
        onNodeWithText("page 0: 1").assertExists()
        runBlocking { state.scrollToPage(6) }
        waitForIdle()
        onNodeWithTag("tap 0").assertDoesNotExist()
        runBlocking { state.scrollToPage(0) }
        waitForIdle()
        onNodeWithText("page 0: 1").assertExists()
    }

    @Test
    fun anEmptyPageHoldsTheSizeItHad() = runRavenTest {
        val state = PagerState { 10 }
        setContent { HorizontalPager(state, Modifier.testTag("pager")) { Box(Modifier.size(120.dp, 80.dp)) {} } }
        val before = widgetRect(onNodeWithTag("pager").fetchWidget())
        runBlocking { state.scrollToPage(8) }
        waitForIdle()
        val after = widgetRect(onNodeWithTag("pager").fetchWidget())
        assertEquals(before.width, after.width)
        assertEquals(before.height, after.height)
    }
}
