@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.alloc
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.value
import raven.cinterop.RMediaEvent
import raven.cinterop.RMediaState
import raven.cinterop.RStretch
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_MEDIA_EMPTY
import raven.cinterop.R_MEDIA_ENDED
import raven.cinterop.R_MEDIA_ERROR
import raven.cinterop.R_MEDIA_LOADING
import raven.cinterop.R_MEDIA_PAUSED
import raven.cinterop.R_MEDIA_PLAYING
import raven.cinterop.R_STRETCH_COVER
import raven.cinterop.R_STRETCH_FILL
import raven.cinterop.R_STRETCH_FIT
import raven.cinterop.R_STRETCH_NONE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_VIDEO_VIEW
import raven.cinterop.Rid
import raven.cinterop.Rmedia_get_backend_name
import raven.cinterop.Rmedia_is_supported
import raven.cinterop.Rmedia_player_close
import raven.cinterop.Rmedia_player_create
import raven.cinterop.Rmedia_player_destroy
import raven.cinterop.Rmedia_player_get_duration
import raven.cinterop.Rmedia_player_get_error
import raven.cinterop.Rmedia_player_get_position
import raven.cinterop.Rmedia_player_get_source
import raven.cinterop.Rmedia_player_get_state
import raven.cinterop.Rmedia_player_get_video_size
import raven.cinterop.Rmedia_player_has_audio
import raven.cinterop.Rmedia_player_is_valid
import raven.cinterop.Rmedia_player_load_file
import raven.cinterop.Rmedia_player_load_url
import raven.cinterop.Rmedia_player_pause
import raven.cinterop.Rmedia_player_play
import raven.cinterop.Rmedia_player_seek
import raven.cinterop.Rmedia_player_set_event_callback
import raven.cinterop.Rmedia_player_set_loop
import raven.cinterop.Rmedia_player_set_muted
import raven.cinterop.Rmedia_player_set_rate
import raven.cinterop.Rmedia_player_set_volume
import raven.cinterop.Rmedia_player_stop
import raven.cinterop.Rsound_play
import raven.cinterop.Rsound_stop_all
import raven.cinterop.Rvideo_view_are_controls_visible
import raven.cinterop.Rvideo_view_get_player
import raven.cinterop.Rvideo_view_load_file
import raven.cinterop.Rvideo_view_load_url
import raven.cinterop.Rvideo_view_set_autoplay
import raven.cinterop.Rvideo_view_set_controls
import raven.cinterop.Rvideo_view_set_stretch
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.VideoFullscreen
import raven.compose.ui.VideoFullscreenChanged
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.bindRegistered
import raven.compose.ui.layout.ContentScale
import raven.compose.ui.unit.IntSize
import raven.native.toRavenString

/** Where a [MediaPlayer] is. */
public enum class MediaState(internal val raven: RMediaState) {
    /** Nothing loaded. */
    Empty(R_MEDIA_EMPTY),
    Loading(R_MEDIA_LOADING),
    Paused(R_MEDIA_PAUSED),
    Playing(R_MEDIA_PLAYING),

    /** At its end (unless it loops); played again, it starts from the beginning. */
    Ended(R_MEDIA_ENDED),

    /** It can't be played: [MediaPlayer.error] says why. */
    Error(R_MEDIA_ERROR),
    ;

    internal companion object {
        fun of(raven: RMediaState): MediaState = entries.firstOrNull { it.raven == raven } ?: Empty
    }
}

/**
 * Plays a video or a sound with the system's media framework (AVFoundation on macOS, Media
 * Foundation on Windows, GStreamer on Linux when it is installed), in the formats the system has:
 * H.264 and AAC in MP4, and WAV, everywhere it plays. Where nothing can play ([isSupported] false)
 * a player still works, and ends in [MediaState.Error].
 *
 * What it follows is snapshot state, brought up to date by the player's events: [state],
 * [position] (a few times a second while it plays, and after a seek), [duration], [videoSize],
 * [hasAudio], [error] and [source]. [volume], [muted], [loop] and [rate] are set on it. Its sound
 * goes to the system's output; its pictures are a [VideoView]'s.
 *
 * Made by [rememberMediaPlayer] for sound alone, or a [VideoView]'s, in its [VideoViewState]. Until
 * the player is there (a video view not shown yet), what is set on it is kept and given to it then,
 * and its commands do nothing.
 */
