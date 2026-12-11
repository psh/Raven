package raven.compose.animation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.RepeatMode
import raven.compose.animation.core.animateFloat
import raven.compose.animation.core.animateIntAsState
import raven.compose.animation.core.infiniteRepeatable
import raven.compose.animation.core.rememberInfiniteTransition
import raven.compose.animation.core.tween
import raven.compose.ui.graphics.Color
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** An infinite transition on the frame clock, and the whole-number animations. */
class InfiniteTransitionTest {
    @Test
    fun anInfiniteTransitionRepeatsAndStopsWhenItLeaves() = runRavenTest {
        var shown by mutableStateOf(true)
        var float = 0f
        var color = Color.Unspecified
        setContent {
            if (shown) {
                val transition = rememberInfiniteTransition()
                float = transition.animateFloat(0f, 100f, infiniteRepeatable(tween(200, easing = LinearEasing), RepeatMode.Reverse)).value
                color = transition.animateColor(Color.Black, Color.White, infiniteRepeatable(tween(200, easing = LinearEasing))).value
            }
        }
        mainClock.autoAdvance = false
        mainClock.advanceTimeBy(100)
        assertTrue(float in 30f..70f, "half-way there: $float")
        assertTrue(color.red in 0.3f..0.7f, "the colour too: $color")
        mainClock.advanceTimeBy(200)
        assertTrue(float in 30f..70f, "half-way back: $float")
        mainClock.autoAdvance = true
        waitForIdle()
        shown = false
        waitForIdle()
    }

    @Test
    fun animateIntAsStateMovesInWholeNumbers() = runRavenTest {
        var target by mutableStateOf(0)
        var value = -1
        setContent { value = animateIntAsState(target, tween(100, easing = LinearEasing)).value }
        assertEquals(0, value)
        mainClock.autoAdvance = false
        target = 10
        waitForIdle()
        mainClock.advanceTimeBy(50)
        // A frame passes before the animation takes its first step, as with animateFloatAsState.
        assertTrue(value in 1..6, "part-way: $value")
        mainClock.advanceTimeBy(100)
        assertEquals(10, value)
    }
}
