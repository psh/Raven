package raven.compose.animation

import androidx.compose.runtime.Immutable
import raven.compose.animation.core.AnimationSpec
import raven.compose.animation.core.Spring
import raven.compose.animation.core.SpringSpec
import raven.compose.animation.core.TweenSpec
import raven.compose.animation.core.spring
import raven.compose.ui.Alignment
import raven.compose.ui.graphics.TransformOrigin
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize

// Enter and exit transitions (section 8): what AnimatedVisibility animates, each part with its own
// spec, over compose-raven's animations, Raven's render transform and opacity.

/** A fade: to or from [alpha]. */
internal data class Fade(val alpha: Float, val spec: AnimationSpec<Float>)

/** A slide: to or from [offset] of the content's size, in dp. */
internal data class Slide(val offset: (IntSize) -> IntOffset, val spec: AnimationSpec<IntOffset>)

/** A scale: to or from [scale], about [origin]. */
internal data class Scale(val scale: Float, val origin: TransformOrigin, val spec: AnimationSpec<Float>)

/** A change of the laid-out size: to or from [size] of the full one, the content aligned in it by [alignment]. */
internal data class ChangeSize(val alignment: Alignment, val size: (IntSize) -> IntSize, val clip: Boolean, val spec: AnimationSpec<IntSize>)

/** The parts of a transition, each set by the first given in a `+`. */
internal data class TransitionData(
    val fade: Fade? = null,
    val slide: Slide? = null,
    val scale: Scale? = null,
    val changeSize: ChangeSize? = null,
) {
    operator fun plus(other: TransitionData): TransitionData =
        TransitionData(fade ?: other.fade, slide ?: other.slide, scale ?: other.scale, changeSize ?: other.changeSize)
}

/**
 * How [AnimatedVisibility]'s content arrives, as Compose's: fades, slides, scales and expansions,
 * each with its own spec, combined with `+` (the first given of each kind counts).
 */
@Immutable
public class EnterTransition internal constructor(internal val data: TransitionData) {
    public operator fun plus(enter: EnterTransition): EnterTransition = EnterTransition(data + enter.data)

    override fun equals(other: Any?): Boolean = other is EnterTransition && other.data == data
    override fun hashCode(): Int = data.hashCode()
    override fun toString(): String = "EnterTransition($data)"

    public companion object {
        /** The content appears at once. */
        public val None: EnterTransition = EnterTransition(TransitionData())
    }
}

/** How [AnimatedVisibility]'s content leaves, as Compose's; it is removed once the exit ends. */
@Immutable
public class ExitTransition internal constructor(internal val data: TransitionData) {
    public operator fun plus(exit: ExitTransition): ExitTransition = ExitTransition(data + exit.data)

    override fun equals(other: Any?): Boolean = other is ExitTransition && other.data == data
    override fun hashCode(): Int = data.hashCode()
    override fun toString(): String = "ExitTransition($data)"

    public companion object {
        /** The content is removed at once. */
        public val None: ExitTransition = ExitTransition(TransitionData())
    }
}

private val DefaultFadeSpec: AnimationSpec<Float> = spring(stiffness = Spring.StiffnessMediumLow)
private val DefaultSlideSpec: AnimationSpec<IntOffset> = spring(stiffness = Spring.StiffnessMediumLow)
private val DefaultSizeSpec: AnimationSpec<IntSize> = spring(stiffness = Spring.StiffnessMediumLow)

/** Fades the content in from [initialAlpha]. */
public fun fadeIn(animationSpec: AnimationSpec<Float> = DefaultFadeSpec, initialAlpha: Float = 0f): EnterTransition =
    EnterTransition(TransitionData(fade = Fade(initialAlpha, animationSpec)))

/** Fades the content out to [targetAlpha]. */
public fun fadeOut(animationSpec: AnimationSpec<Float> = DefaultFadeSpec, targetAlpha: Float = 0f): ExitTransition {
    require(targetAlpha in 0f..1f) { "targetAlpha must be between 0 and 1, not $targetAlpha" }
    return ExitTransition(TransitionData(fade = Fade(targetAlpha, animationSpec)))
}

/** Slides the content in from [initialOffset], given its size, in dp. */
public fun slideIn(animationSpec: AnimationSpec<IntOffset> = DefaultSlideSpec, initialOffset: (fullSize: IntSize) -> IntOffset): EnterTransition =
    EnterTransition(TransitionData(slide = Slide(initialOffset, animationSpec)))

/** Slides the content out to [targetOffset], given its size, in dp. */
public fun slideOut(animationSpec: AnimationSpec<IntOffset> = DefaultSlideSpec, targetOffset: (fullSize: IntSize) -> IntOffset): ExitTransition =
    ExitTransition(TransitionData(slide = Slide(targetOffset, animationSpec)))

/** Slides the content in from [initialOffsetX] of its width: from the left by half of it by default. */
public fun slideInHorizontally(animationSpec: AnimationSpec<IntOffset> = DefaultSlideSpec, initialOffsetX: (fullWidth: Int) -> Int = { -it / 2 }): EnterTransition =
    slideIn(animationSpec) { IntOffset(initialOffsetX(it.width), 0) }

/** Slides the content in from [initialOffsetY] of its height: from above by half of it by default. */
public fun slideInVertically(animationSpec: AnimationSpec<IntOffset> = DefaultSlideSpec, initialOffsetY: (fullHeight: Int) -> Int = { -it / 2 }): EnterTransition =
    slideIn(animationSpec) { IntOffset(0, initialOffsetY(it.height)) }

