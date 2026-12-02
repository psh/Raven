package raven.compose.foundation.lazy

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.runBlocking
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.foundation.lazy.grid.GridCells
import raven.compose.foundation.lazy.grid.GridItemSpan
import raven.compose.foundation.lazy.grid.LazyGridState
import raven.compose.foundation.lazy.grid.LazyVerticalGrid
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LazyGridTest {
    @Test
    fun aHundredThousandItemsComposeOnlyTheLinesNearTheView() = runRavenTest {
        val composed = mutableSetOf<Int>()
        val state = LazyGridState()
        setContent {
            LazyVerticalGrid(GridCells.Fixed(4), Modifier.size(400.dp, 300.dp), state) {
                items(100_000, key = { it }) { index ->
                    DisposableEffect(index) {
                        composed += index
                        onDispose { composed -= index }
                    }
                    Box(Modifier.height(50.dp)) { Text("$index") }
                }
            }
        }
        assertTrue(composed.size in 8..60, "${composed.size} composed")
        runBlocking { state.scrollToItem(50_001) }
        waitForIdle()
        assertEquals(50_000, state.firstVisibleItemIndex, "the first of its line")
        assertTrue(50_001 in composed && 0 !in composed)
        assertTrue(composed.size in 8..60, "${composed.size} composed")
        val info = state.layoutInfo.visibleItemsInfo.first()
        assertEquals(50_000, info.index)
        assertEquals(0, info.column)
        assertEquals(12_500, info.row)
    }

    @Test
    fun adaptiveColumnsFollowTheWidth() = runRavenTest {
        var width by mutableStateOf(400)
        setContent {
            LazyVerticalGrid(GridCells.Adaptive(100.dp), Modifier.width(width.dp).height(300.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(20, key = { it }) { Box(Modifier.height(40.dp).testTag("i$it")) {} }
            }
        }
        // 400 dp: three columns of 100 at least, 126.7 each with 10 between.
        assertEquals(widgetRect(onNodeWithTag("i0").fetchWidget()).y, widgetRect(onNodeWithTag("i2").fetchWidget()).y)
        assertTrue(widgetRect(onNodeWithTag("i3").fetchWidget()).y > widgetRect(onNodeWithTag("i0").fetchWidget()).y)
        width = 600
        waitForIdle()
        // 600 dp: five columns (six would need 650).
        assertEquals(widgetRect(onNodeWithTag("i0").fetchWidget()).y, widgetRect(onNodeWithTag("i4").fetchWidget()).y)
        assertTrue(widgetRect(onNodeWithTag("i5").fetchWidget()).y > widgetRect(onNodeWithTag("i0").fetchWidget()).y)
    }

    @Test
    fun spansMakeLinesAndAJumpFindsAFarItem() = runRavenTest {
        val state = LazyGridState()
        setContent {
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.size(300.dp), state) {
                // Every tenth item a header taking the whole line.
                items(10_000, key = { it }, span = { if (it % 10 == 0) GridItemSpan(maxLineSpan) else GridItemSpan(1) }) {
                    Box(Modifier.height(30.dp).testTag("i$it")) {}
                }
            }
        }
        val header = widgetRect(onNodeWithTag("i0").fetchWidget())
        assertEquals(300f, header.width, "the header takes the line")
        assertEquals(widgetRect(onNodeWithTag("i1").fetchWidget()).y, widgetRect(onNodeWithTag("i3").fetchWidget()).y)
        // 1, 2, 3 then 4, 5, 6 then 7, 8, 9: the next header starts a line of its own.
        assertTrue(widgetRect(onNodeWithTag("i10").fetchWidget()).y > widgetRect(onNodeWithTag("i7").fetchWidget()).y)
        runBlocking { state.scrollToItem(7_005) }
        waitForIdle()
        onNodeWithTag("i7005").assertExists()
        assertEquals(7_004, state.firstVisibleItemIndex)
    }
}
