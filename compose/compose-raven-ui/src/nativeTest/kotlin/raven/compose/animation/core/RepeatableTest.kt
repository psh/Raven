package raven.compose.animation.core

import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Repeated and infinite animations, and the fills beside them (Animation: infinite transitions and fills). */
class RepeatableTest {
    private val linear100 = tween<Float>(100, easing = LinearEasing)

    /** The value of a 0-to-1 run of [spec] at [millis], and whether it has ended there. */
    private fun at(spec: AnimationSpec<Float>, millis: Long): Pair<Float, Boolean> {
        val value = FloatArray(1)
        val ended = VectorAnimation(spec, floatArrayOf(0f), floatArrayOf(1f), floatArrayOf(0f), floatArrayOf(0.01f))
            .at(millis * 1_000_000, value, FloatArray(1))
        return value[0] to ended
    }

    private fun assertNear(expected: Float, actual: Float, message: String) = assertTrue(abs(expected - actual) < 0.001f, "$message: expected $expected, got $actual")

    @Test
    fun restartPlaysAgainFromTheStart() {
        val spec = infiniteRepeatable(linear100, RepeatMode.Restart)
        assertNear(0.5f, at(spec, 50).first, "first play")
        assertNear(0.5f, at(spec, 150).first, "second play, from the start again")
        assertFalse(at(spec, 10_000).second, "never ends")
    }

    @Test
    fun reverseGoesBackTheWayItCame() {
        val spec = infiniteRepeatable(linear100, RepeatMode.Reverse)
        assertNear(0.25f, at(spec, 25).first, "forwards")
        assertNear(0.75f, at(spec, 125).first, "backwards")
        assertNear(0.25f, at(spec, 225).first, "forwards again")
    }

    @Test
    fun aStartOffsetDelaysOrFastForwards() {
        assertNear(0f, at(infiniteRepeatable(linear100, initialStartOffset = StartOffset(50)), 25).first, "still waiting")
        assertNear(0.5f, at(infiniteRepeatable(linear100, initialStartOffset = StartOffset(50, StartOffsetType.FastForward)), 0).first, "half-way in already")
    }

    @Test
    fun aFiniteRepeatEndsWhereItsLastPlayEnds() {
        val (value, ended) = at(repeatable(3, linear100), 350)
        assertTrue(ended)
        assertEquals(1f, value)
        assertEquals(0f to true, at(repeatable(2, linear100, RepeatMode.Reverse), 250), "an even number of reverse plays ends at the start")
        assertNear(0.5f, at(repeatable(3, linear100), 150).first, "mid-way through the second")
    }

    @Test
    fun theNamedEasingsRunFromZeroToOne() {
        val easings = listOf(
            Ease, EaseIn, EaseOut, EaseInOut, EaseInSine, EaseOutSine, EaseInOutSine, EaseInQuad, EaseOutQuad, EaseInOutQuad,
            EaseInCubic, EaseOutCubic, EaseInOutCubic, EaseInQuart, EaseOutQuart, EaseInOutQuart, EaseInQuint, EaseOutQuint,
            EaseInOutQuint, EaseInExpo, EaseOutExpo, EaseInOutExpo, EaseInCirc, EaseOutCirc, EaseInOutCirc, EaseInBack,
            EaseOutBack, EaseInOutBack, EaseInElastic, EaseOutElastic, EaseInOutElastic, EaseInBounce, EaseOutBounce, EaseInOutBounce,
        )
        easings.forEachIndexed { i, easing ->
            assertNear(0f, easing.transform(0f), "easing $i at 0")
            assertNear(1f, easing.transform(1f), "easing $i at 1")
        }
        assertTrue(EaseInBack.transform(0.2f) < 0f, "back dips below the start")
        assertTrue(EaseOutBack.transform(0.8f) > 1f, "and overshoots the end")
        assertNear(0.75f, EaseOutBounce.transform(1.5f / 2.75f), "a bounce lands at its second step")
    }

    @Test
    fun constantsAndThresholdsAreCompose() {
        assertEquals(300, AnimationConstants.DefaultDurationMillis)
        assertEquals(0.1.dp, Dp.VisibilityThreshold)
        assertEquals(1, Int.VisibilityThreshold)
    }
}
