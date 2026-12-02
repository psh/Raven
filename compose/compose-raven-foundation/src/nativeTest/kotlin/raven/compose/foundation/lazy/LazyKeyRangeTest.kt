package raven.compose.foundation.lazy

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import raven.compose.foundation.Text
import raven.compose.foundation.layout.height
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Keys near the view: the range a lazy list knows the keys of, and a list of 100,000 items asking only for those. */
class LazyKeyRangeTest {
    @Test
    fun theRangeIsTheBlockAroundTheFirstItemInViewWithOneEachSide() {
        assertEquals(0..199, nearRange(0, 100_000))
        assertEquals(0..199, nearRange(99, 100_000))
        assertEquals(0..299, nearRange(100, 100_000))
        assertEquals(49_900..50_199, nearRange(50_042, 100_000))
        assertEquals(99_800..99_999, nearRange(99_999, 100_000))
        assertEquals(0..9, nearRange(5, 10))
        assertTrue(nearRange(0, 0).isEmpty())
    }

    @Test
    fun itemsKnowTheKeysOfTheirRangeOnly() {
        var asked = 0
        val items = LazyListItems({ items(100_000, key = { asked++; "k$it" }) {} }, near = 50_042)
        assertEquals(300, asked, "the range's keys, once")
        assertEquals("k50000", items.keyNear(50_000))
        assertNull(items.keyNear(10))
        assertEquals(50_100, items.indexOf("k50100"))
        assertNull(items.indexOf("k10"), "outside the range: the anchor falls back to its index")
        assertEquals("k10", items.keyOf(10), "asked of the app outside it")
        assertEquals(301, asked)
    }

    @Test
    fun duplicateKeysAreCheckedWithinTheRange() {
        assertFailsWith<IllegalArgumentException> { LazyListItems({ items(1000, key = { it % 50 }) {} }) }
        // Outside the range they aren't looked at.
        LazyListItems({ items(1000, key = { if (it < 500) it else 0 }) {} })
    }

    @Test
    fun aListOfAHundredThousandItemsAsksOnlyForKeysNearTheView() = runRavenTest {
        var asked = 0
        val state = LazyListState()
        lateinit var jump: (Int) -> Unit
        setContent {
            val scope = rememberCoroutineScope()
            jump = { index -> scope.launch { state.scrollToItem(index) } }
            LazyColumn(Modifier.height(200.dp).testTag("list"), state) {
                items(100_000, key = { asked++; it }) { Text("Row $it") }
            }
        }
        assertTrue(asked < 1_000, "asked for $asked keys")
        jump(60_000)
        waitForIdle()
        assertEquals(60_000, state.firstVisibleItemIndex)
        assertTrue(asked < 3_000, "asked for $asked keys after a jump")
        onNodeWithText("Row 60000").assertExists()
        val before = asked
        repeat(3) { onNodeWithTag("list").performScrollBy(dy = 150f) }
        assertTrue(asked - before < 1_000, "asked for ${asked - before} more keys while scrolling")
    }
}
