package raven.compose.lottie

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.animation.core.RavenAnimation
import raven.compose.foundation.layout.size
import raven.compose.lottie.LottieCompositionTest.Companion.Square
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LottieAnimationTest {
    private var renderer: LottieRenderer? = null

    init {
        lottieRendererMade = { renderer = it }
    }

    @AfterTest
    fun forgetRenderers() {
        lottieRendererMade = null
    }

    /** The pixel at ([x], [y]) of the square's own units (100 by 80), scaled to the image. */
    private fun pixel(x: Float, y: Float): IntArray {
        val r = assertNotNull(renderer)
        val scale = r.width / 100f
        val px = (x * scale).roundToInt().coerceIn(0, r.width - 1)
        val py = (y * scale).roundToInt().coerceIn(0, r.height - 1)
        val i = (py * r.width + px) * 4
        return IntArray(4) { r.pixels[i + it].toInt() and 0xFF }
    }

    private fun isRed(p: IntArray) = p[0] > 200 && p[1] < 60 && p[2] < 60 && p[3] > 200

    private fun isClear(p: IntArray) = p[3] < 40

    /** Shows the square at [progress] in [width] by [height] dp, once loaded. */
    private fun RavenTestScope.showSquare(progress: () -> Float, width: () -> Dp = { 100.dp }, height: () -> Dp = { 80.dp }) {
        var result: LottieCompositionResult? = null
        setContent {
            val loaded = rememberLottieComposition(LottieCompositionSpec.JsonString(Square)).also { result = it }
            LottieAnimation(loaded.value, progress, Modifier.size(width(), height()))
        }
        awaitLoad { result }
        waitForIdle()
    }

    @Test
    fun nothingIsDrawnBeforeTheCompositionLoads() = runRavenTest {
        setContent { LottieAnimation(null, { 0f }, Modifier.size(100.dp, 80.dp)) }
        val r = assertNotNull(renderer)
        assertEquals(1, r.width)
        assertTrue(r.pixels.all { it == 0.toByte() })
    }

    @Test
    fun thePixelsFollowTheProgress() = runRavenTest {
        var progress by mutableFloatStateOf(0f)
        showSquare({ progress })
        val r = assertNotNull(renderer)
        assertTrue(r.width >= 100 && r.height >= 80, "at the viewport's pixel size: ${r.width} x ${r.height}")
        assertTrue(isRed(pixel(50f, 40f)), "the middle: ${pixel(50f, 40f).toList()}")
        assertTrue(isRed(pixel(67f, 57f)), "a corner of the square, upright: ${pixel(67f, 57f).toList()}")
        assertTrue(isClear(pixel(5f, 5f)), "around it: ${pixel(5f, 5f).toList()}")
        // A quarter of a turn's half: turned 45 degrees, the corner is outside the diamond.
        progress = 7.5f / 60f
        waitForIdle()
        assertTrue(isRed(pixel(50f, 40f)))
        assertTrue(isClear(pixel(67f, 57f)), "turned: ${pixel(67f, 57f).toList()}")
        assertTrue(isRed(pixel(50f, 40f + 26f)), "a point of the diamond: ${pixel(50f, 66f).toList()}")
    }

    @Test
    fun noRenderWhileTheFrameHoldsAndAResizeRendersAtTheNewSize() = runRavenTest {
        var progress by mutableFloatStateOf(0.25f)
        var width by mutableStateOf(100.dp)
        var height by mutableStateOf(80.dp)
        showSquare({ progress }, { width }, { height })
        val r = assertNotNull(renderer)
        val renders = r.renders
        val small = r.width
        mainClock.advanceTimeBy(200)
        waitForIdle()
        assertEquals(renders, r.renders, "the same frame: not drawn again")
        progress = 0.5f
        waitForIdle()
        assertEquals(renders + 1, r.renders)
        width = 200.dp
        height = 160.dp
        waitForIdle()
        assertEquals(renders + 2, r.renders)
        assertEquals(small * 2, r.width, "rendered at the new pixel size")
        assertTrue(isRed(pixel(50f, 40f)))
    }

    /** Plays the square with [play], once loaded, giving its progress. */
    private fun RavenTestScope.play(play: @androidx.compose.runtime.Composable (LottieComposition?) -> Float): () -> Float {
        var result: LottieCompositionResult? = null
        var progress = 0f
        setContent {
            val loaded = rememberLottieComposition(LottieCompositionSpec.JsonString(Square)).also { result = it }
            progress = play(loaded.value)
        }
        awaitLoad { result }
        waitForIdle()
        return { progress }
    }

    // (the player starts on the frame after it is composed: a frame or two behind the clock)
    private fun assertNear(expected: Float, actual: Float, message: String = "") =
        assertEquals(expected, actual, 0.04f, message)

    @Test
    fun itPlaysOnceThenStops() = runRavenTest {
        val progress = play { animateLottieCompositionAsState(it).value }
        mainClock.advanceTimeBy(1000)
        assertNear(0.5f, progress(), "half of 2 seconds")
        mainClock.advanceTimeBy(1500)
        assertEquals(1f, progress())
    }

    @Test
    fun itIteratesThenStopsOrForever() = runRavenTest {
        var forever by mutableStateOf(false)
        val progress = play { animateLottieCompositionAsState(it, iterations = if (forever) LottieConstants.IterateForever else 2).value }
        mainClock.advanceTimeBy(3000)
        assertNear(0.5f, progress(), "half way through the second")
        mainClock.advanceTimeBy(2000)
        assertEquals(1f, progress(), "two, then stopped")
        forever = true
        waitForIdle()
        mainClock.advanceTimeBy(5000)
        assertEquals(1f, progress(), "ended: a change of iterations doesn't play it again")
    }

    @Test
    fun forever() = runRavenTest {
        val progress = play { animateLottieCompositionAsState(it, iterations = LottieConstants.IterateForever).value }
        mainClock.advanceTimeBy(9000)
        assertNear(0.5f, progress(), "four and a half turns")
    }

    @Test
    fun pausedItHoldsAndResumesOrRestarts() = runRavenTest {
        var playing by mutableStateOf(true)
        var restart by mutableStateOf(false)
        val progress = play { animateLottieCompositionAsState(it, isPlaying = playing, restartOnPlay = restart).value }
        mainClock.advanceTimeBy(1000)
        val paused = progress()
        playing = false
        waitForIdle()
        mainClock.advanceTimeBy(1000)
        assertNear(paused, progress(), "held while paused")
        playing = true
        waitForIdle()
        mainClock.advanceTimeBy(500)
        assertNear(0.75f, progress(), "resumed from where it was")
        restart = true
        playing = false
        waitForIdle()
        playing = true
        waitForIdle()
        mainClock.advanceTimeBy(500)
        assertNear(0.25f, progress(), "restarted")
    }

    @Test
    fun speedAndBackwards() = runRavenTest {
        var speed by mutableStateOf(2f)
        val progress = play { animateLottieCompositionAsState(it, speed = speed).value }
        mainClock.advanceTimeBy(500)
        assertNear(0.5f, progress(), "twice as fast")
        mainClock.advanceTimeBy(1000)
        assertEquals(1f, progress())
    }

    @Test
    fun aNegativeSpeedPlaysBackwards() = runRavenTest {
        val progress = play { animateLottieCompositionAsState(it, speed = -1f).value }
        assertEquals(1f, progress(), "from the end")
        mainClock.advanceTimeBy(1000)
        assertNear(0.5f, progress())
        mainClock.advanceTimeBy(1500)
        assertEquals(0f, progress())
    }

    @Test
    fun itObeysRavensAnimationSettings() = runRavenTest {
        var shown by mutableStateOf(true)
        val progress = play { if (shown) animateLottieCompositionAsState(it, iterations = 3).value else 0f }
        // (set once the host runs: starting, it takes Raven's)
        RavenAnimation.speed = 0.5f
        try {
            mainClock.advanceTimeBy(1000)
            assertNear(0.25f, progress(), "at half speed")
        } finally {
            RavenAnimation.speed = 1f
        }
        RavenAnimation.enabled = false
        try {
            mainClock.advanceTimeBy(50)
            assertEquals(1f, progress(), "reduced motion: the last frame at once")
        } finally {
            RavenAnimation.enabled = true
        }
    }
}
