package raven.compose.foundation

import kotlinx.coroutines.runBlocking
import raven.cinterop.Rscroll_box_animate_offset
import raven.compose.foundation.gestures.ScrollableState
import raven.compose.foundation.gestures.scrollBy
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.foundation.lazy.LazyColumn
import raven.compose.foundation.lazy.LazyListState
import raven.compose.foundation.lazy.grid.GridCells
import raven.compose.foundation.lazy.grid.LazyGridState
import raven.compose.foundation.lazy.grid.LazyVerticalGrid
import raven.compose.foundation.lazy.grid.items
import raven.compose.foundation.lazy.items
import raven.compose.ui.Modifier
import raven.compose.ui.PaddingValues
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A lazy list's `contentPadding`, `fillParentMax*` and the scroll states' members (spec section 6, Scrolling and lazy lists). */
class ContentPaddingTest {
    private fun RavenTestScope.rect(tag: String): List<Float> {
        val parent = widgetRect(onNodeWithTag("parent").fetchWidget())
        val r = widgetRect(onNodeWithTag(tag).fetchWidget())
        return listOf(r.x - parent.x, r.y - parent.y, r.width, r.height)
    }

    private fun RavenTestScope.paddedList(state: LazyListState) = setContent {
        Box(Modifier.testTag("parent")) {
            LazyColumn(Modifier.size(100.dp, 200.dp), state, PaddingValues(start = 5.dp, top = 20.dp, end = 5.dp, bottom = 30.dp)) {
                items((0 until 20).toList()) { Box(Modifier.fillMaxWidth().height(50.dp).testTag("item$it")) }
            }
        }
    }

    @Test
    fun theContentPaddingScrollsWithTheItems() = runRavenTest {
        val state = LazyListState()
        paddedList(state)
        assertEquals(5f, rect("item0")[0])
        assertEquals(20f, rect("item0")[1])
        assertEquals(0, state.firstVisibleItemIndex)
        assertEquals(0, state.firstVisibleItemScrollOffset)
        assertEquals(20, state.layoutInfo.beforeContentPadding)
        assertEquals(30, state.layoutInfo.afterContentPadding)
        assertEquals(-20, state.layoutInfo.viewportStartOffset)
        assertEquals(0, state.layoutInfo.visibleItemsInfo.first().offset)
        assertFalse(state.canScrollBackward)
        assertTrue(state.canScrollForward)

        // to the end: the last item ends the padding's 30 above the view's end
        runBlocking { state.scrollToItem(19) }
        waitForIdle()
        assertEquals(200f - 30f - 50f, rect("item19")[1])
        assertFalse(state.canScrollForward)
        assertTrue(state.canScrollBackward)

        // and back past the first item's start: its padding comes back
        runBlocking { state.scrollToItem(0) }
        waitForIdle()
        assertEquals(20f, rect("item0")[1])
    }

    @Test
    fun aGridsCellsShareWhatThePaddingLeaves() = runRavenTest {
        setContent {
            Box(Modifier.testTag("parent")) {
                LazyVerticalGrid(GridCells.Fixed(2), Modifier.size(200.dp, 200.dp), LazyGridState(), PaddingValues(10.dp)) {
                    items((0 until 6).toList()) { Box(Modifier.height(40.dp).testTag("cell$it")) }
                }
            }
        }
        assertEquals(listOf(10f, 10f, 90f, 40f), rect("cell0"))
        assertEquals(100f, rect("cell1")[0])
    }

    @Test
    fun fillParentMaxTakesAShareOfTheList() = runRavenTest {
        setContent {
            Box(Modifier.testTag("parent")) {
                LazyColumn(Modifier.size(100.dp, 200.dp)) {
                    item { Box(Modifier.fillParentMaxHeight(0.5f).fillParentMaxWidth(0.5f).testTag("half")) }
                    item { Box(Modifier.fillParentMaxSize().testTag("whole")) }
                }
            }
        }
        assertEquals(listOf(0f, 0f, 50f, 100f), rect("half"))
        assertEquals(200f, rect("whole")[3])
    }

    @Test
    fun aScrollStatesExtentsAndScrolling() = runRavenTest {
        val state = ScrollState(0)
        setContent {
            Column(Modifier.size(100.dp, 100.dp).verticalScroll(state).testTag("column")) {
                Box(Modifier.size(50.dp, 400.dp))
            }
        }
        assertEquals(300, state.maxValue)
        assertEquals(100, state.viewportSize)
        assertTrue(state.canScrollForward)
        assertFalse(state.canScrollBackward)
        val scrollable: ScrollableState = state
        assertEquals(40f, runBlocking { scrollable.scrollBy(40f) })
        frame()
        assertEquals(40, state.value)
        assertEquals(260f, runBlocking { scrollable.scrollBy(1000f) })
        frame()
        assertFalse(state.canScrollForward)

        // a glide is a scroll in progress until it settles
        assertFalse(state.isScrollInProgress)
        Rscroll_box_animate_offset(onNodeWithTag("column").fetchNode().scrollWidget, 0f, 0f)
        frame()
        assertTrue(state.isScrollInProgress)
        waitForIdle()
        assertFalse(state.isScrollInProgress)
        assertEquals(0, state.value)
    }

    @Test
    fun aLazyListScrollsBy() = runRavenTest {
        val state = LazyListState()
        paddedList(state)
        val moved = state.dispatchRawDelta(75f)
        assertEquals(75f, moved)
        waitForIdle()
        // the items' places start after the padding: 75 is 25 into the second item, as scrollToItem(1, 25) gives
        assertEquals(1, state.firstVisibleItemIndex)
        assertEquals(25, state.firstVisibleItemScrollOffset)
    }
}
