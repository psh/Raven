package raven.compose.lottie

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.nativeHeap
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import raven.compose.animation.core.RavenAnimation
import raven.compose.foundation.Viewport
import raven.compose.ui.AbsoluteAlignment
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.layout.ContentScale
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.platform.LocalDensity
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.unit.IntSize
import thorvg.cinterop.TVG_COLORSPACE_ABGR8888S
import thorvg.cinterop.TVG_ENGINE_OPTION_DEFAULT
import thorvg.cinterop.Tvg_Canvas
import thorvg.cinterop.tvg_animation_get_picture
import thorvg.cinterop.tvg_animation_set_frame
import thorvg.cinterop.tvg_canvas_add
import thorvg.cinterop.tvg_canvas_destroy
import thorvg.cinterop.tvg_canvas_draw
import thorvg.cinterop.tvg_canvas_remove
import thorvg.cinterop.tvg_canvas_sync
import thorvg.cinterop.tvg_canvas_update
import thorvg.cinterop.tvg_paint_translate
import thorvg.cinterop.tvg_picture_set_size
import thorvg.cinterop.tvg_swcanvas_create
import thorvg.cinterop.tvg_swcanvas_set_target
import kotlin.math.max
import kotlin.math.min

/** Constants of [animateLottieCompositionAsState]. */
public object LottieConstants {
    /** Iterations without end. */
    public const val IterateForever: Int = Int.MAX_VALUE
}

/**
 * Plays [composition] on the frame clock: its progress, from 0 to 1, as state. It plays while
 * [isPlaying], [iterations] times ([LottieConstants.IterateForever] without end), at [speed] (a
 * negative one plays backwards, from 1 to 0). Paused and played again, it starts over if
 * [restartOnPlay], else goes on from where it was. It obeys [RavenAnimation]: its time runs at
 * [RavenAnimation.speed], and while [RavenAnimation.enabled] is false (reduced motion) it shows its
 * last frame instead of playing. Tests drive it with `mainClock`.
 */
@Composable
public fun animateLottieCompositionAsState(
    composition: LottieComposition?,
    isPlaying: Boolean = true,
    restartOnPlay: Boolean = true,
    iterations: Int = 1,
    speed: Float = 1f,
): State<Float> {
    require(iterations > 0) { "iterations must be positive, not $iterations" }
    require(speed != 0f) { "the speed can't be 0" }
    val player = remember { LottiePlayer(speed) }
    val currentSpeed by rememberUpdatedState(speed)
    val currentIterations by rememberUpdatedState(iterations)
    val currentRestart by rememberUpdatedState(restartOnPlay)
    LaunchedEffect(composition, isPlaying) {
        if (composition == null) {
            player.reset(currentSpeed)
            return@LaunchedEffect
        }
        if (player.composition !== composition) {
            player.composition = composition
            player.reset(currentSpeed)
        }
        if (!isPlaying) {
            player.paused = true
            return@LaunchedEffect
        }
        if (player.finished || (player.paused && currentRestart)) player.reset(currentSpeed)
        player.paused = false
        player.play(composition, { currentSpeed }, { currentIterations })
    }
    return player.progressState
}

/** Where [animateLottieCompositionAsState] is: the progress, the iteration, whether it ended. */
private class LottiePlayer(speed: Float) {
    val progressState = mutableFloatStateOf(if (speed < 0f) 1f else 0f)
    var composition: LottieComposition? = null
    var iteration = 1
    var finished = false
    var paused = false

    fun reset(speed: Float) {
        progressState.floatValue = if (speed < 0f) 1f else 0f
        iteration = 1
        finished = false
    }

