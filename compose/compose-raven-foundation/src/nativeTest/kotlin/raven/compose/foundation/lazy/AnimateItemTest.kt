@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.lazy

import androidx.compose.runtime.mutableStateListOf
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.tween
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AnimateItemTest {
    private val rows = mutableStateListOf("a", "b", "c", "d")

    private fun RavenTestScope.list() = setContent {
        LazyColumn(Modifier.height(300.dp)) {
            items(rows, key = { it }) { row ->
                Box(
                    Modifier.size(100.dp, 40.dp).testTag(row).animateItem(
                        fadeInSpec = tween(200, easing = LinearEasing),
                        placementSpec = tween(200, easing = LinearEasing),
                        fadeOutSpec = tween(200, easing = LinearEasing),
                    ),
                ) { Text(row) }
            }
        }
    }

    private fun RavenTestScope.y(tag: String) = onNodeWithTag(tag).fetchNode().appliedRenderTransform?.translationY ?: 0f
    private fun RavenTestScope.alpha(tag: String) = onNodeWithTag(tag).fetchNode().appliedAlpha

    @Test
    fun aMovedItemGlidesFromItsOldPlace() = runRavenTest {
        list()
        mainClock.autoAdvance = false
        rows.remove("a")
        rows.add(2, "a")
        waitForIdle()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(100)
        // "a" moved down 80 dp: drawn partway back up towards its old place; "b" moved up 40.
        assertTrue(y("a") in -60f..-20f, "a at ${y("a")}")
        assertTrue(y("b") in 10f..30f, "b at ${y("b")}")
        mainClock.advanceTimeBy(300)
        assertEquals(0f, y("a"))
        assertNull(onNodeWithTag("b").fetchNode().appliedRenderTransform)
    }

    @Test
    fun anInsertedItemFadesIn() = runRavenTest {
        list()
        mainClock.autoAdvance = false
        rows.add(1, "new")
        waitForIdle()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(100)
        assertTrue(alpha("new") in 0.2f..0.8f, "alpha ${alpha("new")}")
        mainClock.advanceTimeBy(300)
        assertEquals(1f, alpha("new"))
    }

    @Test
    fun aRemovedItemFadesOutBeforeItGoes() = runRavenTest {
        list()
        mainClock.autoAdvance = false
        rows.remove("b")
        waitForIdle()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(100)
        onNodeWithTag("b").assertExists()
        assertTrue(alpha("b") in 0.2f..0.8f, "alpha ${alpha("b")}")
        mainClock.advanceTimeBy(300)
        waitForIdle()
        onNodeWithTag("b").assertDoesNotExist()
    }

    @Test
    fun anItemRemovedAgainMidFadeGoes() = runRavenTest {
        list()
        mainClock.autoAdvance = false
        rows.add(1, "new")
        waitForIdle()
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeBy(100)
        rows.remove("new")
        waitForIdle()
        mainClock.advanceTimeBy(400)
        waitForIdle()
        onNodeWithTag("new").assertDoesNotExist()
        assertEquals(listOf("a", "b", "c", "d"), rows.toList())
    }
}
