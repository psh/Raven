@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.lazy

import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.runBlocking
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.tween
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.foundation.lazy.grid.GridCells
import raven.compose.foundation.lazy.grid.LazyGridState
import raven.compose.foundation.lazy.grid.LazyHorizontalGrid
import raven.compose.foundation.lazy.grid.LazyVerticalGrid
import raven.compose.foundation.lazy.grid.items
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LazyGridMoreTest {
    @Test
    fun aHorizontalGridScrollsSidewaysAndJumps() = runRavenTest {
        val state = LazyGridState()
        setContent {
            LazyHorizontalGrid(GridCells.Fixed(3), Modifier.size(300.dp, 150.dp).testTag("grid"), state) {
                items(3_000, key = { it }) { Box(Modifier.width(60.dp).testTag("i$it")) {} }
            }
        }
        // Top to bottom first: items 0, 1, 2 one above the other, 3 beside 0.
        val i0 = widgetRect(onNodeWithTag("i0").fetchWidget())
        assertEquals(i0.x, widgetRect(onNodeWithTag("i2").fetchWidget()).x)
        assertTrue(widgetRect(onNodeWithTag("i2").fetchWidget()).y > i0.y)
        assertEquals(i0.y, widgetRect(onNodeWithTag("i3").fetchWidget()).y)
        assertEquals(50f, i0.height, "a row of the 150 dp")
        onNodeWithTag("grid").performScrollBy(dx = 125f)
        waitForIdle()
        assertEquals(6, state.firstVisibleItemIndex, "the third line in view")
        runBlocking { state.scrollToItem(2_000) }
        waitForIdle()
        onNodeWithTag("i2000").assertExists()
        assertEquals(1_998, state.firstVisibleItemIndex)
    }

    @Test
    fun anItemMovedToAnotherLineGlides() = runRavenTest {
        val items = mutableStateListOf(1, 2, 3, 4, 5, 6)
        setContent {
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.size(300.dp)) {
                items(items, key = { it }) {
                    Box(Modifier.size(50.dp).testTag("i$it").animateItem(placementSpec = tween(200, easing = LinearEasing))) {}
                }
            }
        }
        mainClock.autoAdvance = false
        // 1 goes to the end: from the first line's start to the second line's end.
        items.remove(1)
        items.add(1)
        waitForIdle()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(100)
        val t = onNodeWithTag("i1").fetchNode().appliedRenderTransform!!
        assertTrue(t.translationX < -40f && t.translationY < -10f, "partway back towards its old place: $t")
        mainClock.advanceTimeBy(300)
        assertNull(onNodeWithTag("i1").fetchNode().appliedRenderTransform)
    }
}
