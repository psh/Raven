@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.cinterop.Rtimeline_set_track_style
import raven.cinterop.Rtimeline_set_item_style
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.RVisualPreset
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_PRESET_AUTO
import raven.cinterop.R_PRESET_BLENDER
import raven.cinterop.R_PRESET_BLUEPRINT
import raven.cinterop.R_PRESET_MODERN
import raven.cinterop.R_PRESET_NEON
import raven.cinterop.R_TIMELINE_CLIP
import raven.cinterop.R_TIMELINE_KEY
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_TIMELINE
import raven.cinterop.Rid
import raven.cinterop.Rtimeline_add_clip
import raven.cinterop.Rtimeline_add_key
import raven.cinterop.Rtimeline_add_marker
import raven.cinterop.Rtimeline_add_track
import raven.cinterop.Rtimeline_clear_selection
import raven.cinterop.Rtimeline_get_item
import raven.cinterop.Rtimeline_get_item_count
import raven.cinterop.Rtimeline_get_item_length
import raven.cinterop.Rtimeline_get_item_start
import raven.cinterop.Rtimeline_get_item_track
import raven.cinterop.Rtimeline_get_selected
import raven.cinterop.Rtimeline_get_selection_count
import raven.cinterop.Rtimeline_get_time
import raven.cinterop.Rtimeline_get_view
import raven.cinterop.Rtimeline_is_playing
import raven.cinterop.Rtimeline_remove_item
import raven.cinterop.Rtimeline_remove_track
import raven.cinterop.Rtimeline_select
import raven.cinterop.Rtimeline_set_default_track_height
import raven.cinterop.Rtimeline_set_duration
import raven.cinterop.Rtimeline_set_frame_rate
import raven.cinterop.Rtimeline_set_header_width
import raven.cinterop.Rtimeline_set_item
import raven.cinterop.Rtimeline_set_item_color
import raven.cinterop.Rtimeline_set_item_label
import raven.cinterop.Rtimeline_set_loop
import raven.cinterop.Rtimeline_set_playing
import raven.cinterop.Rtimeline_set_preset
import raven.cinterop.Rtimeline_set_ruler_height
import raven.cinterop.Rtimeline_set_snapping
import raven.cinterop.Rtimeline_set_time
import raven.cinterop.Rtimeline_set_track_color
import raven.cinterop.Rtimeline_set_track_height
import raven.cinterop.Rtimeline_set_track_locked
import raven.cinterop.Rtimeline_set_track_muted
import raven.cinterop.Rtimeline_set_track_name
import raven.cinterop.Rtimeline_set_view
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.TimelineActivated
import raven.compose.ui.TimelineGestureEnded
import raven.compose.ui.TimelineItemChanged
import raven.compose.ui.TimelineRemoved
import raven.compose.ui.TimelineSelectionChanged
import raven.compose.ui.TimelineTimeChanged
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.WidgetModel
import raven.compose.ui.WidgetModelShown
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.layoutWarningSink
import raven.compose.ui.unit.Dp

private val TimelineWidget = WidgetDescriptor(
    "Timeline", R_WIDGET_TIMELINE,
    events = listOf(TimelineTimeChanged, TimelineItemChanged, TimelineGestureEnded, TimelineSelectionChanged, TimelineActivated),
)

/** Something on a [TimelineTrack], known by its [key] among all of a timeline's items and markers. */
@Immutable
public sealed interface TimelineItem {
    public val key: Any

    /**
     * Something that lasts: from [start], for [length] seconds. An unspecified [color] is its
     * track's. [style] sets properties of its look by Raven's names (`"Style" to "Outline"`,
     * `"Glow" to "0.4"`, see `Rtimeline_set_item_style`), as a key's and a marker's do.
     */
    @Immutable
    public data class Clip(
        override val key: Any,
        val start: Double,
        val length: Double,
        val label: String = "",
        val color: Color = Color.Unspecified,
        val style: Map<String, String> = emptyMap(),
    ) : TimelineItem

