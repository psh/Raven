@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.animation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.animation.core.RavenAnimation
import raven.compose.animation.core.tween
import raven.compose.animation.core.LinearEasing
import raven.compose.foundation.Text
import raven.compose.foundation.clickable
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.click
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** AnimatedVisibility: each part of its enter and exit animated with its spec, the content removed after the exit. */
class AnimatedVisibilityTest {
    @AfterTest
    fun restore() {
        RavenAnimation.enabled = true
    }

    private fun RavenTestScope.alpha() = onNodeWithTag("av").fetchNode().appliedAlpha
    private fun RavenTestScope.transform() = onNodeWithTag("av").fetchNode().appliedRenderTransform

    @Test
    fun aFadeASlideAndAScaleArePartwayMidEnter() = runRavenTest {
        var visible by mutableStateOf(false)
        val spec = tween<Float>(200, easing = LinearEasing)
        setContent {
            AnimatedVisibility(
                visible, Modifier.testTag("av"),
                enter = fadeIn(spec) + slideInHorizontally(tween(200, easing = LinearEasing)) { -100 } + scaleIn(spec, 0.5f),
            ) { Box(Modifier.size(100.dp, 50.dp)) {} }
        }
        mainClock.autoAdvance = false
        visible = true
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val mid = transform()!!
        assertTrue(alpha() in 0.2f..0.8f, "alpha ${alpha()}")
        assertTrue(mid.translationX in -80f..-20f, "x ${mid.translationX}")
        assertTrue(mid.scaleX in 0.6f..0.9f, "scale ${mid.scaleX}")
        assertEquals(50f, mid.originX, "about the middle of the content")
        mainClock.advanceTimeBy(300)
        assertEquals(1f, alpha())
        assertNull(transform())
    }

    @Test
    fun anExpandMovesTheSiblingsWithIt() = runRavenTest {
        var visible by mutableStateOf(false)
        setContent {
            Column {
                AnimatedVisibility(visible, Modifier.testTag("av"), enter = expandVertically(tween(200, easing = LinearEasing)), exit = shrinkVertically(tween(200, easing = LinearEasing))) {
                    Box(Modifier.size(100.dp, 50.dp)) {}
                }
                Box(Modifier.size(100.dp, 20.dp).testTag("below")) {}
            }
        }
        val top = widgetRect(onNodeWithTag("below").fetchWidget()).y
        mainClock.autoAdvance = false
        visible = true
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val mid = widgetRect(onNodeWithTag("below").fetchWidget()).y
        assertTrue(mid > top + 5 && mid < top + 45, "below at ${mid - top}")
        mainClock.advanceTimeBy(300)
        assertEquals(top + 50, widgetRect(onNodeWithTag("below").fetchWidget()).y)
        visible = false
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val shrinking = widgetRect(onNodeWithTag("below").fetchWidget()).y
        assertTrue(shrinking > top + 5 && shrinking < top + 45, "below at ${shrinking - top}")
        mainClock.advanceTimeBy(300)
        assertEquals(top, widgetRect(onNodeWithTag("below").fetchWidget()).y)
        onNodeWithTag("av").assertDoesNotExist()
    }

    @Test
    fun theContentFadesOutBeforeItIsRemoved() = runRavenTest {
        var visible by mutableStateOf(true)
        setContent {
            AnimatedVisibility(visible, exit = fadeOut(tween(200))) { Text("shown") }
        }
        onNodeWithText("shown").assertExists()
        // Waiting for idle would run the fade, which recomposes every frame, to its end.
        mainClock.autoAdvance = false
        visible = false
        mainClock.advanceTimeBy(100)
        onNodeWithText("shown").assertExists()
        mainClock.advanceTimeBy(200)
        onNodeWithText("shown").assertDoesNotExist()
        visible = true
        onNodeWithText("shown").assertExists()
    }

    @Test
    fun aFlipMidExitTurnsRoundFromWhereItIs() = runRavenTest {
        var visible by mutableStateOf(true)
        setContent {
            AnimatedVisibility(visible, Modifier.testTag("av"), enter = fadeIn(tween(200, easing = LinearEasing)), exit = fadeOut(tween(200, easing = LinearEasing))) { Text("shown") }
        }
        mainClock.autoAdvance = false
        visible = false
        waitForIdle()
        mainClock.advanceTimeBy(100)
        val half = alpha()
        assertTrue(half in 0.2f..0.8f, "alpha $half")
        visible = true
        waitForIdle()
        mainClock.advanceTimeByFrame()
        assertTrue(alpha() >= half, "from where it was, not from 0: ${alpha()} after $half")
        mainClock.advanceTimeBy(300)
        assertEquals(1f, alpha())
        onNodeWithText("shown").assertExists()
    }

    @Test
    fun leavingTheCompositionMidExitRemovesItAtOnce() = runRavenTest {
        var visible by mutableStateOf(true)
        var composed by mutableStateOf(true)
        setContent {
            if (composed) AnimatedVisibility(visible, exit = fadeOut(tween(500))) { Text("shown") }
        }
        mainClock.autoAdvance = false
        visible = false
        mainClock.advanceTimeBy(100)
        onNodeWithText("shown").assertExists()
        composed = false
        waitForIdle()
        onNodeWithText("shown").assertDoesNotExist()
    }

    @Test
    fun exitingContentTakesNoInput() = runRavenTest {
        var visible by mutableStateOf(true)
        var clicks = 0
        setContent {
            Box(Modifier.size(200.dp).testTag("area")) {
                AnimatedVisibility(visible, exit = fadeOut(tween(500))) { Box(Modifier.size(100.dp).clickable { clicks++ }) {} }
            }
        }
        onNodeWithTag("area").performMouseInput { click(raven.compose.ui.geometry.Offset(50f, 50f)) }
        assertEquals(1, clicks)
        mainClock.autoAdvance = false
        visible = false
        waitForIdle()
        mainClock.advanceTimeBy(100)
        onNodeWithTag("area").performMouseInput { click(raven.compose.ui.geometry.Offset(50f, 50f)) }
        assertEquals(1, clicks)
    }

    @Test
    fun noExitOrDisabledAnimationsRemoveItAtOnce() = runRavenTest {
        var visible by mutableStateOf(true)
        var exit by mutableStateOf(ExitTransition.None)
        setContent {
            AnimatedVisibility(visible, enter = slideInVertically(), exit = exit) { Text("shown") }
        }
        visible = false
        onNodeWithText("shown").assertDoesNotExist()
        exit = fadeOut(tween(1000))
        visible = true
        onNodeWithText("shown").assertExists()
        RavenAnimation.enabled = false
        visible = false
        onNodeWithText("shown").assertDoesNotExist()
    }
}
