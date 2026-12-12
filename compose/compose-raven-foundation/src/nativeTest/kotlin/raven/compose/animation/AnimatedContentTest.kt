@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.animation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.tween
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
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

/** AnimatedContent and Crossfade (spec section 6, Animation), with the clock driven by hand. */
class AnimatedContentTest {
    private val linear = tween<Float>(200, easing = LinearEasing)

    /** The opacity of the content tagged [tag]: its AnimatedVisibility's, two nodes up. */
    private fun RavenTestScope.alphaOf(tag: String): Float = onNodeWithTag(tag).fetchNode().parentNode!!.parentNode!!.appliedAlpha

    @Test
    fun theOldFadesOutAsTheNewFadesInThenGoes() = runRavenTest {
        var target by mutableStateOf(0)
        setContent {
            AnimatedContent(target, transitionSpec = { fadeIn(linear) togetherWith fadeOut(linear) using null }) { s ->
                Box(Modifier.size(100.dp, 50.dp).testTag("c$s")) {}
            }
        }
        onNodeWithTag("c0").assertExists()
        assertEquals(1f, alphaOf("c0"), "the first content shows at once")
        mainClock.autoAdvance = false
        target = 1
        waitForIdle()
        mainClock.advanceTimeBy(100)
        assertTrue(alphaOf("c0") in 0.2f..0.8f, "old ${alphaOf("c0")}")
        assertTrue(alphaOf("c1") in 0.2f..0.8f, "new ${alphaOf("c1")}")
        mainClock.advanceTimeBy(300)
        onNodeWithTag("c0").assertDoesNotExist()
        assertEquals(1f, alphaOf("c1"))
    }

    @Test
    fun theSizeIsAnimatedFromTheOldContentsToTheNew() = runRavenTest {
        var big by mutableStateOf(false)
        setContent {
            AnimatedContent(
                big, Modifier.testTag("ac"),
                transitionSpec = { fadeIn(linear) togetherWith fadeOut(linear) using SizeTransform { _, _ -> tween<IntSize>(200, easing = LinearEasing) } },
            ) { b ->
                Box(Modifier.size(if (b) 200.dp else 100.dp, if (b) 100.dp else 50.dp)) {}
            }
        }
        assertEquals(100f, widgetRect(onNodeWithTag("ac").fetchWidget()).width)
        mainClock.autoAdvance = false
        big = true
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val mid = widgetRect(onNodeWithTag("ac").fetchWidget())
        assertTrue(mid.width > 110f && mid.width < 190f, "width ${mid.width}")
        assertTrue(mid.height > 55f && mid.height < 95f, "height ${mid.height}")
        mainClock.advanceTimeBy(400)
        val end = widgetRect(onNodeWithTag("ac").fetchWidget())
        assertEquals(200f, end.width)
        assertEquals(100f, end.height)
    }

    @Test
    fun aTargetThatComesBackMidExitTurnsRound() = runRavenTest {
        var target by mutableStateOf(0)
        setContent {
            AnimatedContent(target, transitionSpec = { fadeIn(linear) togetherWith fadeOut(linear) using null }) { s ->
                Box(Modifier.size(100.dp, 50.dp).testTag("c$s")) {}
            }
        }
        mainClock.autoAdvance = false
        target = 1
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val leaving = alphaOf("c0")
        target = 0
        waitForIdle()
        mainClock.advanceTimeByFrame()
        assertTrue(alphaOf("c0") >= leaving - 0.05f, "turned round from ${alphaOf("c0")}, not from nothing")
        mainClock.advanceTimeBy(400)
        assertEquals(1f, alphaOf("c0"))
        onNodeWithTag("c1").assertDoesNotExist()
    }

    @Test
    fun rapidChangesEndOnTheLastTarget() = runRavenTest {
        var target by mutableStateOf(0)
        setContent {
            AnimatedContent(target) { s -> Text("item $s", Modifier.testTag("c$s")) }
        }
        mainClock.autoAdvance = false
        for (t in 1..4) {
            target = t
            waitForIdle()
            mainClock.advanceTimeByFrame()
        }
        mainClock.advanceTimeBy(1500)
        onNodeWithTag("c4").assertExists()
        for (t in 0..3) onNodeWithTag("c$t").assertDoesNotExist()
    }

    @Test
    fun aSlideIntoTheContainerIsPartwayMidEnter() = runRavenTest {
        var target by mutableStateOf(0)
        setContent {
            AnimatedContent(target, transitionSpec = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(200, easing = LinearEasing)) togetherWith
                    slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Left, tween(200, easing = LinearEasing))
            }) { s -> Box(Modifier.size(100.dp, 50.dp).testTag("c$s")) {} }
        }
        mainClock.autoAdvance = false
        target = 1
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val x = onNodeWithTag("c1").fetchNode().parentNode!!.parentNode!!.appliedRenderTransform!!.translationX
        assertTrue(x in 20f..80f, "from the right: $x")
        mainClock.advanceTimeBy(300)
        onNodeWithTag("c0").assertDoesNotExist()
    }

    @Test
    fun crossfadeFadesBetweenContents() = runRavenTest {
        var page by mutableStateOf("a")
        setContent { Crossfade(page, animationSpec = linear) { p -> Text(p, Modifier.testTag(p)) } }
        mainClock.autoAdvance = false
        page = "b"
        waitForIdle()
        mainClock.advanceTimeBy(100)
        onNodeWithTag("a").assertExists()
        onNodeWithTag("b").assertExists()
        mainClock.advanceTimeBy(300)
        onNodeWithTag("a").assertDoesNotExist()
        onNodeWithTag("b").assertExists()
    }
}
