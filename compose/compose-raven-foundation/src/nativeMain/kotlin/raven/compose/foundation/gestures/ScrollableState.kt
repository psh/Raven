package raven.compose.foundation.gestures

import raven.compose.animation.core.AnimationSpec
import raven.compose.foundation.ScrollState
import raven.compose.foundation.lazy.LazyListState
import raven.compose.foundation.lazy.grid.LazyGridState

/**
 * What can be scrolled, as Compose's: [ScrollState], [LazyListState] and [LazyGridState]. Each reads
 * its scroll box once a frame, so these follow the user's scrolling and the box's glide.
 */
public interface ScrollableState {
    /** True while the box glides towards where it was sent, or the user's wheel or finger moves it. */
    public val isScrollInProgress: Boolean

    /** Whether it can scroll further towards the end. */
    public val canScrollForward: Boolean

    /** Whether it can scroll back towards the start. */
    public val canScrollBackward: Boolean

    /** Scrolls by [delta] dp at once, as far as the content allows, and returns how far it went. */
    public fun dispatchRawDelta(delta: Float): Float
}

/** Scrolls by [value] dp at once, as far as the content allows, and returns how far it went. */
public suspend fun ScrollableState.scrollBy(value: Float): Float = dispatchRawDelta(value)

/**
 * Scrolls by [value] dp with the box's glide, as the wheel does, and returns how far it went once
 * the glide settles. Raven's spring glides, so [animationSpec] is taken and ignored.
 */
@Suppress("UNUSED_PARAMETER")
public suspend fun ScrollableState.animateScrollBy(value: Float, animationSpec: AnimationSpec<Float>? = null): Float = when (this) {
    is ScrollState -> animateScrollBy(value)
    is LazyListState -> animateScrollBy(value)
    is LazyGridState -> animateScrollBy(value)
    else -> dispatchRawDelta(value)
}
