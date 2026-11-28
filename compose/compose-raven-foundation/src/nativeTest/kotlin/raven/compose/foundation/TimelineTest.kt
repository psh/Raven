package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TIMELINE_CLIP
import raven.cinterop.R_TIMELINE_KEY
import raven.cinterop.R_TIMELINE_MARKER
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rtimeline_get_duration
import raven.cinterop.Rtimeline_get_frame_rate
import raven.cinterop.Rtimeline_get_item
import raven.cinterop.Rtimeline_get_item_count
import raven.cinterop.Rtimeline_get_item_label
import raven.cinterop.Rtimeline_get_item_length
import raven.cinterop.Rtimeline_get_item_start
import raven.cinterop.Rtimeline_get_item_track
import raven.cinterop.Rtimeline_get_item_type
import raven.cinterop.Rtimeline_get_track
import raven.cinterop.Rtimeline_get_track_count
import raven.cinterop.Rtimeline_get_track_name
import raven.cinterop.Rtimeline_is_selected
import raven.cinterop.Rtimeline_is_track_muted
import raven.cinterop.Rtimeline_set_time
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Timeline over Raven's timeline, its edits controlled, and TimelineState. */
class TimelineTest {
    private fun RavenTestScope.timeline(): Rid = onNodeWithTag("timeline").fetchWidget()

    private fun trackNames(timeline: Rid) = List(Rtimeline_get_track_count(timeline)) { Rtimeline_get_track_name(timeline, Rtimeline_get_track(timeline, it)).toRavenString() }

    private fun items(timeline: Rid) = List(Rtimeline_get_item_count(timeline)) { Rtimeline_get_item(timeline, it) }

    private fun item(timeline: Rid, label: String) = items(timeline).first { Rtimeline_get_item_label(timeline, it).toRavenString() == label }

    private fun trackIndex(timeline: Rid, item: Int) = (0 until Rtimeline_get_track_count(timeline)).first { Rtimeline_get_track(timeline, it) == Rtimeline_get_item_track(timeline, item) }

    // The layout the tests give it: a 100 dp header, a 30 dp ruler, 40 dp tracks, 0..10 s over 700 dp.
    private fun x(seconds: Double) = 100f + (seconds / 10.0 * 700.0).toFloat()

    private fun y(track: Int) = 30f + 40f * track + 20f

    private fun RavenTestScope.press(timeline: Rid, x: Float, y: Float, toX: Float = x, toY: Float = y, times: Int = 1) {
        val rect = widgetRect(timeline)
        val window = Rwidget_get_window(timeline)
        Rwindow_inject_mouse_move(window, rect.x + x, rect.y + y)
        repeat(times) {
            Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
            for (step in 1..4) Rwindow_inject_mouse_move(window, rect.x + x + (toX - x) * step / 4f, rect.y + y + (toY - y) * step / 4f)
            Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        }
        waitForIdle()
    }

    private val camera = TimelineTrack(
        "camera", "Camera",
        items = listOf(TimelineItem.Clip("wide", 1.0, 2.0, "Wide shot"), TimelineItem.Clip("close", 5.0, 2.0, "Close up")),
    )
    private val opacity = TimelineTrack("opacity", "Opacity", items = listOf(TimelineItem.Key("k1", 4.0)))

    @Test
    fun tracksItemsAndMarkersAreDiffedByKey() = runRavenTest {
        var tracks by mutableStateOf(listOf(camera, opacity))
        var markers by mutableStateOf(listOf(TimelineMarker("drop", 6.0, "Drop")))
        setContent { Timeline(tracks, Modifier.size(800.dp, 400.dp).testTag("timeline"), markers = markers, duration = 10.0, frameRate = 0.0) }
        val timeline = timeline()
        assertEquals(10.0, Rtimeline_get_duration(timeline))
        assertEquals(0.0, Rtimeline_get_frame_rate(timeline))
        assertEquals(listOf("Camera", "Opacity"), trackNames(timeline))
        assertEquals(4, Rtimeline_get_item_count(timeline))
        val wide = item(timeline, "Wide shot")
        val drop = item(timeline, "Drop")
        assertEquals(R_TIMELINE_MARKER, Rtimeline_get_item_type(timeline, drop))
        assertEquals(R_TIMELINE_KEY, Rtimeline_get_item_type(timeline, items(timeline).first { Rtimeline_get_item_start(timeline, it) == 4.0 }))

        // The wide shot moved to the other track in place; a marker moved; the close up gone.
        tracks = listOf(
            camera.copy(items = emptyList(), muted = true),
            opacity.copy(items = opacity.items + TimelineItem.Clip("wide", 2.0, 1.5, "Wide")),
        )
        markers = listOf(TimelineMarker("drop", 7.0, "Drop"))
        waitForIdle()
        assertEquals(3, Rtimeline_get_item_count(timeline))
        val moved = item(timeline, "Wide")
        assertEquals(wide, moved, "the same Raven item")
        assertEquals(1, trackIndex(timeline, moved))
        assertEquals(2.0, Rtimeline_get_item_start(timeline, moved))
        assertEquals(1.5, Rtimeline_get_item_length(timeline, moved))
        assertEquals(7.0, Rtimeline_get_item_start(timeline, drop))
        assertEquals(R_TRUE, Rtimeline_is_track_muted(timeline, Rtimeline_get_track(timeline, 0)))

        // Tracks reordered: made again from the first out of place, with their items.
        tracks = listOf(tracks[1], tracks[0])
        waitForIdle()
        assertEquals(listOf("Opacity", "Camera"), trackNames(timeline))
        assertEquals(3, Rtimeline_get_item_count(timeline))
        assertEquals(0, trackIndex(timeline, item(timeline, "Wide")))
    }