    suspend fun play(composition: LottieComposition, speed: () -> Float, iterations: () -> Int) {
        val durationNanos = composition.duration.toDouble() * 1_000_000.0
        var last = withFrameNanos { it }
        while (!finished) {
            val now = withFrameNanos { it }
            val forward = speed() >= 0f
            if (!RavenAnimation.enabled || durationNanos <= 0.0) {
                // Reduced motion: the last frame, at once.
                progressState.floatValue = if (forward) 1f else 0f
                finished = true
                break
            }
            val elapsed = (now - last) * RavenAnimation.speed.toDouble()
            last = now
            var progress = progressState.floatValue + (elapsed / durationNanos * speed()).toFloat()
            while (progress > 1f || progress < 0f) {
                if (iterations() != LottieConstants.IterateForever && iteration >= iterations()) {
                    progress = if (progress > 1f) 1f else 0f
                    finished = true
                    break
                }
                iteration++
                progress += if (progress > 1f) -1f else 1f
            }
            progressState.floatValue = progress
        }
    }
}

/**
 * [composition] played as [animateLottieCompositionAsState] plays it, with the same parameters,
 * drawn as the other [LottieAnimation] draws it.
 */
@Composable
public fun LottieAnimation(
    composition: LottieComposition?,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    restartOnPlay: Boolean = true,
    iterations: Int = 1,
    speed: Float = 1f,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val progress by animateLottieCompositionAsState(composition, isPlaying, restartOnPlay, iterations, speed)
    LottieAnimation(composition, { progress }, modifier, alignment, contentScale)
}

/**
 * [composition] at [progress] (0 to 1), drawn by ThorVG's CPU canvas into an image it owns, shown by
 * a [Viewport]: an ordinary widget, so it layers in a `Box` over a `Canvas`. It renders at the
 * viewport's size in pixels, the picture placed by [contentScale] and [alignment], and only when the
 * frame (progress times the frames) or the size changes. Nothing is drawn until the composition
 * has loaded.
 */
@Composable
public fun LottieAnimation(
    composition: LottieComposition?,
    progress: () -> Float,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val renderer = remember { LottieRenderer().also { lottieRendererMade?.invoke(it) } }
    val currentProgress by rememberUpdatedState(progress)
    val placement = Placement(alignment, contentScale, LocalDensity.current.density, LocalLayoutDirection.current)
    SideEffect { renderer.placement = placement }
    Viewport(renderer.image, modifier, stretch = ContentScale.FillBounds, onSizeChanged = { renderer.size = it })
    LaunchedEffect(composition, renderer) {
        snapshotFlow {
            val frame = composition?.let { (currentProgress().coerceIn(0f, 1f) * it.durationFrames) }
            Triple(frame, renderer.size, renderer.placement)
        }.collect { (frame, size, placement) -> renderer.render(composition, frame, size, placement) }
    }
}

/** Told of each [LottieRenderer] made, for the tests. */
internal var lottieRendererMade: ((LottieRenderer) -> Unit)? = null

/** How the picture is placed in the image. */
internal data class Placement(val alignment: Alignment, val contentScale: ContentScale, val density: Float, val direction: LayoutDirection)

/**
 * One [LottieAnimation]'s ThorVG canvas, the pixels it renders into (native memory kept while the
 * size holds) and the image showing them, all freed when it leaves the composition.
 */
internal class LottieRenderer : RememberObserver {
    val image: ImageBitmap = ImageBitmap(1, 1, ByteArray(4))
    var size by mutableStateOf(IntSize(0, 0))
    var placement by mutableStateOf<Placement?>(null)

    private var canvas: Tvg_Canvas? = null
    private var buffer: CPointer<UIntVar>? = null
    private var bufferSize = IntSize(0, 0)
    private var shown: Any? = null

    /** What the last render made, for the tests. */
    var pixels: ByteArray = ByteArray(4)
        private set
    var width: Int = 1
        private set
    var height: Int = 1
        private set
    var renders: Int = 0
        private set