    /** A moment, at [time] seconds, with a [label] beside it. An unspecified [color] is its track's. */
    @Immutable
    public data class Key(
        override val key: Any,
        val time: Double,
        val label: String = "",
        val color: Color = Color.Unspecified,
        val style: Map<String, String> = emptyMap(),
    ) : TimelineItem
}

/**
 * A track of a [Timeline], known by its [key]: its [name] in the header, the [color] of its
 * items without one of their own, its [height] in dp (0: the timeline's), and its [items]. A
 * [locked] track shows its items but lets the user change none; a [muted] one is drawn dimmed,
 * what it means being the app's. The user's own toggles of the two in the header stay Raven's.
 * [style] sets properties of the track's look by Raven's names (`"ClipStyle" to "Gradient"`,
 * `"Clip.Glow" to "0.5"`, see `Rtimeline_set_track_style`); one taken out goes back to the timeline's.
 */
@Immutable
public data class TimelineTrack(
    val key: Any,
    val name: String,
    val color: Color = Color.Unspecified,
    val height: Float = 0f,
    val locked: Boolean = false,
    val muted: Boolean = false,
    val items: List<TimelineItem> = emptyList(),
    val style: Map<String, String> = emptyMap(),
)

/** A named moment of the whole sequence, on the ruler and across the tracks, known by its [key] among the items. An unspecified [color] is the look's. */
@Immutable
public data class TimelineMarker(
    val key: Any,
    val time: Double,
    val label: String = "",
    val color: Color = Color.Unspecified,
    val style: Map<String, String> = emptyMap(),
)

/** The look a [Timeline] starts from; the finer parts are the theme's (`<Style Widget="Timeline" Part=...>`). */
public enum class TimelinePreset(internal val raven: RVisualPreset) {
    Auto(R_PRESET_AUTO),
    Modern(R_PRESET_MODERN),
    Blueprint(R_PRESET_BLUEPRINT),
    Blender(R_PRESET_BLENDER),
    Neon(R_PRESET_NEON),
}

/**
 * A [Timeline]'s playhead, which Raven runs: [time] in seconds, scrubbed by the user or playing,
 * and [isPlaying], both observable; [play], [pause], [seek] and [loop]. The view stays Raven's: it
 * reports no change of view, so [view] reads it when asked. What is asked before the timeline is
 * shown is done once it is.
 */
@Stable
public class TimelineState(time: Double = 0.0) {
    /** The playhead, in seconds. */
    public var time: Double by mutableStateOf(time)
        private set

    /** Whether the playhead runs by itself. Raven stops it at the end, unless it [loop]s. */
    public var isPlaying: Boolean by mutableStateOf(false)
        private set

    /** Whether playing starts again at the end. */
    public var loop: Boolean = false
        set(value) {
            field = value
            shown?.let { Rtimeline_set_loop(it, if (value) R_TRUE else R_FALSE) }
        }

    internal var timeline: Rid? = null
    private val pending = ArrayList<(Rid) -> Unit>()

    private val shown: Rid? get() = timeline?.takeIf { Rwidget_is_valid(it) == R_TRUE }

    public fun play(): Unit = run {
        Rtimeline_set_playing(it, R_TRUE)
        isPlaying = Rtimeline_is_playing(it) == R_TRUE
    }

    public fun pause(): Unit = run {
        Rtimeline_set_playing(it, R_FALSE)
        isPlaying = false
    }

    /** Moves the playhead to [seconds], within the sequence. */
    public fun seek(seconds: Double) {
        time = seconds
        run {
            Rtimeline_set_time(it, seconds)
            time = Rtimeline_get_time(it)
        }
    }

    /** Shows the sequence from [start] to [end] seconds: zooming is showing less. */
    public fun setView(start: Double, end: Double): Unit = run { Rtimeline_set_view(it, start, end) }