@Stable
public class MediaPlayer internal constructor() {
    private var id: Rid = R_INVALID_ID
    private var ref: StableRef<MediaPlayer>? = null

    public var state: MediaState by mutableStateOf(MediaState.Empty)
        private set

    /** Seconds from the start. */
    public var position: Double by mutableStateOf(0.0)
        private set

    /** Seconds; 0 while it loads, and for a live stream. */
    public var duration: Double by mutableStateOf(0.0)
        private set

    /** The size of its pictures in pixels, null for a sound. */
    public var videoSize: IntSize? by mutableStateOf(null)
        private set

    public var hasAudio: Boolean by mutableStateOf(false)
        private set

    /** Why it can't be played, null when all is well. */
    public var error: String? by mutableStateOf(null)
        private set

    /** The file or address loaded, "" for none. */
    public var source: String by mutableStateOf("")
        private set

    private var volumeState by mutableStateOf(1f)
    private var mutedState by mutableStateOf(false)
    private var loopState by mutableStateOf(false)
    private var rateState by mutableStateOf(1f)

    /** The loudness, 0 (silent) to 1 (as recorded, the default). */
    public var volume: Float
        get() = volumeState
        set(value) {
            volumeState = value.coerceIn(0f, 1f)
            player { Rmedia_player_set_volume(it, volumeState) }
        }

    public var muted: Boolean
        get() = mutedState
        set(value) {
            mutedState = value
            player { Rmedia_player_set_muted(it, flag(value)) }
        }

    /** Whether it starts again at its end (it then never reaches [MediaState.Ended]). */
    public var loop: Boolean
        get() = loopState
        set(value) {
            loopState = value
            player { Rmedia_player_set_loop(it, flag(value)) }
        }

    /** The speed: 1 normal, 0.5 half, 2 twice, from 0.25 to 4 (the sound follows where the system can). */
    public var rate: Float
        get() = rateState
        set(value) {
            rateState = value.coerceIn(0.25f, 4f)
            player { Rmedia_player_set_rate(it, rateState) }
        }

    /**
     * Opens [source], a file's path or an address the system streams ("https://…", "file:///…"):
     * it is then paused at its start, once loaded. What was loaded before stops. False when it
     * can't even be opened ([state] is then [MediaState.Error]).
     */
    public fun open(source: String): Boolean = command(false) {
        (if (source.isUrl()) Rmedia_player_load_url(it, source) else Rmedia_player_load_file(it, source)) == R_TRUE
    }

    /** Stops and lets go of what is loaded. */
    public fun close(): Unit = command { Rmedia_player_close(it) }

    /** Plays: at once once loaded, and from the start at its end. */
    public fun play(): Unit = command { Rmedia_player_play(it) }

    public fun pause(): Unit = command { Rmedia_player_pause(it) }

    /** Pauses and goes back to the start. */
    public fun stop(): Unit = command { Rmedia_player_stop(it) }

    /** Goes to [seconds] from the start, playing or paused as it was. */
    public fun seek(seconds: Double): Unit = command { Rmedia_player_seek(it, seconds) }

    private inline fun player(action: (Rid) -> Unit) {
        if (id != R_INVALID_ID) action(id)
    }

    private inline fun <T> command(otherwise: T, action: (Rid) -> T): T {
        if (id == R_INVALID_ID) return otherwise
        return action(id).also { read() }
    }

    private inline fun command(action: (Rid) -> Unit): Unit = command(Unit, action)

