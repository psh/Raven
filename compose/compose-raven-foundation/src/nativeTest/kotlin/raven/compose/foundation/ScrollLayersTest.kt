@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation

import kotlinx.coroutines.runBlocking
import raven.cinterop.R_WIDGET_SCROLL_BOX
import raven.cinterop.Rwidget_get_type
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.aspectRatio
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.rememberLazyListState
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `verticalScroll` and `horizontalScroll` as scroll layers, and the scrollbars (spec section 6, Scrolling and lazy lists). */
class ScrollLayersTest {
    private fun RavenTestScope.top(tag: String): Float = widgetRect(onNodeWithTag(tag).fetchWidget()).y - widgetRect(onNodeWithTag("parent").fetchWidget()).y

    private fun RavenTestScope.column(state: ScrollState, enabled: Boolean = true) = setContent {
        Box(Modifier.testTag("parent")) {
            Column(Modifier.size(200.dp, 100.dp).verticalScroll(state, enabled).padding(16.dp).testTag("column")) {
                Box(Modifier.size(50.dp, 300.dp).testTag("item"))
            }
        }
    }

    @Test
    fun thePaddingAfterTheScrollScrollsWithTheContent() = runRavenTest {
        val state = ScrollState(0)
        column(state)
        assertEquals(16f, top("item"))
        runBlocking { state.scrollTo(100) }
        frame()
        assertEquals(-84f, top("item"))
        // the content is the padding and the item: 332 tall in a 100 view
        runBlocking { state.scrollToEnd() }
        assertEquals(232, state.value)
        val node = onNodeWithTag("column").fetchNode()
        assertEquals(1, node.decorationWidgets.size)
        assertEquals(R_WIDGET_SCROLL_BOX, Rwidget_get_type(node.scrollWidget))
    }

    @Test
    fun theStateFollowsTheUsersScrolling() = runRavenTest {
        val state = ScrollState(0)
        column(state)
        onNodeWithTag("column").performScrollBy(dy = 50f)
        assertEquals(50, state.value)
        // (the view's centre: the column's own widget is taller than the view, its centre out of sight)
        onNodeWithTag("parent").performMouseInput {
            moveTo(center)
            scroll(1f)
        }
        waitForIdle()
        assertTrue(state.value > 50, "the wheel scrolled it: ${state.value}")
    }

    @Test
    fun disabledItStopsTheWheelButNotTheState() = runRavenTest {
        val state = ScrollState(0)
        column(state, enabled = false)
        // (the view's centre: the column's own widget is taller than the view, its centre out of sight)
        onNodeWithTag("parent").performMouseInput {
            moveTo(center)
            scroll(1f)
        }
        waitForIdle()
        assertEquals(0, state.value)
        runBlocking { state.scrollTo(40) }
        frame()
        assertEquals(40, state.value)
    }

    @Test
    fun horizontally() = runRavenTest {
        val state = ScrollState(0)
        setContent {
            Box(Modifier.testTag("parent")) {
                Row(Modifier.size(100.dp, 50.dp).horizontalScroll(state).testTag("row")) {
                    Box(Modifier.size(300.dp, 50.dp))
                }
            }
        }
        onNodeWithTag("row").performScrollBy(dx = 120f)
        assertEquals(120, state.value)
    }

    @Test
    fun scrollLayersMixWithDecorationsAndSizeLayers() = runRavenTest {
        val state = ScrollState(0)
        setContent {
            Box(Modifier.testTag("parent")) {
                Column(
                    Modifier.width(200.dp).aspectRatio(2f).background(Color.Red).verticalScroll(state).padding(8.dp).testTag("column"),
                ) {
                    Box(Modifier.fillMaxWidth().height(400.dp).testTag("item"))
                }
            }
        }
        // the view: 200 by 100; the content: 8 + 400 + 8
        runBlocking { state.scrollToEnd() }
        assertEquals(316, state.value)
        assertEquals(3, onNodeWithTag("column").fetchNode().decorationWidgets.size)
    }

    @Test
    fun theScrollbarsCompileAndDrawNothing() = runRavenTest {
        setContent {
            Box(Modifier.testTag("parent")) {
                val list = rememberLazyListState()
                val scroll = ScrollState(0)
                LazyColumn(Modifier.size(100.dp), list) { items(3) { Box(Modifier.size(10.dp)) } }
                VerticalScrollbar(rememberScrollbarAdapter(list), Modifier.testTag("bar"))
                HorizontalScrollbar(rememberScrollbarAdapter(scroll), style = LocalScrollbarStyle.current.copy(thickness = 12.dp))
            }
        }
        onAllNodesWithTag("bar").assertCountEquals(0)
    }
}
