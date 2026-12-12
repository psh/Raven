package raven.compose.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.AnimationSpec
import raven.compose.animation.core.Spring
import raven.compose.animation.core.VisibilityThreshold
import raven.compose.animation.core.spring
import raven.compose.animation.core.tween
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.clipToBounds
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.dp

// AnimatedContent and Crossfade (spec section 6, Animation): each target still showing is an
// AnimatedVisibility of its own, keyed, in one Box; the Box's size can be animated between them.

/**
 * How the laid-out size goes from the old content's to the new one's, as Compose's: animated with
 * the spec [sizeAnimationSpec] gives for the two sizes, the content clipped to it while [clip].
 */
public class SizeTransform(
    public val clip: Boolean = true,
    public val sizeAnimationSpec: (initialSize: IntSize, targetSize: IntSize) -> AnimationSpec<IntSize> = { _, _ -> DefaultSizeTransformSpec },
)

private val DefaultSizeTransformSpec: AnimationSpec<IntSize> = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntSize.VisibilityThreshold)

/**
 * How [AnimatedContent] goes from one content to the next, as Compose's: the new one enters with
 * [targetContentEnter], the old ones exit with [initialContentExit], and the size goes by
 * [sizeTransform] (none: the Box is as big as what it holds). [targetContentZIndex] is taken and
 * ignored: the newest content is drawn on top.
 */
public class ContentTransform(
    public val targetContentEnter: EnterTransition,
    public val initialContentExit: ExitTransition,
    public val targetContentZIndex: Float = 0f,
    sizeTransform: SizeTransform? = SizeTransform(),
) {
    public var sizeTransform: SizeTransform? = sizeTransform
        internal set
}

/** This enter with [exit]: a [ContentTransform], as Compose's. */
public infix fun EnterTransition.togetherWith(exit: ExitTransition): ContentTransform = ContentTransform(this, exit)

/** This transform with [sizeTransform] (null: none), as Compose's. */
public infix fun ContentTransform.using(sizeTransform: SizeTransform?): ContentTransform = apply { this.sizeTransform = sizeTransform }

/** What [AnimatedContent]'s `transitionSpec` runs in: the state left and the state arrived at. */
public interface AnimatedContentTransitionScope<S> {
    public val initialState: S
    public val targetState: S

    /** Which way content slides into or out of the container. Start and End follow left to right. */
    public enum class SlideDirection { Left, Right, Up, Down, Start, End }

    /**
     * Slides the new content in from beyond the container's edge, towards [towards], as Compose's;
     * [initialOffset] is given the content's size along the slide. Raven measures the slide by the
     * content's size, which is the container's unless a size transform is running.
     */
    public fun slideIntoContainer(
        towards: SlideDirection,
        animationSpec: AnimationSpec<IntOffset> = spring(visibilityThreshold = IntOffset.VisibilityThreshold),
        initialOffset: (offsetForFullSlide: Int) -> Int = { it },
    ): EnterTransition = slideIn(animationSpec) { size ->
        when (towards) {
            SlideDirection.Left, SlideDirection.Start -> IntOffset(initialOffset(size.width), 0)
            SlideDirection.Right, SlideDirection.End -> IntOffset(-initialOffset(size.width), 0)
            SlideDirection.Up -> IntOffset(0, initialOffset(size.height))
            SlideDirection.Down -> IntOffset(0, -initialOffset(size.height))
        }
    }

    /** Slides the old content out beyond the container's edge, towards [towards], as Compose's. */
    public fun slideOutOfContainer(
        towards: SlideDirection,
        animationSpec: AnimationSpec<IntOffset> = spring(visibilityThreshold = IntOffset.VisibilityThreshold),
        targetOffset: (offsetForFullSlide: Int) -> Int = { it },
    ): ExitTransition = slideOut(animationSpec) { size ->
        when (towards) {
            SlideDirection.Left, SlideDirection.Start -> IntOffset(-targetOffset(size.width), 0)
            SlideDirection.Right, SlideDirection.End -> IntOffset(targetOffset(size.width), 0)
            SlideDirection.Up -> IntOffset(0, -targetOffset(size.height))
            SlideDirection.Down -> IntOffset(0, targetOffset(size.height))
        }
    }

    /** This transform with [sizeTransform], as Compose's scope offers it. */
    public infix fun ContentTransform.using(sizeTransform: SizeTransform?): ContentTransform = apply { this.sizeTransform = sizeTransform }
}

private class TransitionScope<S>(override val initialState: S, override val targetState: S) : AnimatedContentTransitionScope<S>

/** What [AnimatedContent]'s content is composed in, as Compose's: an [AnimatedVisibilityScope]. */
public interface AnimatedContentScope : AnimatedVisibilityScope

private object ContentScope : AnimatedContentScope

/** Compose's default: the new content fades and grows in a little after the old fades out. */
private fun defaultTransform(): ContentTransform =
    (fadeIn(tween(220, delayMillis = 90)) + scaleIn(tween(220, delayMillis = 90), initialScale = 0.92f)) togetherWith fadeOut(tween(90))

/** One content of an [AnimatedContent]: its key, the state it shows, and how it comes and goes. */
private class ContentSlot<S>(val key: Any?, state: S, val animateFirst: Boolean, enter: EnterTransition) {
    var state by mutableStateOf(state)
    var enter by mutableStateOf(enter)
    var exit by mutableStateOf(ExitTransition.None)
    var size by mutableStateOf(IntSize(0, 0))
}

