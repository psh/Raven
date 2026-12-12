@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_desired_size
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.AnimationSpec
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.size
import raven.compose.ui.Alignment
import raven.compose.ui.ChildKind
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.RavenWidget
import raven.compose.ui.RenderTransformElement
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.alpha
import raven.compose.ui.bind
import raven.compose.ui.clipToBounds
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * What [AnimatedVisibility]'s content, and [AnimatedContent]'s, is composed in, as Compose's.
 * Compose's `transition` and `Modifier.animateEnterExit` are not offered (section 12).
 */
public interface AnimatedVisibilityScope

private object VisibilityScope : AnimatedVisibilityScope

/**
 * Shows [content] while [visible], as Compose's `AnimatedVisibility`: it arrives with [enter] and
 * leaves with [exit], each part (fade, slide, scale, size) animated with its own spec on
 * compose-raven's frame clock, then is removed. Content visible from the start shows at once. A
 * flip of [visible] mid-way turns the animations round from where they are. While it exits, the
 * content stays composed and laid out but takes no input.
 */
@Composable
public fun AnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn() + expandIn(),
    exit: ExitTransition = shrinkOut() + fadeOut(),
    label: String = "AnimatedVisibility",
    content: @Composable AnimatedVisibilityScope.() -> Unit,
) {
    AnimatedVisibilitySlot(visible, modifier, enter, exit, animateFirst = false, onSize = {}, onExited = {}) { VisibilityScope.content() }
}

/**
 * [AnimatedVisibility]'s body, also each of [AnimatedContent]'s contents: with [animateFirst],
 * content visible from the start enters (a new target); [onSize] hears the content's size and
 * [onExited] that an exit ended.
 */
@Composable
internal fun AnimatedVisibilitySlot(
    visible: Boolean,
    modifier: Modifier,
    enter: EnterTransition,
    exit: ExitTransition,
    animateFirst: Boolean,
    onSize: (IntSize) -> Unit,
    onExited: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = remember { VisibilityState(visible, animateFirst) }
    val currentEnter by rememberUpdatedState(enter.data)
    val currentExit by rememberUpdatedState(exit.data)
    val currentOnExited by rememberUpdatedState(onExited)
    LaunchedEffect(visible) {
        if (visible) state.enter(currentEnter) else if (state.exit(currentExit)) currentOnExited()
    }
    if (!state.shown) return
    val data = if (state.exiting) currentExit else currentEnter
    val full = state.size
    val origin = data.scale?.origin
    val sized = state.sizing
    Box(
        modifier
            .then(if (sized) Modifier.size(state.width.value.coerceAtLeast(0f).dp, state.height.value.coerceAtLeast(0f).dp) else Modifier)
            .then(if (sized && data.changeSize?.clip != false) Modifier.clipToBounds() else Modifier)
            // (a spring can overshoot a little past either end)
            .alpha(if (state.waiting) 0f else state.alpha.value.coerceIn(0f, 1f))
            .then(
                RenderTransformElement(
                    state.x.value, state.y.value, state.scale.value, state.scale.value,
                    (origin?.pivotFractionX ?: 0.5f) * full.width, (origin?.pivotFractionY ?: 0.5f) * full.height,
                ),
            ),
        contentAlignment = data.changeSize?.alignment ?: Alignment.TopStart,
    ) {
        MeasuredBox({ state.size = it; onSize(it) }) { content() }
        // Exiting: what is drawn takes no input.
        if (state.exiting) Box(Modifier.fillMaxSize().pointerInput(Unit) {}) {}
    }
}

/** What an [AnimatedVisibility] shows and where each of its animated values is. */
private class VisibilityState(visible: Boolean, animateFirst: Boolean) {
    var shown by mutableStateOf(visible)
    var exiting by mutableStateOf(false)
    // A first appearance that animates: hidden from the start until its starting values are set.
    private var pendingFirst = visible && animateFirst
    // Entering before the content's size is known: hidden until it is.
    var waiting by mutableStateOf(pendingFirst)
    // The laid-out size is animated (an expand or a shrink running, or done but not yet given back).
    var sizing by mutableStateOf(false)
    var size by mutableStateOf(IntSize(0, 0))
    val alpha = Animatable(1f)
    val x = Animatable(0f)
    val y = Animatable(0f)
    val scale = Animatable(1f)
    val width = Animatable(0f)
    val height = Animatable(0f)
    // Whether the content has been anywhere but in place since it was composed: a first appearance doesn't animate.
    private var moved = !visible || animateFirst

