package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_STRETCH_COVER
import raven.cinterop.R_TRUE
import raven.cinterop.Rmedia_player_get_loop
import raven.cinterop.Rmedia_player_get_rate
import raven.cinterop.Rmedia_player_get_volume
import raven.cinterop.Rmedia_player_is_muted
import raven.cinterop.Rtest_set_fake_media
import raven.cinterop.Rvideo_view_get_autoplay
import raven.cinterop.Rvideo_view_get_controls
import raven.cinterop.Rvideo_view_get_player
import raven.cinterop.Rvideo_view_get_stretch
import raven.cinterop.Rvideo_view_is_fullscreen
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Modifier
import raven.compose.ui.layout.ContentScale
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** MediaPlayer, VideoView and Sounds over Raven's fake media: a 2 s clip of 160 x 120 at 30 pictures a second. */
class MediaTest {
    /**
     * A test over the fake media: Raven starts with an empty window, the fake media is switched on,
     * then [content] is composed (its players are the fake's), and switched off after.
     */
    private fun fakeMedia(content: @Composable () -> Unit, block: RavenTestScope.() -> Unit) = runRavenTest {
        var ready by mutableStateOf(false)
        setContent { if (ready) content() }
        Rtest_set_fake_media(2.0, 160, 120, 30.0)
        try {
            ready = true
            waitForIdle()
            block()
        } finally {
            Rtest_set_fake_media(0.0, 0, 0, 0.0)
        }
    }

    private fun near(expected: Double, actual: Double, what: String) = assertTrue(abs(expected - actual) < 0.05, "$what: expected $expected, was $actual")

    private fun RavenTestScope.frames(milliseconds: Long) {
        mainClock.advanceTimeBy(milliseconds)
        waitForIdle()
    }

    @Test
    fun aPlayerFollowsWhatItPlays() {
        lateinit var player: MediaPlayer
        fakeMedia({ player = rememberMediaPlayer() }) {
            assertTrue(MediaPlayer.isSupported)
            assertEquals("fake", MediaPlayer.backendName)
            assertEquals(MediaState.Empty, player.state)

            assertTrue(player.open("movie.mp4"))
            assertEquals("movie.mp4", player.source)
            assertEquals(MediaState.Loading, player.state)
            frames(50)
            assertEquals(MediaState.Paused, player.state)
            near(2.0, player.duration, "duration")
            assertEquals(IntSize(160, 120), player.videoSize)
            assertTrue(player.hasAudio)
            assertNull(player.error)

            player.play()
            assertEquals(MediaState.Playing, player.state)
            frames(500)
            assertTrue(player.position in 0.25..0.6, "the position follows: ${player.position}")
            player.pause()
            player.seek(1.5)
            near(1.5, player.position, "seek")
            assertEquals(MediaState.Paused, player.state)
            player.play()
            frames(1000)
            assertEquals(MediaState.Ended, player.state)
            near(2.0, player.position, "at its end")
            player.stop()
            near(0.0, player.position, "stopped: back to the start")
            player.close()
            assertEquals(MediaState.Empty, player.state)
        }
    }

    @Test
    fun whatIsSetGoesToThePlayer() {
        val state = VideoViewState()
        fakeMedia({ VideoView("clip.mp4", Modifier.testTag("video").fillMaxSize(), state = state) }) {
            val player = state.player
            player.volume = 0.5f
            player.muted = true
            player.loop = true
            player.rate = 10f
            val raven = Rvideo_view_get_player(onNodeWithTag("video").fetchWidget())
            assertEquals(0.5f, Rmedia_player_get_volume(raven))
            assertEquals(R_TRUE, Rmedia_player_is_muted(raven))
            assertEquals(R_TRUE, Rmedia_player_get_loop(raven))
            assertEquals(4f, Rmedia_player_get_rate(raven), "within 0.25 to 4")
            assertEquals(4f, player.rate)

            frames(50)
            player.play()
            frames(2500)
            assertEquals(MediaState.Playing, player.state, "looping, it never ends")
        }
    }

    @Test
    fun aVideoViewOpensItsSourceAndShowsItsControls() {
        val state = VideoViewState()
        var source by mutableStateOf<String?>("clip.mp4")
        var autoplay by mutableStateOf(false)
        fakeMedia({
            VideoView(source, Modifier.testTag("video").fillMaxSize(), state = state, autoplay = autoplay, contentScale = ContentScale.Crop)
        }) {
            val view = onNodeWithTag("video").fetchWidget()
            frames(50)
            assertEquals(MediaState.Paused, state.player.state)
            assertEquals("clip.mp4", state.player.source)
            assertEquals(R_TRUE, Rvideo_view_get_controls(view))
            assertEquals(R_STRETCH_COVER, Rvideo_view_get_stretch(view))
            assertTrue(state.controlsVisible, "shown while it doesn't play")

            autoplay = true
            source = "other.mp4"
            frames(100)
            assertEquals(R_TRUE, Rvideo_view_get_autoplay(view))
            assertEquals("other.mp4", state.player.source)
            assertEquals(MediaState.Playing, state.player.state, "autoplay")

            source = null
            frames(50)
            assertEquals(MediaState.Empty, state.player.state)
        }
    }

    @Test
    fun fullScreenIsTheApps() {
        var fullscreen by mutableStateOf(false)
        fakeMedia({
            VideoView("clip.mp4", Modifier.testTag("video").fillMaxSize(), fullscreen = fullscreen, onFullscreenChange = { fullscreen = it })
        }) {
            val view = onNodeWithTag("video").fetchWidget()
            assertEquals(R_FALSE, Rvideo_view_is_fullscreen(view))
            fullscreen = true
            waitForIdle()
            assertEquals(R_TRUE, Rvideo_view_is_fullscreen(view))
            assertTrue(fullscreen, "the app's own change isn't reported back")
        }
    }

    @Test
    fun soundsPlayOnceAndStop() {
        fakeMedia({}) {
            val chime = Sounds.play("chime.wav", 0.8f)
            assertNotNull(chime)
            assertTrue(chime.isPlaying)
            chime.stop()
            assertFalse(chime.isPlaying)
            val click = Sounds.play("click.wav")
            assertNotNull(click)
            Sounds.stopAll()
            frames(50)
            assertFalse(click.isPlaying)
        }
    }
}