    /** The part of the sequence shown now; 0..0 before the timeline is shown. */
    public fun view(): ClosedFloatingPointRange<Double> {
        val timeline = shown ?: return 0.0..0.0
        return memScoped {
            val start = alloc<DoubleVar>()
            val end = alloc<DoubleVar>()
            Rtimeline_get_view(timeline, start.ptr, end.ptr)
            start.value..end.value
        }
    }

    private fun run(command: (Rid) -> Unit) {
        val timeline = shown
        if (timeline == null) pending += command else command(timeline)
    }

    internal fun attached(timeline: Rid) {
        this.timeline = timeline
        Rtimeline_set_time(timeline, time)
        Rtimeline_set_loop(timeline, if (loop) R_TRUE else R_FALSE)
        pending.forEach { it(timeline) }
        pending.clear()
        read(timeline)
    }

    /** Raven's time callback, and once a frame: Raven reports no end of playing. */
    internal fun read(timeline: Rid) {
        val now = Rtimeline_get_time(timeline)
        if (now != time) time = now
        val playing = Rtimeline_is_playing(timeline) == R_TRUE
        if (playing != isPlaying) isPlaying = playing
    }
}

/** A [TimelineState] whose playhead starts at [time]. */
@Composable
public fun rememberTimelineState(time: Double = 0.0): TimelineState = remember { TimelineState(time) }

/** Points a [TimelineState] at its timeline while the timeline's node holds it; reads the playhead once a frame. */
private class TimelineFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: TimelineState? = null
        set(value) {
            if (value === field) return
            widget?.let { timeline ->
                if (field?.timeline == timeline) field?.timeline = null
                value?.attachTo(timeline)
            }
            field = value
        }

    private fun TimelineState.attachTo(timeline: Rid) {
        if (this.timeline != null && this.timeline != timeline) warnSecondScrollable("TimelineState") else attached(timeline)
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    override fun follow(widget: Rid) {
        state?.takeIf { it.timeline == widget }?.read(widget)
    }

    override fun detach(widget: Rid) {
        if (state?.timeline == widget) state?.timeline = null
        this.widget = null
    }
}

/** What one composition gives the timeline: the app's model, equal to another of the same data. */
internal data class TimelineModel(
    val tracks: List<TimelineTrack>,
    val markers: List<TimelineMarker>,
    val selection: Set<Any>,
    val mirror: TimelineMirror,
) : WidgetModel {
    override fun show(widget: Rid) = mirror.sync(widget, this)
}

/** Where an item should be: its track (null for a marker), start and length (0 for a key or a marker). */
internal data class ItemPlace(val trackKey: Any?, val start: Double, val length: Double)

/**
 * Raven's tracks and items by key, as the last sync made them. Raven shows tracks in the order
 * they were added: from the first track out of place, the rest are made again, with their items.
 * Items are known by key across tracks, moved from one to another in place. Where items are, and
 * the selection, which the user edits, are read back at each sync and changed where they differ
 * from the app's; an item the user deleted is made again if the app keeps it. Nothing is synced
 * while a gesture is under way: it ends with the model shown again.
 */
internal class TimelineMirror {
    private class Track(val key: Any, val id: Int, var track: TimelineTrack)

    private class Item(val key: Any, val id: Int, val kind: Int, var label: String, var color: Color, var style: Map<String, String> = emptyMap())

    private val tracks = ArrayList<Track>()
    private val items = LinkedHashMap<Any, Item>()
    private val itemKeys = HashMap<Int, Any>()

    /** The timeline's widget, once its node is made. */
    var timeline: Rid = R_INVALID_ID

    // The items the user changed in the gesture under way, in the order first changed.
    private val changed = LinkedHashSet<Int>()

    fun keyOf(item: Int): Any? = itemKeys[item]

    fun trackKeyOf(track: Int): Any? = tracks.firstOrNull { it.id == track }?.key

    /** During a gesture: an item changed, to report once it ends. */
    fun itemChanged(item: Int) {
        changed += item
    }