    private val atRest: Boolean
        get() = alpha.value == 1f && x.value == 0f && y.value == 0f && scale.value == 1f && !sizing

    suspend fun enter(data: TransitionData) {
        shown = true
        exiting = false
        if (!moved) return
        if (atRest && (!waiting || pendingFirst)) {
            // From nothing: the starting values, once the content's size is known.
            pendingFirst = false
            waiting = true
            awaitSize()
            data.fade?.let { alpha.snapTo(it.alpha) }
            data.slide?.let { s -> s.offset(size).let { x.snapTo(it.x.toFloat()); y.snapTo(it.y.toFloat()) } }
            data.scale?.let { scale.snapTo(it.scale) }
            data.changeSize?.let { c -> c.size(size).let { width.snapTo(it.width.toFloat()); height.snapTo(it.height.toFloat()) }; sizing = true }
            waiting = false
        }
        animateAll(alpha = 1f, offset = IntOffset(0, 0), scale = 1f, size = size, data = data)
        sizing = false
    }

    /** Exits; true once the content is gone, false when it wasn't showing. */
    suspend fun exit(data: TransitionData): Boolean {
        if (!shown) return false
        moved = true
        exiting = true
        if (data.changeSize != null && !sizing) {
            width.snapTo(size.width.toFloat())
            height.snapTo(size.height.toFloat())
            sizing = true
        }
        animateAll(
            alpha = data.fade?.alpha ?: alpha.value,
            offset = data.slide?.offset?.invoke(size) ?: IntOffset(x.value.roundToInt(), y.value.roundToInt()),
            scale = data.scale?.scale ?: scale.value,
            size = data.changeSize?.size?.invoke(size) ?: size,
            data = data,
        )
        shown = false
        exiting = false
        sizing = false
        alpha.snapTo(1f)
        x.snapTo(0f)
        y.snapTo(0f)
        scale.snapTo(1f)
        return true
    }

    /**
     * Animates each value that isn't at its target with its part's spec (one not in [data] goes back
     * with a default spring), together; a value already there isn't animated.
     */
    private suspend fun animateAll(alpha: Float, offset: IntOffset, scale: Float, size: IntSize, data: TransitionData) = coroutineScope {
        fun Animatable<Float>.to(target: Float, spec: AnimationSpec<Float>) {
            if (value != target || isRunning) launch { animateTo(target, spec) }
        }
        this@VisibilityState.alpha.to(alpha, data.fade?.spec ?: DefaultSpec)
        x.to(offset.x.toFloat(), data.slide?.spec?.forFloat() ?: DefaultSpec)
        y.to(offset.y.toFloat(), data.slide?.spec?.forFloat() ?: DefaultSpec)
        this@VisibilityState.scale.to(scale, data.scale?.spec ?: DefaultSpec)
        if (sizing) {
            width.to(size.width.toFloat(), data.changeSize?.spec?.forFloat() ?: DefaultSpec)
            height.to(size.height.toFloat(), data.changeSize?.spec?.forFloat() ?: DefaultSpec)
        }
    }

    /** Waits a few frames at most for the content to be measured. */
    private suspend fun awaitSize() {
        repeat(MAX_MEASURE_FRAMES) {
            if (size.width > 0 || size.height > 0) return
            withFrameNanos { }
        }
    }
}

private val DefaultSpec: AnimationSpec<Float> = raven.compose.animation.core.spring()

private const val MAX_MEASURE_FRAMES = 4

private val MeasuredWidget = WidgetDescriptor("AnimatedVisibilityContent", R_WIDGET_OVERLAY, ChildKind.Many)

/** A Box whose desired size (its content's) is reported to [onSize] once a frame, as it changes. */
@Composable
private fun MeasuredBox(onSize: (IntSize) -> Unit, content: @Composable () -> Unit) {
    val follower = remember { SizeFollower() }
    follower.onSize = onSize
    RavenWidget(MeasuredWidget, Modifier, {
        bind(PanelLayout.Box)
        bind(follower)
    }) { content() }
}

private class SizeFollower : WidgetFollower {
    var onSize: (IntSize) -> Unit = {}
    private var last = IntSize(-1, -1)

    private fun desired(widget: Rid): IntSize = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_get_desired_size(widget, w.ptr, h.ptr)
        IntSize(w.value.roundToInt(), h.value.roundToInt())
    }

    override fun attach(widget: Rid) {}

    override fun follow(widget: Rid) {
        val size = desired(widget)
        if (size != last) {
            last = size
            onSize(size)
        }
    }

    override fun isSettling(widget: Rid): Boolean = desired(widget) != last

    override fun detach(widget: Rid) {}
}