    /** Starts following [player]: its events, and what was set before it was there. */
    internal fun attach(player: Rid) {
        if (id == player) return
        detach()
        id = player
        val stable = StableRef.create(this)
        ref = stable
        Rmedia_player_set_event_callback(player, onMediaEvent, stable.asCPointer())
        Rmedia_player_set_volume(player, volumeState)
        Rmedia_player_set_muted(player, flag(mutedState))
        Rmedia_player_set_loop(player, flag(loopState))
        Rmedia_player_set_rate(player, rateState)
        read()
    }

    /** Stops following the player (its view is gone, or it is destroyed). */
    internal fun detach() {
        if (id != R_INVALID_ID && Rmedia_player_is_valid(id) == R_TRUE) Rmedia_player_set_event_callback(id, null, null)
        id = R_INVALID_ID
        ref?.dispose()
        ref = null
    }

    /** Destroys the player this made (not a video view's). */
    internal fun destroy() {
        val player = id
        detach()
        if (player != R_INVALID_ID && Rmedia_player_is_valid(player) == R_TRUE) Rmedia_player_destroy(player)
    }

    /** Reads what the player is now. */
    internal fun read() {
        val player = id
        if (player == R_INVALID_ID || Rmedia_player_is_valid(player) != R_TRUE) return
        val now = MediaState.of(Rmedia_player_get_state(player))
        if (now != state) state = now
        val at = Rmedia_player_get_position(player)
        if (at != position) position = at
        val length = Rmedia_player_get_duration(player)
        if (length != duration) duration = length
        val size = memScoped {
            val width = alloc<IntVar>()
            val height = alloc<IntVar>()
            if (Rmedia_player_get_video_size(player, width.ptr, height.ptr) == R_TRUE) IntSize(width.value, height.value) else null
        }
        if (size != videoSize) videoSize = size
        val audio = Rmedia_player_has_audio(player) == R_TRUE
        if (audio != hasAudio) hasAudio = audio
        val why = Rmedia_player_get_error(player).toRavenString().ifEmpty { null }
        if (why != error) error = why
        val loaded = Rmedia_player_get_source(player).toRavenString()
        if (loaded != source) source = loaded
    }

    public companion object {
        /** Whether the system can play media here. */
        public val isSupported: Boolean get() = Rmedia_is_supported() == R_TRUE

        /** The framework that plays: "AVFoundation", "Media Foundation", "GStreamer"; "" where none. */
        public val backendName: String get() = Rmedia_get_backend_name().toRavenString()
    }
}

private fun flag(on: Boolean) = if (on) R_TRUE else R_FALSE

private fun String.isUrl() = "://" in this

private val onMediaEvent = staticCFunction { _: Rid, _: RMediaEvent, userData: COpaquePointer? ->
    userData?.asStableRef<MediaPlayer>()?.get()?.read()
    Unit
}

/**
 * A [MediaPlayer] of its own, for sound (a song, a podcast), destroyed when it leaves the
 * composition. For a video, a [VideoView] has one: its [VideoViewState.player].
 */
@Composable
public fun rememberMediaPlayer(): MediaPlayer {
    val player = remember { MediaPlayer().also { it.attach(Rmedia_player_create()) } }
    DisposableEffect(player) { onDispose { player.destroy() } }
    return player
}

private val VideoViewWidget = WidgetDescriptor("VideoView", R_WIDGET_VIDEO_VIEW)

/**
 * Shows a video, fitted as an [Image] is by [contentScale], with Raven's [controls] over it (play
 * and pause, the time, a bar to go anywhere, the sound; Space, the arrows, Home, End and M on the
 * keyboard), shown while it doesn't play or the pointer moves over it. A sound without a picture
 * shows its name.
 *
 * [source] is a file's path or an address the system streams; a new one is opened, and null closes
 * it. With [autoplay], what is opened plays at once. [state]'s [player][VideoViewState.player]
 * plays, pauses, seeks and follows it.
 *
 * Full screen is the app's: with [onFullscreenChange], the controls have a full screen button that
 * calls it with the state asked for; the app gives the view the room (a window filling the screen,
 * what is around it hidden) and passes [fullscreen], which the button shows.
 */