    /** The gesture ended: each changed item, where Raven has it now. */
    fun takeChanged(timeline: Rid): List<Pair<Any, ItemPlace>> {
        val result = changed.mapNotNull { id -> itemKeys[id]?.let { it to placeOf(timeline, id) } }
        changed.clear()
        return result
    }

    fun placeOf(timeline: Rid, item: Int): ItemPlace {
        val track = Rtimeline_get_item_track(timeline, item)
        return ItemPlace(if (track == 0) null else trackKeyOf(track), Rtimeline_get_item_start(timeline, item), Rtimeline_get_item_length(timeline, item))
    }

    fun selection(timeline: Rid): Set<Any> =
        (0 until Rtimeline_get_selection_count(timeline)).mapNotNullTo(LinkedHashSet()) { itemKeys[Rtimeline_get_selected(timeline, it)] }

    fun sync(timeline: Rid, model: TimelineModel) {
        if (Rwidget_is_valid(timeline) != R_TRUE || changed.isNotEmpty()) return
        forgetDeleted(timeline)
        syncTracks(timeline, model.tracks)
        syncItems(timeline, model)
        syncSelection(timeline, model.selection)
    }

    private fun forgetDeleted(timeline: Rid) {
        val live = HashSet<Int>()
        for (i in 0 until Rtimeline_get_item_count(timeline)) live += Rtimeline_get_item(timeline, i)
        for (item in items.values.toList()) if (item.id !in live) forget(item)
    }

    private fun forget(item: Item) {
        items.remove(item.key)
        itemKeys.remove(item.id)
    }

    private fun syncTracks(timeline: Rid, wanted: List<TimelineTrack>) {
        val keys = wanted.map { it.key }
        require(keys.size == keys.toSet().size) { "two tracks of a Timeline have the same key: keys must be unique" }
        var kept = 0
        while (kept < tracks.size && kept < wanted.size && tracks[kept].key == wanted[kept].key &&
            // (Raven can't take a track's colour back: it is made again)
            (wanted[kept].color.isSpecified || !tracks[kept].track.color.isSpecified)
        ) kept++
        for (i in tracks.indices.reversed()) if (i >= kept) {
            // Its items go with it.
            val id = tracks[i].id
            for (item in items.values.toList()) if (Rtimeline_get_item_track(timeline, item.id) == id) forget(item)
            Rtimeline_remove_track(timeline, id)
            tracks.removeAt(i)
        }
        for ((i, track) in wanted.withIndex()) {
            if (i >= kept) {
                val id = Rtimeline_add_track(timeline, track.name)
                tracks += Track(track.key, id, TimelineTrack(track.key, track.name))
            }
            val mirrored = tracks[i]
            val before = mirrored.track
            val id = mirrored.id
            if (track.name != before.name) Rtimeline_set_track_name(timeline, id, track.name)
            if (track.color.isSpecified && track.color != before.color) Rtimeline_set_track_color(timeline, id, track.color.red, track.color.green, track.color.blue)
            if (track.height != before.height) Rtimeline_set_track_height(timeline, id, track.height)
            // Set when the app's value changes: the user's toggles in the header stay Raven's.
            if (track.locked != before.locked) Rtimeline_set_track_locked(timeline, id, if (track.locked) R_TRUE else R_FALSE)
            if (track.muted != before.muted) Rtimeline_set_track_muted(timeline, id, if (track.muted) R_TRUE else R_FALSE)
            syncStyle(before.style, track.style) { property, value -> Rtimeline_set_track_style(timeline, id, property, value) }
            mirrored.track = track
        }
    }

