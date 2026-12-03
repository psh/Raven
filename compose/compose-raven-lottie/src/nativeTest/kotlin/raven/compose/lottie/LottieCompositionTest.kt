package raven.compose.lottie

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import platform.posix.usleep
import raven.compose.ui.geometry.Size
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.test.fail

class LottieCompositionTest {
    /** Draws frames until [result] has loaded or failed: the parse runs on another thread. */
    private fun RavenTestScope.awaitLoad(result: () -> LottieCompositionResult?) {
        repeat(400) {
            if (result()?.isComplete == true) return
            usleep(5_000u)
            waitForIdle()
        }
        fail("the composition neither loaded nor failed")
    }

    @Test
    fun aCompositionLoadsAndReportsItsFramesRateAndSize() = runRavenTest {
        var result: LottieCompositionResult? = null
        setContent { result = rememberLottieComposition(LottieCompositionSpec.JsonString(Square)) }
        awaitLoad { result }
        val loaded = result!!
        assertTrue(loaded.isComplete && !loaded.isLoading && !loaded.isFailure)
        assertNull(loaded.error)
        val composition = assertNotNull(loaded.value)
        assertEquals(60f, composition.durationFrames)
        assertEquals(30f, composition.frameRate, 0.01f)
        assertEquals(2000f, composition.duration, 0.5f)
        assertEquals(Size(100f, 80f), composition.size)
        assertEquals(1, Thorvg.live.value)
    }

    @Test
    fun theSameSpecGivesTheSameCompositionAndAnotherOneIsLoaded() = runRavenTest {
        var json by mutableStateOf(Square)
        var result: LottieCompositionResult? = null
        setContent { result = rememberLottieComposition(LottieCompositionSpec.JsonString(json)) }
        awaitLoad { result }
        val first = result!!.value
        json = Square
        waitForIdle()
        assertSame(first, result!!.value, "an equal spec: remembered")
        json = Square.replace("\"op\":60", "\"op\":90")
        waitForIdle()
        awaitLoad { result }
        assertEquals(90f, result!!.value?.durationFrames)
        assertEquals(1, Thorvg.live.value, "the first one freed")
    }

    @Test
    fun jsonThatIsntLottieFails() = runRavenTest {
        var result: LottieCompositionResult? = null
        setContent { result = rememberLottieComposition(LottieCompositionSpec.JsonString("{\"name\":\"not an animation\"}")) }
        awaitLoad { result }
        val failed = result!!
        assertTrue(failed.isFailure && failed.isComplete && !failed.isLoading)
        assertNull(failed.value)
        assertIs<LottieException>(failed.error)
        assertEquals(0, Thorvg.live.value)
    }

    @Test
    fun aFileThatCantBeReadFails() = runRavenTest {
        var result: LottieCompositionResult? = null
        setContent { result = rememberLottieComposition(LottieCompositionSpec.File("/nonexistent/animation.json")) }
        awaitLoad { result }
        assertTrue("cannot read" in (result!!.error?.message ?: ""), result!!.error.toString())
    }

    @Test
    fun nothingLeaksAfterTheHostEnds() {
        runRavenTest {
            var shown by mutableStateOf(true)
            var result: LottieCompositionResult? = null
            setContent { if (shown) result = rememberLottieComposition(LottieCompositionSpec.JsonString(Square)) }
            awaitLoad { result }
            assertEquals(1, Thorvg.live.value)
            shown = false
            waitForIdle()
            assertEquals(0, Thorvg.live.value, "freed on leaving the composition")
            shown = true
            waitForIdle()
            awaitLoad { result }
            assertEquals(1, Thorvg.live.value)
        }
        assertEquals(0, Thorvg.live.value, "freed when the host ended")
    }

    internal companion object {
        /** A red square turning once in 2 seconds: 60 frames at 30 a second, 100 by 80. */
        const val Square: String = """{"v":"5.7.0","fr":30,"ip":0,"op":60,"w":100,"h":80,"nm":"square","ddd":0,"assets":[],
"layers":[{"ddd":0,"ind":1,"ty":4,"nm":"square","sr":1,"ip":0,"op":60,"st":0,"bm":0,
"ks":{"o":{"a":0,"k":100},"r":{"a":1,"k":[{"t":0,"s":[0],"i":{"x":[0.5],"y":[0.5]},"o":{"x":[0.5],"y":[0.5]}},{"t":60,"s":[360]}]},
"p":{"a":0,"k":[50,40,0]},"a":{"a":0,"k":[0,0,0]},"s":{"a":0,"k":[100,100,100]}},
"shapes":[{"ty":"rc","nm":"box","d":1,"p":{"a":0,"k":[0,0]},"s":{"a":0,"k":[40,40]},"r":{"a":0,"k":0}},
{"ty":"fl","nm":"fill","c":{"a":0,"k":[1,0,0,1]},"o":{"a":0,"k":100},"r":1}]}]}"""
    }
}
