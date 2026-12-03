package raven.compose.lottie

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.cstr
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.nativeHeap
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toLong
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import platform.posix.pthread_mutex_init
import platform.posix.pthread_mutex_lock
import platform.posix.pthread_mutex_t
import platform.posix.pthread_mutex_unlock
import raven.cinterop.Rfile_read
import raven.cinterop.Rmemory_free
import raven.compose.ui.geometry.Size
import thorvg.cinterop.Tvg_Animation
import thorvg.cinterop.TVG_RESULT_SUCCESS
import thorvg.cinterop.tvg_animation_del
import thorvg.cinterop.tvg_animation_get_duration
import thorvg.cinterop.tvg_animation_get_picture
import thorvg.cinterop.tvg_animation_get_total_frame
import thorvg.cinterop.tvg_animation_new
import thorvg.cinterop.tvg_engine_init
import thorvg.cinterop.tvg_picture_get_size
import thorvg.cinterop.tvg_picture_load_data
import kotlin.concurrent.AtomicInt

/** Where a Lottie animation comes from: its JSON, or a file of it. */
public sealed interface LottieCompositionSpec {
    /** The animation's JSON. A resource is `JsonString(Res.readBytes("files/x.json").decodeToString())`. */
    public data class JsonString(val jsonString: String) : LottieCompositionSpec

    /** A file of the animation's JSON, read with Raven's `Rfile_read`. */
    public data class File(val path: String) : LottieCompositionSpec
}

/** A Lottie animation that couldn't be loaded: not Lottie JSON, or a file that can't be read. */
public class LottieException(message: String) : Exception(message)

/**
 * A parsed Lottie animation, held by ThorVG: [durationFrames] frames at [frameRate] a second,
 * [duration] milliseconds long, drawn at [size] (its own units, as the JSON gives them). It lives
 * while the [rememberLottieComposition] that loaded it is in the composition.
 */
@Stable
public class LottieComposition internal constructor(
    internal val animation: Tvg_Animation,
    public val durationFrames: Float,
    public val frameRate: Float,
    public val duration: Float,
    public val size: Size,
) {
    private var released = false

    internal fun release() {
        if (released) return
        released = true
        Thorvg.locked { tvg_animation_del(animation) }
        Thorvg.live.decrementAndGet()
    }

    override fun toString(): String = "LottieComposition($durationFrames frames at $frameRate fps, $duration ms, $size)"
}

/**
 * What [rememberLottieComposition] gives: the composition once it has loaded ([value], null
 * before), whether it is loading, loaded or failed, and why it failed.
 */
@Stable
public interface LottieCompositionResult : State<LottieComposition?> {
    public val isLoading: Boolean
    public val isComplete: Boolean
    public val isFailure: Boolean
    public val error: Throwable?

    /** The composition, once loaded; throws what made it fail. */
    public suspend fun await(): LottieComposition
}

/**
 * Loads the Lottie animation of [spec], parsing it off the UI thread, and keeps it while this is in
 * the composition: the same spec gives the same composition, and leaving the composition (or the
 * host ending) frees it.
 */
@Composable
public fun rememberLottieComposition(spec: LottieCompositionSpec): LottieCompositionResult {
    val result = remember(spec) { CompositionLoad() }
    LaunchedEffect(result) { result.load(spec) }
    return result
}

/** One load of a spec, freeing what it loaded when forgotten (or when it loads after that). */
internal class CompositionLoad : LottieCompositionResult, RememberObserver {
    private var composition by mutableStateOf<LottieComposition?>(null)
    private var failure by mutableStateOf<Throwable?>(null)
    private val done = CompletableDeferred<LottieComposition>()
    private var forgotten = false

    override val value: LottieComposition? get() = composition
    override val isLoading: Boolean get() = composition == null && failure == null
    override val isComplete: Boolean get() = composition != null || failure != null
    override val isFailure: Boolean get() = failure != null
    override val error: Throwable? get() = failure

    override suspend fun await(): LottieComposition = done.await()

    suspend fun load(spec: LottieCompositionSpec) {
        val loaded = try {
            val bytes = when (spec) {
                is LottieCompositionSpec.JsonString -> spec.jsonString.encodeToByteArray()
                is LottieCompositionSpec.File -> readFile(spec.path)
            }
            // (not cancelled half-way: a composition parsed after the load was forgotten is freed below)
            withContext(Dispatchers.Default + NonCancellable) { parseLottie(bytes) }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            failure = t
            done.completeExceptionally(t)
            return
        }
        if (forgotten) {
            loaded.release()
            return
        }
        composition = loaded
        done.complete(loaded)
    }

    override fun onRemembered() {}

    override fun onForgotten() = forget()

    override fun onAbandoned() = forget()

    private fun forget() {
        forgotten = true
        composition?.release()
        if (!done.isCompleted) done.cancel()
    }
}

private fun readFile(path: String): ByteArray = memScoped {
    val size = alloc<ULongVar>()
    val data = Rfile_read(path, size.ptr.reinterpret()) ?: throw LottieException("cannot read $path")
    try {
        data.readBytes(size.value.toInt())
    } finally {
        Rmemory_free(data)
    }
}

/** Parses Lottie JSON with ThorVG; throws [LottieException] when it isn't. */
internal fun parseLottie(bytes: ByteArray): LottieComposition {
    if (bytes.isEmpty()) throw LottieException("no Lottie JSON")
    return Thorvg.locked {
        val animation = tvg_animation_new() ?: throw LottieException("ThorVG could not make an animation")
        val picture = tvg_animation_get_picture(animation)
        val loaded = bytes.usePinned {
            memScoped { tvg_picture_load_data(picture, it.addressOf(0), bytes.size.toUInt(), "lottie+json".cstr.ptr, null, true) }
        }
        if (loaded != TVG_RESULT_SUCCESS) {
            tvg_animation_del(animation)
            throw LottieException("not a Lottie animation (ThorVG: $loaded)")
        }
        memScoped {
            val frames = alloc<FloatVar>()
            val seconds = alloc<FloatVar>()
            val width = alloc<FloatVar>()
            val height = alloc<FloatVar>()
            tvg_animation_get_total_frame(animation, frames.ptr)
            tvg_animation_get_duration(animation, seconds.ptr)
            tvg_picture_get_size(picture, width.ptr, height.ptr)
            Thorvg.live.incrementAndGet()
            LottieComposition(
                animation, frames.value,
                if (seconds.value > 0f) frames.value / seconds.value else 0f,
                seconds.value * 1000f, Size(width.value, height.value),
            )
        }
    }
}

/**
 * ThorVG, started once, and a lock around every call: compositions are parsed off the UI thread and
 * drawn on it, and ThorVG built without threads shares its loaders between them.
 */
internal object Thorvg {
    private val mutex = nativeHeap.alloc<pthread_mutex_t>().also { pthread_mutex_init(it.ptr, null) }
    private var started = false

    /** The compositions alive now, for the tests. */
    val live = AtomicInt(0)

    fun <T> locked(block: () -> T): T {
        pthread_mutex_lock(mutex.ptr)
        try {
            if (!started) {
                tvg_engine_init(0u)
                started = true
            }
            return block()
        } finally {
            pthread_mutex_unlock(mutex.ptr)
        }
    }
}