    private fun syncItems(timeline: Rid, model: TimelineModel) {
        class Wanted(val key: Any, val kind: Int, val track: Track?, val start: Double, val length: Double, val label: String, val color: Color, val style: Map<String, String>)
        val wanted = LinkedHashMap<Any, Wanted>()
        fun want(item: Wanted) {
            require(item.key !in wanted) { "two items or markers of a Timeline have the key ${item.key}: keys must be unique" }
            wanted[item.key] = item
        }
        for ((i, track) in model.tracks.withIndex()) {
            for (item in track.items) when (item) {
                is TimelineItem.Clip -> want(Wanted(item.key, R_TIMELINE_CLIP.toInt(), tracks[i], item.start, item.length, item.label, item.color, item.style))
                is TimelineItem.Key -> want(Wanted(item.key, R_TIMELINE_KEY.toInt(), tracks[i], item.time, 0.0, item.label, item.color, item.style))
            }
        }
        for (marker in model.markers) want(Wanted(marker.key, MARKER, null, marker.time, 0.0, marker.label, marker.color, marker.style))

        for (item in items.values.toList()) {
            val want = wanted[item.key]
            if (want == null || want.kind != item.kind || (!want.color.isSpecified && item.color.isSpecified)) {
                Rtimeline_remove_item(timeline, item.id)
                forget(item)
            }
        }
        for (want in wanted.values) {
            val mirrored = items[want.key]
            if (mirrored == null) {
                val id = when (want.kind) {
                    R_TIMELINE_CLIP.toInt() -> Rtimeline_add_clip(timeline, want.track!!.id, want.start, want.length, want.label)
                    R_TIMELINE_KEY.toInt() -> Rtimeline_add_key(timeline, want.track!!.id, want.start).also { if (it != 0 && want.label.isNotEmpty()) Rtimeline_set_item_label(timeline, it, want.label) }
                    else -> Rtimeline_add_marker(timeline, want.start, want.label)
                }
                if (id == 0) {
                    layoutWarningSink("Timeline: the item ${want.key} can't be made, so it is left out")
                    continue
                }
                if (want.color.isSpecified) Rtimeline_set_item_color(timeline, id, want.color.red, want.color.green, want.color.blue)
                syncStyle(emptyMap(), want.style) { property, value -> Rtimeline_set_item_style(timeline, id, property, value) }
                val item = Item(want.key, id, want.kind, want.label, want.color, want.style)
                items[want.key] = item
                itemKeys[id] = want.key
                continue
            }
            val id = mirrored.id
            // The user moves items: Raven's place is read back.
            val track = Rtimeline_get_item_track(timeline, id)
            val trackId = want.track?.id ?: 0
            val start = Rtimeline_get_item_start(timeline, id)
            val length = Rtimeline_get_item_length(timeline, id)
            if ((want.track != null && track != trackId) || start != want.start || (want.kind == R_TIMELINE_CLIP.toInt() && length != want.length)) {
                Rtimeline_set_item(timeline, id, trackId, want.start, if (want.kind == R_TIMELINE_CLIP.toInt()) want.length else -1.0)
            }
            if (want.label != mirrored.label) Rtimeline_set_item_label(timeline, id, want.label).also { mirrored.label = want.label }
            if (want.color.isSpecified && want.color != mirrored.color) {
                Rtimeline_set_item_color(timeline, id, want.color.red, want.color.green, want.color.blue)
                mirrored.color = want.color
            }
            if (want.style != mirrored.style) {
                syncStyle(mirrored.style, want.style) { property, value -> Rtimeline_set_item_style(timeline, id, property, value) }
                mirrored.style = want.style
            }
        }
    }

    private fun syncSelection(timeline: Rid, selection: Set<Any>) {
        val wanted = selection.filter { it in items }.toSet()
        if (selection(timeline) == wanted) return
        Rtimeline_clear_selection(timeline)
        wanted.forEach { Rtimeline_select(timeline, items.getValue(it).id, R_TRUE) }
    }

    private companion object {
        /** A marker's kind here: R_TIMELINE_MARKER. */
        val MARKER = raven.cinterop.R_TIMELINE_MARKER.toInt()
    }
}