/** The contents still showing, the one targeted, and the laid-out size while it is animated. */
private class ContentHolder<S>(target: S, key: Any?) {
    val slots = mutableStateListOf(ContentSlot(key, target, animateFirst = false, enter = EnterTransition.None))
    var targetKey by mutableStateOf(key)
    var target: S = target
    var transitions by mutableStateOf(0)
    var sizeTransform: SizeTransform? = null
    // The size held from a change of target until its animation starts, then the animated one.
    var heldSize by mutableStateOf<IntSize?>(null)
    var animating by mutableStateOf(false)
    val width = Animatable(0f)
    val height = Animatable(0f)

    /** The size shown now: animated, held, or the targeted content's. */
    fun shownSize(): IntSize = when {
        animating -> IntSize(width.value.toInt(), height.value.toInt())
        heldSize != null -> heldSize!!
        else -> slots.firstOrNull { it.key == targetKey }?.size ?: IntSize(0, 0)
    }
}

/**
 * Shows [content] for [targetState], as Compose's `AnimatedContent`: when the target changes (by
 * [contentKey]), [transitionSpec] says how the new content enters and the old exits, both on
 * [AnimatedVisibility]'s machinery, and how the size goes. Each content still showing stays
 * composed in its own keyed child of one Box, aligned by [contentAlignment]; one that exits takes
 * no input and is removed once gone, and a target that comes back mid-exit turns round.
 */
@Composable
public fun <S> AnimatedContent(
    targetState: S,
    modifier: Modifier = Modifier,
    transitionSpec: AnimatedContentTransitionScope<S>.() -> ContentTransform = { defaultTransform() },
    contentAlignment: Alignment = Alignment.TopStart,
    label: String = "AnimatedContent",
    contentKey: (targetState: S) -> Any? = { it },
    content: @Composable AnimatedContentScope.(targetState: S) -> Unit,
) {
    val key = contentKey(targetState)
    val holder = remember { ContentHolder(targetState, key) }
    if (key != holder.targetKey) {
        val transform = TransitionScope(holder.target, targetState).transitionSpec()
        // what is shown now is where a size transform starts
        holder.heldSize = if (transform.sizeTransform != null) holder.shownSize() else null
        holder.slots.forEach { if (it.key != key) it.exit = transform.initialContentExit }
        val back = holder.slots.firstOrNull { it.key == key }
        if (back != null) {
            back.state = targetState
            back.enter = transform.targetContentEnter
        } else {
            holder.slots += ContentSlot(key, targetState, animateFirst = true, enter = transform.targetContentEnter)
        }
        holder.targetKey = key
        holder.target = targetState
        holder.sizeTransform = transform.sizeTransform
        holder.transitions++
    } else if (holder.target != targetState) {
        // the same content (by key) with a new state: shown at once
        holder.target = targetState
        holder.slots.firstOrNull { it.key == key }?.state = targetState
    }

    LaunchedEffect(holder.transitions) {
        if (holder.transitions == 0) return@LaunchedEffect
        val sizeTransform = holder.sizeTransform
        val from = holder.heldSize
        if (sizeTransform == null || from == null) {
            holder.animating = false
            return@LaunchedEffect
        }
        holder.width.snapTo(from.width.toFloat())
        holder.height.snapTo(from.height.toFloat())
        holder.animating = true
        holder.heldSize = null
        val slot = holder.slots.firstOrNull { it.key == holder.targetKey }
        // the new content's size, once it is measured
        repeat(4) { if (slot == null || slot.size.width > 0 || slot.size.height > 0) return@repeat; withFrameNanos { } }
        val to = slot?.size ?: from
        val spec = sizeTransform.sizeAnimationSpec(from, to).forFloat()
        coroutineScope {
            launch { holder.width.animateTo(to.width.toFloat(), spec) }
            launch { holder.height.animateTo(to.height.toFloat(), spec) }
        }
        holder.animating = false
    }

    val sized = holder.animating || holder.heldSize != null
    val size = if (sized) holder.shownSize() else null
    Box(
        modifier
            .then(if (size != null) Modifier.size(size.width.coerceAtLeast(0).dp, size.height.coerceAtLeast(0).dp) else Modifier)
            .then(if (sized && holder.sizeTransform?.clip != false) Modifier.clipToBounds() else Modifier),
        contentAlignment = contentAlignment,
    ) {
        holder.slots.toList().forEach { slot ->
            key(slot.key) {
                AnimatedVisibilitySlot(
                    visible = slot.key == holder.targetKey,
                    modifier = Modifier,
                    enter = slot.enter,
                    exit = slot.exit,
                    animateFirst = slot.animateFirst,
                    onSize = { slot.size = it },
                    onExited = { holder.slots.remove(slot) },
                ) { ContentScope.content(slot.state) }
            }
        }
    }
}

/**
 * Fades from one content to the next as [targetState] changes, as Compose's: [AnimatedContent]
 * with a fade in and out by [animationSpec] and no size transform.
 */
@Composable
public fun <T> Crossfade(
    targetState: T,
    modifier: Modifier = Modifier,
    animationSpec: AnimationSpec<Float> = tween(),
    label: String = "Crossfade",
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState,
        modifier,
        transitionSpec = { fadeIn(animationSpec) togetherWith fadeOut(animationSpec) using null },
        label = label,
    ) { content(it) }
}
