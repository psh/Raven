package raven.compose.foundation.lazy

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import raven.compose.foundation.Text
import raven.compose.foundation.clickable
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StickyHeaderTest {
    private fun RavenTestScope.top(tag: String) = widgetRect(onNodeWithTag(tag).fetchWidget()).y
    private fun RavenTestScope.left(tag: String) = widgetRect(onNodeWithTag(tag).fetchWidget()).x

    /** Sections of a 30 dp header and five 40 dp rows: 230 dp a section. */
    private fun RavenTestScope.column() = setContent {
        LazyColumn(Modifier.height(200.dp).testTag("list")) {
            repeat(4) { s ->
                stickyHeader(key = "h$s") {
                    var taps by rememberSaveable { mutableIntStateOf(0) }
                    Box(Modifier.height(30.dp).width(200.dp).testTag("h$s").clickable { taps++ }) { Text("Header $s: $taps") }
                }
                items(5, key = { "r$s-$it" }) { Box(Modifier.size(200.dp, 40.dp)) { Text("Row $s-$it") } }
            }
        }
    }

    @Test
    fun aHeaderSticksIsPushedOutAndIsReleased() = runRavenTest {
        column()
        val list = top("list")
        assertEquals(list, top("h0"))
        onNodeWithTag("list").performScrollBy(dy = 100f)
        assertEquals(list, top("h0"), "stuck at the start")
        // The next header 20 dp from the start: the stuck one is pushed 10 dp up.
        onNodeWithTag("list").performScrollBy(dy = 110f)
        assertEquals(list - 10f, top("h0"))
        onNodeWithTag("list").performScrollBy(dy = 40f)
        assertEquals(list, top("h1"), "the next section's header holds the start")
        onNodeWithTag("h0").assertDoesNotExist()
        onNodeWithTag("list").performScrollBy(dy = -250f)
        assertEquals(list, top("h0"), "back in its place")
    }

    @Test
    fun aHeadersSavedStateMovesWithIt() = runRavenTest {
        column()
        onNodeWithTag("h0").performClick()
        onNodeWithText("Header 0: 1").assertExists()
        onNodeWithTag("list").performScrollBy(dy = 100f)
        onNodeWithText("Header 0: 1").assertExists()
        onNodeWithTag("h0").performClick()
        onNodeWithTag("list").performScrollBy(dy = -100f)
        onNodeWithText("Header 0: 2").assertExists()
    }

    @Test
    fun aLazyRowsHeadersStickToItsStart() = runRavenTest {
        setContent {
            LazyRow(Modifier.width(200.dp).testTag("list")) {
                repeat(3) { s ->
                    stickyHeader(key = "h$s") { Box(Modifier.size(30.dp, 40.dp).testTag("h$s")) {} }
                    items(5) { Box(Modifier.size(40.dp, 40.dp)) {} }
                }
            }
        }
        val start = left("list")
        onNodeWithTag("list").performScrollBy(dx = 100f)
        assertEquals(start, left("h0"))
        onNodeWithTag("list").performScrollBy(dx = 150f)
        assertTrue(left("h1") == start || left("h1") > start, "the next header arriving")
    }
}