/** Slides the content out to [targetOffsetX] of its width. */
public fun slideOutHorizontally(animationSpec: AnimationSpec<IntOffset> = DefaultSlideSpec, targetOffsetX: (fullWidth: Int) -> Int = { -it / 2 }): ExitTransition =
    slideOut(animationSpec) { IntOffset(targetOffsetX(it.width), 0) }

/** Slides the content out to [targetOffsetY] of its height. */
public fun slideOutVertically(animationSpec: AnimationSpec<IntOffset> = DefaultSlideSpec, targetOffsetY: (fullHeight: Int) -> Int = { -it / 2 }): ExitTransition =
    slideOut(animationSpec) { IntOffset(0, targetOffsetY(it.height)) }

/** Scales the content in from [initialScale], about [transformOrigin]. */
public fun scaleIn(animationSpec: AnimationSpec<Float> = DefaultFadeSpec, initialScale: Float = 0f, transformOrigin: TransformOrigin = TransformOrigin.Center): EnterTransition =
    EnterTransition(TransitionData(scale = Scale(initialScale, transformOrigin, animationSpec)))

/** Scales the content out to [targetScale], about [transformOrigin]. */
public fun scaleOut(animationSpec: AnimationSpec<Float> = DefaultFadeSpec, targetScale: Float = 0f, transformOrigin: TransformOrigin = TransformOrigin.Center): ExitTransition =
    ExitTransition(TransitionData(scale = Scale(targetScale, transformOrigin, animationSpec)))

/**
 * Grows the laid-out size from [initialSize] of the full one, clipping the content with [clip], which
 * is aligned by [expandFrom] in what is shown: what is around it moves with it.
 */
public fun expandIn(
    animationSpec: AnimationSpec<IntSize> = DefaultSizeSpec,
    expandFrom: Alignment = Alignment.BottomEnd,
    clip: Boolean = true,
    initialSize: (fullSize: IntSize) -> IntSize = { IntSize(0, 0) },
): EnterTransition = EnterTransition(TransitionData(changeSize = ChangeSize(expandFrom, initialSize, clip, animationSpec)))

/** Shrinks the laid-out size to [targetSize] of the full one, the content aligned by [shrinkTowards]. */
public fun shrinkOut(
    animationSpec: AnimationSpec<IntSize> = DefaultSizeSpec,
    shrinkTowards: Alignment = Alignment.BottomEnd,
    clip: Boolean = true,
    targetSize: (fullSize: IntSize) -> IntSize = { IntSize(0, 0) },
): ExitTransition = ExitTransition(TransitionData(changeSize = ChangeSize(shrinkTowards, targetSize, clip, animationSpec)))

/** [expandIn] along the width only, from [initialWidth]. */
public fun expandHorizontally(
    animationSpec: AnimationSpec<IntSize> = DefaultSizeSpec,
    expandFrom: Alignment.Horizontal = Alignment.End,
    clip: Boolean = true,
    initialWidth: (fullWidth: Int) -> Int = { 0 },
): EnterTransition = expandIn(animationSpec, alignmentOf(expandFrom, Alignment.CenterVertically), clip) { IntSize(initialWidth(it.width), it.height) }

/** [expandIn] along the height only, from [initialHeight]. */
public fun expandVertically(
    animationSpec: AnimationSpec<IntSize> = DefaultSizeSpec,
    expandFrom: Alignment.Vertical = Alignment.Bottom,
    clip: Boolean = true,
    initialHeight: (fullHeight: Int) -> Int = { 0 },
): EnterTransition = expandIn(animationSpec, alignmentOf(Alignment.CenterHorizontally, expandFrom), clip) { IntSize(it.width, initialHeight(it.height)) }

/** [shrinkOut] along the width only, to [targetWidth]. */
public fun shrinkHorizontally(
    animationSpec: AnimationSpec<IntSize> = DefaultSizeSpec,
    shrinkTowards: Alignment.Horizontal = Alignment.End,
    clip: Boolean = true,
    targetWidth: (fullWidth: Int) -> Int = { 0 },
): ExitTransition = shrinkOut(animationSpec, alignmentOf(shrinkTowards, Alignment.CenterVertically), clip) { IntSize(targetWidth(it.width), it.height) }

/** [shrinkOut] along the height only, to [targetHeight]. */
public fun shrinkVertically(
    animationSpec: AnimationSpec<IntSize> = DefaultSizeSpec,
    shrinkTowards: Alignment.Vertical = Alignment.Bottom,
    clip: Boolean = true,
    targetHeight: (fullHeight: Int) -> Int = { 0 },
): ExitTransition = shrinkOut(animationSpec, alignmentOf(Alignment.CenterHorizontally, shrinkTowards), clip) { IntSize(it.width, targetHeight(it.height)) }

private fun alignmentOf(horizontal: Alignment.Horizontal, vertical: Alignment.Vertical): Alignment = listOf(
    Alignment.TopStart, Alignment.TopCenter, Alignment.TopEnd,
    Alignment.CenterStart, Alignment.Center, Alignment.CenterEnd,
    Alignment.BottomStart, Alignment.BottomCenter, Alignment.BottomEnd,
).first { it.horizontal.toString() == horizontal.toString() && it.vertical.toString() == vertical.toString() }

/** A spec of another type, for animating one float of it: a spring stays a spring, a tween a tween. */
@Suppress("UNCHECKED_CAST")
internal fun AnimationSpec<*>.forFloat(): AnimationSpec<Float> = when (this) {
    is SpringSpec<*> -> SpringSpec(dampingRatio, stiffness, null)
    is TweenSpec<*> -> this as AnimationSpec<Float>
    else -> spring()
}