private val Duration = Property<Double> { widget, seconds -> Rtimeline_set_duration(widget, seconds) }
private val FrameRate = Property<Double> { widget, rate -> Rtimeline_set_frame_rate(widget, rate) }
private val Snapping = Property<Boolean> { widget, on -> Rtimeline_set_snapping(widget, if (on) R_TRUE else R_FALSE) }
private val Preset = Property<TimelinePreset> { widget, preset -> Rtimeline_set_preset(widget, preset.raven) }
private val HeaderWidth = Property<Dp?> { widget, width -> Rtimeline_set_header_width(widget, width?.value ?: 0f) }
private val RulerHeight = Property<Dp?> { widget, height -> Rtimeline_set_ruler_height(widget, height?.value ?: 0f) }
private val TrackHeight = Property<Dp?> { widget, height -> Rtimeline_set_default_track_height(widget, height?.value ?: 0f) }

/**
 * Raven's timeline over the app's [tracks] and [markers]: a ruler of time, a playhead, and tracks
 * of clips and keys, a sequencer. The user's edits are proposals the app takes, as `NodeGraph`'s
 * are: an item moved, to another track too, or stretched by its ends calls [onItemChange] once per
 * gesture, on release, with where it is now (a marker's track is null); the Delete key removes
 * items, calling [onItemDelete], only when it is given; the [selection] is a set of item keys. An
 * edit the app doesn't take reverts. A double click on an item calls [onItemActivate].
 *
 * The sequence lasts [duration] seconds. With a [frameRate] (0: none) the ruler counts frames and
 * moves snap to them, with [snapping], as to the playhead, the markers and the other clips' ends.
 * [state] holds the playhead, which Raven plays. The look starts from [preset]; [headerWidth],
 * [rulerHeight] and [trackHeight] (null: Raven's) size the header column, the ruler and the tracks
 * without a height of their own.
 */
@Composable
public fun Timeline(
    tracks: List<TimelineTrack>,
    modifier: Modifier = Modifier,
    state: TimelineState = rememberTimelineState(),
    markers: List<TimelineMarker> = emptyList(),
    selection: Set<Any> = emptySet(),
    onSelectionChange: (Set<Any>) -> Unit = {},
    onItemChange: (key: Any, trackKey: Any?, start: Double, length: Double) -> Unit = { _, _, _, _ -> },
    onItemDelete: ((key: Any) -> Unit)? = null,
    onItemActivate: (key: Any) -> Unit = {},
    duration: Double,
    frameRate: Double = 24.0,
    snapping: Boolean = true,
    preset: TimelinePreset = TimelinePreset.Auto,
    headerWidth: Dp? = null,
    rulerHeight: Dp? = null,
    trackHeight: Dp? = null,
) {
    val mirror = remember { TimelineMirror() }
    val follower = remember { TimelineFollower() }
    val model = TimelineModel(tracks, markers, selection, mirror)
    RavenWidget(TimelineWidget, modifier, {
        set(mirror) { it.timeline = widget }
        // The duration first: the playhead and the items stay within it.
        bind(duration, Duration)
        bind(frameRate, FrameRate)
        bind(snapping, Snapping)
        bind(preset, Preset)
        bind(headerWidth, HeaderWidth)
        bind(rulerHeight, RulerHeight)
        bind(trackHeight, TrackHeight)
        bind(model, WidgetModelShown) { model }
        bind(follower)
        set(state) { follower.state = it }
        bind({ _: Double -> state.timeline?.let(state::read) ?: Unit }, TimelineTimeChanged)
        bind({ item: Int -> mirror.itemChanged(item) }, TimelineItemChanged)
        bind({
            for ((key, place) in mirror.takeChanged(mirror.timeline)) onItemChange(key, place.trackKey, place.start, place.length)
        }, TimelineGestureEnded)
        bind({ _: Int -> onSelectionChange(mirror.selection(mirror.timeline)) }, TimelineSelectionChanged)
        bind({ item: Int -> mirror.keyOf(item)?.let(onItemActivate) ?: Unit }, TimelineActivated)
        bindRegistered(onItemDelete?.let { delete -> { item: Int -> mirror.keyOf(item)?.let(delete) ?: Unit } }, TimelineRemoved)
    })
}
