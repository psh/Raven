package raven.compose.animation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.tween
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Modifier.animateContentSize (spec section 6, Animation), with the clock driven by hand. */
class AnimateContentSizeTest {
    private val linear = tween<IntSize>(200, easing = LinearEasing)

    private fun RavenTestScope.y(tag: String) = widgetRect(onNodeWithTag(tag).fetchWidget()).y

    @Test
    fun theSizeAnimatesAsTheContentGrowsAndShrinks() = runRavenTest {
        var tall by mutableStateOf(false)
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(Modifier.animateContentSize(linear)) { Box(Modifier.size(100.dp, if (tall) 100.dp else 50.dp)) {} }
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        val start = y("below") - y("top")
        assertEquals(60f, start, "no animation on the first layout")
        mainClock.autoAdvance = false
        tall = true
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val mid = y("below") - y("top")
        assertTrue(mid > 65f && mid < 105f, "growing: $mid")
        mainClock.advanceTimeBy(300)
        assertEquals(110f, y("below") - y("top"))
        tall = false
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val shrinking = y("below") - y("top")
        assertTrue(shrinking > 65f && shrinking < 105f, "shrinking: $shrinking")
        mainClock.advanceTimeBy(300)
        assertEquals(60f, y("below") - y("top"))
    }

    @Test
    fun textThatGrowsMovesWhatIsBelowGradually() = runRavenTest {
        var text by mutableStateOf("one")
        setContent {
            Column {
                Text(text, Modifier.testTag("text").animateContentSize(linear))
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        val before = y("below")
        mainClock.autoAdvance = false
        text = "one\ntwo\nthree\nfour"
        waitForIdle()
        mainClock.advanceTimeBy(300)
        val after = y("below")
        assertTrue(after > before + 20f, "grown: ${after - before}")
    }

    @Test
    fun aChangeMidWayTurnsRoundFromWhereItIs() = runRavenTest {
        var tall by mutableStateOf(false)
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(Modifier.animateContentSize(linear)) { Box(Modifier.size(100.dp, if (tall) 150.dp else 50.dp)) {} }
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        mainClock.autoAdvance = false
        tall = true
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val mid = y("below") - y("top")
        tall = false
        waitForIdle()
        mainClock.advanceTimeByFrame()
        val turned = y("below") - y("top")
        assertTrue(turned > 70f, "from where it was ($mid), not from the start: $turned")
        mainClock.advanceTimeBy(400)
        assertEquals(60f, y("below") - y("top"))
    }

    @Test
    fun paddingBeforeIsOutsideAndAfterIsInside() = runRavenTest {
        var tall by mutableStateOf(false)
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(Modifier.padding(10.dp).animateContentSize(linear).padding(5.dp)) { Box(Modifier.size(100.dp, if (tall) 100.dp else 50.dp)) {} }
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        assertEquals(10f + 10f + 60f + 10f, y("below") - y("top"))
        mainClock.autoAdvance = false
        tall = true
        waitForIdle()
        mainClock.advanceTimeBy(400)
        assertEquals(10f + 10f + 110f + 10f, y("below") - y("top"))
    }

    @Test
    fun theListenerHearsTheSizesOfEachAnimation() = runRavenTest {
        var tall by mutableStateOf(false)
        val heard = mutableListOf<Pair<IntSize, IntSize>>()
        setContent {
            Box(Modifier.animateContentSize(linear) { from, to -> heard += from to to }) { Box(Modifier.size(100.dp, if (tall) 100.dp else 50.dp)) {} }
        }
        mainClock.autoAdvance = false
        tall = true
        waitForIdle()
        mainClock.advanceTimeBy(400)
        assertEquals(listOf(IntSize(100, 50) to IntSize(100, 100)), heard)
    }

    @Test
    fun anAlignmentPlacesTheContentAtItsOwnSize() = runRavenTest {
        var tall by mutableStateOf(true)
        setContent {
            Box(Modifier.animateContentSize(linear, alignment = raven.compose.ui.Alignment.BottomCenter)) {
                Box(Modifier.testTag("content").size(100.dp, if (tall) 100.dp else 50.dp)) {}
            }
        }
        mainClock.autoAdvance = false
        val top = widgetRect(onNodeWithTag("content").fetchWidget()).y
        tall = false
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val content = widgetRect(onNodeWithTag("content").fetchWidget())
        assertEquals(50f, content.height, "its own size, not the animated one")
        assertTrue(content.y > top, "at the bottom of the taller box: ${content.y - top}")
    }
}