    @Test
    fun aMoveIsReportedOnceOnReleaseAndRefusedReverts() = runRavenTest {
        var tracks by mutableStateOf(listOf(camera, opacity))
        var take = true
        val changes = mutableListOf<List<Any?>>()
        setContent {
            Timeline(
                tracks, Modifier.size(800.dp, 400.dp).testTag("timeline"), duration = 10.0, frameRate = 0.0, snapping = false,
                headerWidth = 100.dp, rulerHeight = 30.dp, trackHeight = 40.dp,
                onItemChange = { key, track, start, length ->
                    changes += listOf(key, track, start, length)
                    if (take) {
                        tracks = tracks.map { t ->
                            val item = (tracks.flatMap { it.items }.single { it.key == key } as TimelineItem.Clip).copy(start = start, length = length)
                            t.copy(items = t.items.filter { it.key != key } + if (t.key == track) listOf(item) else emptyList())
                        }
                    }
                },
            )
        }
        val timeline = timeline()
        frame()
        val wide = item(timeline, "Wide shot")
        press(timeline, x(2.0), y(0), toX = x(4.0))
        assertEquals(1, changes.size, "once for the gesture: $changes")
        val (key, track, start, length) = changes.single()
        assertEquals("wide", key)
        assertEquals("camera", track)
        assertTrue(abs(start as Double - 3.0) < 0.05, "moved by about 2 s: $start")
        assertEquals(2.0, length)
        assertEquals(start, Rtimeline_get_item_start(timeline, wide))

        // Down to the other track.
        press(timeline, x(4.0), y(0), toY = y(1))
        assertEquals("opacity", changes.last()[1])
        assertEquals(1, trackIndex(timeline, wide))

        take = false
        val kept = Rtimeline_get_item_start(timeline, wide)
        press(timeline, x(kept + 1.0), y(1), toX = x(kept + 3.0))
        assertEquals(3, changes.size)
        assertEquals(kept, Rtimeline_get_item_start(timeline, wide), "refused, it goes back")
    }

    @Test
    fun deletingAndSelectingAreTheApps() = runRavenTest {
        var tracks by mutableStateOf(listOf(camera))
        var selection by mutableStateOf(emptySet<Any>())
        var listen by mutableStateOf(false)
        var take = false
        val deleted = mutableListOf<Any>()
        val activated = mutableListOf<Any>()
        setContent {
            Timeline(
                tracks, Modifier.size(800.dp, 400.dp).testTag("timeline"), duration = 10.0, frameRate = 0.0,
                headerWidth = 100.dp, rulerHeight = 30.dp, trackHeight = 40.dp,
                selection = selection, onSelectionChange = { selection = it },
                onItemDelete = if (listen) { key -> deleted += key; if (take) tracks = listOf(camera.copy(items = camera.items.filter { it.key != key })) } else null,
                onItemActivate = { activated += it },
            )
        }
        val timeline = timeline()
        frame()
        press(timeline, x(6.0), y(0))
        assertEquals(setOf<Any>("close"), selection)
        assertEquals(R_TRUE, Rtimeline_is_selected(timeline, item(timeline, "Close up")))
        selection = setOf("wide")
        waitForIdle()
        assertEquals(R_FALSE, Rtimeline_is_selected(timeline, item(timeline, "Close up")), "the app's selection")

        Rwidget_focus(timeline)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(2, Rtimeline_get_item_count(timeline), "without onItemDelete, Delete does nothing")

        listen = true
        waitForIdle()
        Rwidget_focus(timeline)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(listOf<Any>("wide"), deleted)
        assertEquals(2, Rtimeline_get_item_count(timeline), "refused, it is made again")

        take = true
        selection = setOf("wide")
        waitForIdle()
        Rwidget_focus(timeline)
        pressKey(Key.Delete)
        waitForIdle()
        assertEquals(1, Rtimeline_get_item_count(timeline))
        assertEquals(R_TIMELINE_CLIP, Rtimeline_get_item_type(timeline, item(timeline, "Close up")))

        press(timeline, x(6.0), y(0), times = 2)
        // (with the clicks before, Raven may count a triple click, which activates too)
        assertTrue(activated.isNotEmpty() && activated.all { it == "close" }, "activated: $activated")
    }

    @Test
    fun theStateHoldsThePlayhead() = runRavenTest {
        val state = TimelineState(time = 2.0)
        state.setView(1.0, 5.0)
        setContent { Timeline(listOf(camera), Modifier.size(800.dp, 400.dp).testTag("timeline"), state = state, duration = 10.0) }
        val timeline = timeline()
        frame()
        assertEquals(2.0, state.time)
        assertEquals(1.0..5.0, state.view(), "asked for before it was shown")
        state.seek(4.5)
        assertEquals(4.5, state.time)
        // Moved elsewhere (scrubbed): read once a frame.
        Rtimeline_set_time(timeline, 3.0)
        frame()
        assertEquals(3.0, state.time)
        state.loop = true
        state.play()
        assertTrue(state.isPlaying)
        state.pause()
        assertTrue(!state.isPlaying)
        state.seek(20.0)
        assertEquals(10.0, state.time, "within the sequence")
    }
}
