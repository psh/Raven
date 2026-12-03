@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.sample.lottie

import platform.posix.usleep
import raven.cinterop.Rwidget_focus
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class LottieSampleTest {
    /** Shows the sample and waits until the animation, read and parsed elsewhere, plays. */
    private fun RavenTestScope.showPlaying() {
        setContent { LottieSample() }
        repeat(400) {
            val before = SampleProgress.value
            mainClock.advanceTimeBy(50)
            if (SampleProgress.value != before) return
            usleep(5_000u)
        }
        fail("the animation never played")
    }

    /** How far the progress went on, round the loop. */
    private fun moved(from: Float, to: Float): Float = (to - from + 1f) % 1f

    @Test
    fun itPlaysPausesAndResumesWhereItWas() = runRavenTest {
        showPlaying()
        onNodeWithTag("play label").assertTextEquals("Pause")
        var from = SampleProgress.value
        mainClock.advanceTimeBy(500)
        assertEquals(0.25f, moved(from, SampleProgress.value), 0.04f, "a quarter of its 2 seconds")
        onNodeWithTag("play").performClick()
        waitForIdle()
        onNodeWithTag("play label").assertTextEquals("Play")
        from = SampleProgress.value
        mainClock.advanceTimeBy(500)
        assertEquals(from, SampleProgress.value, "paused")
        onNodeWithTag("play").performClick()
        waitForIdle()
        mainClock.advanceTimeBy(500)
        assertEquals(0.25f, moved(from, SampleProgress.value), 0.04f, "resumed from where it was")
    }

    @Test
    fun theSliderChangesTheSpeed() = runRavenTest {
        showPlaying()
        // The slider moves with the keyboard: End, its fastest.
        Rwidget_focus(onNodeWithTag("speed").fetchWidget())
        pressKey(Key.MoveEnd)
        waitForIdle()
        onNodeWithTag("speed label").assertTextEquals("3.0x")
        val from = SampleProgress.value
        mainClock.advanceTimeBy(200)
        assertEquals(0.3f, moved(from, SampleProgress.value), 0.06f, "three times as fast")
    }

    @Test
    fun itLoops() = runRavenTest {
        showPlaying()
        mainClock.advanceTimeBy(5000)
        assertTrue(SampleProgress.value in 0f..1f)
        assertEquals("1.5x", speedText(1.5f))
    }
}