    fun render(composition: LottieComposition?, frame: Float?, size: IntSize, placement: Placement?) {
        val key = listOf(composition, frame, size, placement)
        if (key == shown) return
        shown = key
        if (composition == null || frame == null || placement == null || size.width <= 0 || size.height <= 0) {
            // Nothing to draw yet: an empty image.
            if (width != 1 || height != 1 || pixels.any { it != 0.toByte() }) show(1, 1, ByteArray(4))
            return
        }
        val target = target(size)
        val (pictureWidth, pictureHeight) = pictureSize(composition, size, placement)
        val x = (size.width - pictureWidth) * fraction(placement.alignment.horizontal, placement.direction)
        val y = (size.height - pictureHeight) * fraction(placement.alignment.vertical)
        Thorvg.locked {
            val picture = tvg_animation_get_picture(composition.animation)
            tvg_animation_set_frame(composition.animation, frame)
            tvg_picture_set_size(picture, pictureWidth, pictureHeight)
            tvg_paint_translate(picture, x, y)
            tvg_canvas_add(canvas, picture)
            tvg_canvas_update(canvas)
            tvg_canvas_draw(canvas, true)
            tvg_canvas_sync(canvas)
            // (the animation keeps its own reference: the picture stays)
            tvg_canvas_remove(canvas, picture)
        }
        show(size.width, size.height, target.reinterpret<ByteVar>().readBytes(size.width * size.height * 4))
    }

    private fun show(width: Int, height: Int, rgba: ByteArray) {
        pixels = rgba
        this.width = width
        this.height = height
        renders++
        image.update(width, height, rgba)
    }

    /** The canvas aimed at native memory of [size] (straight RGBA), made again only when the size changes. */
    private fun target(size: IntSize): CPointer<UIntVar> {
        buffer?.takeIf { size == bufferSize }?.let { return it }
        val canvas = canvas ?: Thorvg.locked { tvg_swcanvas_create(TVG_ENGINE_OPTION_DEFAULT) }.also { canvas = it }
        buffer?.let { nativeHeap.free(it.rawValue) }
        val memory = nativeHeap.allocArray<UIntVar>(size.width * size.height)
        Thorvg.locked {
            tvg_swcanvas_set_target(canvas, memory, size.width.toUInt(), size.width.toUInt(), size.height.toUInt(), TVG_COLORSPACE_ABGR8888S)
        }
        buffer = memory
        bufferSize = size
        return memory
    }

    override fun onRemembered() {}

    override fun onForgotten() = release()

    override fun onAbandoned() = release()

    private fun release() {
        canvas?.let { Thorvg.locked { tvg_canvas_destroy(it) } }
        canvas = null
        buffer?.let { nativeHeap.free(it.rawValue) }
        buffer = null
        image.close()
    }
}

/** The picture's size in the image's [size], as [Placement.contentScale] says. */
private fun pictureSize(composition: LottieComposition, size: IntSize, placement: Placement): Pair<Float, Float> {
    val width = composition.size.width.coerceAtLeast(1f)
    val height = composition.size.height.coerceAtLeast(1f)
    return when (placement.contentScale) {
        ContentScale.Fit -> min(size.width / width, size.height / height).let { width * it to height * it }
        ContentScale.Crop -> max(size.width / width, size.height / height).let { width * it to height * it }
        ContentScale.FillBounds -> size.width.toFloat() to size.height.toFloat()
        ContentScale.None -> width * placement.density to height * placement.density
    }
}

/** Where along the free width the picture goes: 0 at the left, 1 at the right. */
private fun fraction(horizontal: Alignment.Horizontal, direction: LayoutDirection): Float {
    val start = if (direction == LayoutDirection.Rtl) 1f else 0f
    return when (horizontal) {
        AbsoluteAlignment.Left -> 0f
        AbsoluteAlignment.Right -> 1f
        Alignment.Start -> start
        Alignment.End -> 1f - start
        else -> 0.5f
    }
}

/** Where along the free height the picture goes: 0 at the top, 1 at the bottom. */
private fun fraction(vertical: Alignment.Vertical): Float = when (vertical) {
    Alignment.Top -> 0f
    Alignment.Bottom -> 1f
    else -> 0.5f
}