@Composable
public fun VideoView(
    source: String?,
    modifier: Modifier = Modifier,
    state: VideoViewState = rememberVideoViewState(),
    autoplay: Boolean = false,
    controls: Boolean = true,
    contentScale: ContentScale = ContentScale.Fit,
    fullscreen: Boolean = false,
    onFullscreenChange: ((Boolean) -> Unit)? = null,
) {
    val follower = remember { VideoFollower() }
    RavenWidget(VideoViewWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(controls, Controls)
        bind(contentScale.stretch, Stretch)
        // Before the source: what is opened plays at once with it.
        bind(autoplay, Autoplay)
        bind(source, Source)
        bind(fullscreen, VideoFullscreen)
        bindRegistered(onFullscreenChange, VideoFullscreenChanged)
    })
}

private val ContentScale.stretch: RStretch
    get() = when (this) {
        ContentScale.Fit -> R_STRETCH_FIT
        ContentScale.Crop -> R_STRETCH_COVER
        ContentScale.FillBounds -> R_STRETCH_FILL
        ContentScale.None -> R_STRETCH_NONE
    }

private val Controls = Property<Boolean> { widget, shown -> Rvideo_view_set_controls(widget, flag(shown)) }
private val Stretch = Property<RStretch> { widget, stretch -> Rvideo_view_set_stretch(widget, stretch) }
private val Autoplay = Property<Boolean> { widget, on -> Rvideo_view_set_autoplay(widget, flag(on)) }
private val Source = Property<String?> { widget, source ->
    when {
        source == null -> Rmedia_player_close(widget)
        source.isUrl() -> Rvideo_view_load_url(widget, source)
        else -> Rvideo_view_load_file(widget, source)
    }
}

/** A [VideoView]'s [player], and whether its controls are shown now ([controlsVisible], read once a frame). */
@Stable
public class VideoViewState internal constructor() {
    /** The view's player: it plays, pauses and seeks what the view shows, and follows it. */
    public val player: MediaPlayer = MediaPlayer()

    /** Whether the controls are shown now: they hide while it plays and the pointer rests. */
    public var controlsVisible: Boolean by mutableStateOf(false)
        private set

    internal fun follow(view: Rid) {
        val shown = Rvideo_view_are_controls_visible(view) == R_TRUE
        if (shown != controlsVisible) controlsVisible = shown
    }
}

/** A [VideoViewState]. */
@Composable
public fun rememberVideoViewState(): VideoViewState = remember { VideoViewState() }

/** Points a [VideoViewState]'s player at the view's, and follows the controls each frame. */
private class VideoFollower : WidgetFollower {
    private var view: Rid? = null

    var state: VideoViewState? = null
        set(value) {
            if (value === field) return
            view?.let { widget ->
                field?.player?.detach()
                value?.player?.attach(Rvideo_view_get_player(widget))
            }
            field = value
        }

    override fun attach(widget: Rid) {
        view = widget
        state?.player?.attach(Rvideo_view_get_player(widget))
    }

    override fun follow(widget: Rid) {
        state?.follow(widget)
    }

    override fun detach(widget: Rid) {
        state?.player?.detach()
        view = null
    }
}

/** A sound [Sounds.play] plays once: [isPlaying] until it ends, [stop] to end it sooner. */
public class Sound internal constructor(private val player: Rid) {
    public val isPlaying: Boolean get() = Rmedia_player_is_valid(player) == R_TRUE

    public fun stop() {
        if (isPlaying) Rmedia_player_destroy(player)
    }
}

/** The sounds of an interface (a click, a chime): played once and forgotten, several at a time. */
public object Sounds {
    /** Plays the file at [path] once, at [volume] from 0 to 1; null when it can't be played. */
    public fun play(path: String, volume: Float = 1f): Sound? =
        Rsound_play(path, volume.coerceIn(0f, 1f)).takeIf { it != R_INVALID_ID }?.let(::Sound)

    /** Stops every sound [play] started. */
    public fun stopAll() {
        Rsound_stop_all()
    }
}
