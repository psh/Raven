@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.animation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.AnimationSpec
import raven.compose.animation.core.RavenAnimation
import raven.compose.animation.core.Spring
import raven.compose.animation.core.VisibilityThreshold
import raven.compose.animation.core.spring
import raven.compose.ui.Alignment
import raven.compose.ui.AnimateContentSizeElement
import raven.compose.ui.ContentSizeAnimation
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.composed
import raven.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Animates the size of what follows it in the chain when that changes, as Compose's: a size layer,
 * clipping, whose size goes from the old content size to the new with [animationSpec], so what is
 * around it moves with it. Its place in the chain decides what animates: padding before it is
 * outside the animation, padding after it inside. The first layout doesn't animate; a change
 * mid-way turns round from where the size is. [finishedListener] hears each animation that ends,
 * with the size it started from and the one it reached. With [alignment] at its default, the
 * content fills the animated size, so content that fills its parent still does; any other
 * alignment places the content at its own size, clipped, as Compose does (section 12).
 */
public fun Modifier.animateContentSize(
    animationSpec: AnimationSpec<IntSize> = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = IntSize.VisibilityThreshold),
    alignment: Alignment = Alignment.TopStart,
    finishedListener: ((initialValue: IntSize, targetValue: IntSize) -> Unit)? = null,
): Modifier = composed {
    val state = remember { ContentSizeState() }
    state.spec = animationSpec.forFloat()
    state.finishedListener = finishedListener
    LaunchedEffect(state) {
        snapshotFlow { state.target }.filterNotNull().collectLatest { state.animateTo(it) }
    }
    Modifier.then(AnimateContentSizeElement(state, alignment.takeIf { it != Alignment.TopStart }))
}

/** [animateContentSize] with only a listener, as Compose's older form. */
public fun Modifier.animateContentSize(
    animationSpec: AnimationSpec<IntSize>,
    finishedListener: ((initialValue: IntSize, targetValue: IntSize) -> Unit)?,
): Modifier = animateContentSize(animationSpec, Alignment.TopStart, finishedListener)

/** Where an [animateContentSize] layer's size is: at rest, held at a change, or animated. */
private class ContentSizeState : ContentSizeAnimation {
    var spec: AnimationSpec<Float> = spring()
    var finishedListener: ((IntSize, IntSize) -> Unit)? = null
    // The content size last seen, and the size the layer rests at (null before the first layout).
    private var content: IntSize? = null
    private var settled: IntSize? = null
    var target by mutableStateOf<IntSize?>(null)
    // From a change until its animation starts: the size shown before it, so nothing jumps.
    private var held by mutableStateOf<IntSize?>(null)
    private var animating by mutableStateOf(false)
    private val width = Animatable(0f)
    private val height = Animatable(0f)

    override fun contentSize(width: Float, height: Float) {
        val size = IntSize(width.roundToInt(), height.roundToInt())
        if (size == content) return
        val first = content == null
        content = size
        if (first) {
            settled = size
            return
        }
        if (!RavenAnimation.enabled) {
            settled = size
            return
        }
        if (!animating) held = settled
        target = size
    }

    override val shownWidth: Float get() = shown()?.width?.toFloat() ?: -1f
    override val shownHeight: Float get() = shown()?.height?.toFloat() ?: -1f
    // (a running animation doesn't count, as no frame awaiter does: only a size held for one to start)
    override val isMoving: Boolean get() = held != null

    private fun shown(): IntSize? = when {
        animating -> IntSize(width.value.roundToInt(), height.value.roundToInt())
        else -> held
    }

    suspend fun animateTo(to: IntSize) {
        val from = shown() ?: settled ?: to
        if (!animating) {
            width.snapTo(from.width.toFloat())
            height.snapTo(from.height.toFloat())
        }
        animating = true
        held = null
        coroutineScope {
            launch { width.animateTo(to.width.toFloat(), spec) }
            launch { height.animateTo(to.height.toFloat(), spec) }
        }
        animating = false
        settled = to
        target = null
        finishedListener?.invoke(from, to)
    }
}
