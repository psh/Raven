package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.currentCoroutineContext
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rlist_view_scroll_to_item
import raven.cinterop.Rscroll_box_animate_offset
import raven.cinterop.Rscroll_box_get_drawn_offset
import raven.cinterop.Rscroll_box_get_offset
import raven.cinterop.Rscroll_box_jump_to_offset
import raven.cinterop.Rscroll_box_scroll_to_end
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_child_count
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_is_valid
import raven.compose.foundation.lazy.LazyListState
import raven.compose.ui.ScrollsToIndex
import raven.compose.ui.WidgetFollower
import raven.compose.ui.input.nestedscroll.installNestedScroll
import raven.compose.ui.input.nestedscroll.uninstallNestedScroll
import raven.compose.ui.layoutWarningSink

/** A state that follows one scroll box: attached, read once a frame, and detached. */
internal interface ScrollTarget {
    /** Takes [widget], scrolling along [vertical]; false when the state already follows another. */
    fun attach(widget: Rid, vertical: Boolean): Boolean

    fun detach(widget: Rid)

    /** Applies a position asked for before, once the box is in a window, then reads where it is. */
    fun follow(widget: Rid)

    /** Once the frame's composition is applied, before Raven lays out and paints. */
    fun settle(widget: Rid) {}

    /** Whether what it last read isn't where the box is drawn now: it reads it at the next frame. */
    fun isBehind(widget: Rid): Boolean = false
}

/** Has a scroll box's node follow its state's [target], which can change from one composition to the next. */
internal class ScrollFollower(private val vertical: Boolean) : WidgetFollower, ScrollsToIndex {
    private var widget: Rid? = null
    private var attached: ScrollTarget? = null

    var target: ScrollTarget? = null
        set(value) {
            if (value === field) return
            widget?.let { box ->
                attached?.detach(box)
                attached = value?.takeIf { it.attach(box, vertical) }
            }
            field = value
        }

    override fun attach(widget: Rid) {
        this.widget = widget
        attached = target?.takeIf { it.attach(widget, vertical) }
        // The box offers its scrolling to the nestedScroll connections around it.
        installNestedScroll(widget)
    }

    override fun follow(widget: Rid) {
        attached?.follow(widget)
    }

    override fun settle(widget: Rid) {
        attached?.settle(widget)
    }

    /** A box gliding, which its state follows frame by frame, has the host wait for it. */
    override fun isSettling(widget: Rid): Boolean {
        val state = attached ?: return false
        if (!canScroll(widget)) return false
        return drawnScrollOffset(widget, vertical) != scrollOffset(widget, vertical) || state.isBehind(widget)
    }

    /** A lazy list's items; -1 for a plain scroll box, whose children are its items. */
    override val itemCount: Int get() = (attached as? LazyListState)?.itemCount ?: -1

    override fun scrollToIndex(index: Int) {
        (attached as? LazyListState)?.jumpTo(index, 0)
    }

    override fun detach(widget: Rid) {
        if (Rwidget_is_valid(widget) == R_TRUE) uninstallNestedScroll(widget)
        attached?.detach(widget)
        attached = null
        this.widget = null
    }
}

/** The scroll box's offset along its axis, in dp. */
internal fun scrollOffset(box: Rid, vertical: Boolean): Float = memScoped {
    val x = alloc<FloatVar>()
    val y = alloc<FloatVar>()
    Rscroll_box_get_offset(box, x.ptr, y.ptr)
    if (vertical) y.value else x.value
}

/** The scroll box's offset drawn this frame along its axis, in dp: between where it was and [scrollOffset] while it glides. */
internal fun drawnScrollOffset(box: Rid, vertical: Boolean): Float = memScoped {
    val x = alloc<FloatVar>()
    val y = alloc<FloatVar>()
    Rscroll_box_get_drawn_offset(box, x.ptr, y.ptr)
    if (vertical) y.value else x.value
}

/**
 * Draws [box] where it is scrolled to, at once: after a Raven call that glides (`scroll_to_end`,
 * `Rwidget_scroll_into_view`) for a programmatic scroll, which takes effect at once as in Compose.
 */
internal fun snapScroll(box: Rid) = memScoped {
    val x = alloc<FloatVar>()
    val y = alloc<FloatVar>()
    Rscroll_box_get_offset(box, x.ptr, y.ptr)
    Rscroll_box_jump_to_offset(box, x.value, y.value)
}

/** Scrolls [box] to [offset] at once, drawn there with no glide. */
internal fun setScrollOffset(box: Rid, vertical: Boolean, offset: Float) =
    if (vertical) Rscroll_box_jump_to_offset(box, 0f, offset) else Rscroll_box_jump_to_offset(box, offset, 0f)

/** Scrolls [box] to [offset] with its glide, and returns once what is drawn has settled there (or the box is gone). */
internal suspend fun glideScrollOffset(box: Rid, vertical: Boolean, offset: Float) {
    // (a coroutine with no frame clock, outside the composition, can't wait for frames: it jumps)
    if (currentCoroutineContext()[MonotonicFrameClock] == null) return setScrollOffset(box, vertical, offset)
    if (vertical) Rscroll_box_animate_offset(box, 0f, offset) else Rscroll_box_animate_offset(box, offset, 0f)
    while (canScroll(box) && drawnScrollOffset(box, vertical) != scrollOffset(box, vertical)) withFrameNanos { }
}

/**
 * How long a scroll box's content is along its axis, and its view, in dp: from its children's
 * places, the content starting where the box's start was before it scrolled.
 */
internal fun scrollExtent(box: Rid, vertical: Boolean): Pair<Float, Float> = memScoped {
    val x = alloc<FloatVar>()
    val y = alloc<FloatVar>()
    val w = alloc<FloatVar>()
    val h = alloc<FloatVar>()
    Rwidget_get_rect(box, x.ptr, y.ptr, w.ptr, h.ptr)
    val start = (if (vertical) y.value else x.value) - scrollOffset(box, vertical)
    val view = if (vertical) h.value else w.value
    var end = start
    for (i in 0 until Rwidget_get_child_count(box)) {
        Rwidget_get_rect(Rwidget_get_child(box, i), x.ptr, y.ptr, w.ptr, h.ptr)
        end = maxOf(end, if (vertical) y.value + h.value else x.value + w.value)
    }
    (end - start) to view
}

/** Whether [box] can be scrolled now: Raven lays out its window first, which a box in none has not. */
internal fun canScroll(box: Rid): Boolean = Rwidget_is_valid(box) == R_TRUE && Rwidget_get_window(box) != R_INVALID_ID

/** The warning for a state given to a second scrollable. */
internal fun warnSecondScrollable(state: String) =
    layoutWarningSink("$state: a state follows one scrollable at most, so only the first uses it")

/**
 * The scroll position of a `VerticalScroll` or `HorizontalScroll`, as Compose's: [value] is the
 * offset in dp, read once a frame since Raven reports no scrolling. A position asked for before the
 * box is shown is applied once it is. Remember it with [rememberScrollState], which saves it.
 */
@Stable
public class ScrollState(initial: Int) : ScrollTarget, raven.compose.foundation.gestures.ScrollableState {
    /** The offset in dp, along the box's axis: the one drawn, so it moves frame by frame while the box glides. */
    public var value: Int by mutableIntStateOf(initial)
        private set

    /** The largest [value]: how far the content is longer than the view, in dp; read once a frame. */
    public var maxValue: Int by mutableIntStateOf(Int.MAX_VALUE)
        private set

    /** The view's length along the axis, in dp; read once a frame. */
    public var viewportSize: Int by mutableIntStateOf(0)
        private set

    override var isScrollInProgress: Boolean by mutableStateOf(false)
        private set

    override val canScrollForward: Boolean get() = value < maxValue

    override val canScrollBackward: Boolean get() = value > 0

    private var box: Rid? = null
    private var vertical = true
    private var lastDrawn = Float.NaN
    private var lastTarget = Float.NaN

    /** Scrolls by [delta] dp at once, as far as the content allows, and returns how far it moved. */
    override fun dispatchRawDelta(delta: Float): Float {
        val box = box?.takeIf(::canScroll) ?: run {
            pending = ((pending ?: value) + delta).roundToInt().coerceAtLeast(0)
            return 0f
        }
        val before = drawnScrollOffset(box, vertical)
        setScrollOffset(box, vertical, scrollOffset(box, vertical) + delta)
        settled(box)
        read(box)
        return drawnScrollOffset(box, vertical) - before
    }

    /** Scrolls by [delta] dp with the box's glide and returns how far it moved once it settles. */
    public suspend fun animateScrollBy(delta: Float): Float {
        val box = box?.takeIf(::canScroll) ?: return dispatchRawDelta(delta)
        val before = drawnScrollOffset(box, vertical)
        glideScrollOffset(box, vertical, scrollOffset(box, vertical) + delta)
        read(box)
        return drawnScrollOffset(box, vertical) - before
    }

    // What was asked for while it couldn't be applied: an offset, or the end.
    private var pending: Int? = initial.takeIf { it > 0 }
    private var pendingEnd = false

    /** Scrolls to [value] dp, which Raven clamps to the content, and returns how far it moved. */
    public suspend fun scrollTo(value: Int): Float {
        val box = box?.takeIf(::canScroll) ?: run {
            pending = value
            pendingEnd = false
            return 0f
        }
        val before = this.value
        setScrollOffset(box, vertical, value.toFloat())
        settled(box)
        read(box)
        return (this.value - before).toFloat()
    }

    /**
     * Scrolls to [value] dp with the box's glide, as the wheel does (`Rscroll_box_animate_offset`),
     * and returns how far it moved once the glide has settled; [this.value] follows it frame by frame.
     * Before the box is shown, as [scrollTo].
     */
    public suspend fun animateScrollTo(value: Int): Float {
        val box = box?.takeIf(::canScroll) ?: return scrollTo(value)
        val before = this.value
        glideScrollOffset(box, vertical, value.toFloat())
        read(box)
        return (this.value - before).toFloat()
    }

    /** Scrolls to the end of the content (`Rscroll_box_scroll_to_end`), a compose-raven extension. */
    public suspend fun scrollToEnd() {
        val box = box?.takeIf(::canScroll) ?: run {
            pendingEnd = true
            pending = null
            return
        }
        Rscroll_box_scroll_to_end(box)
        snapScroll(box)
        settled(box)
        read(box)
    }

    override fun attach(widget: Rid, vertical: Boolean): Boolean {
        if (box != null && box != widget) {
            warnSecondScrollable("ScrollState")
            return false
        }
        box = widget
        this.vertical = vertical
        return true
    }

    override fun detach(widget: Rid) {
        if (box != widget) return
        // A box that comes back starts where this one was.
        pending = value.takeIf { it > 0 }
        box = null
    }

    override fun follow(widget: Rid) {
        if (!canScroll(widget)) return
        pending?.let { setScrollOffset(widget, vertical, it.toFloat()) }
        if (pendingEnd) {
            Rscroll_box_scroll_to_end(widget)
            snapScroll(widget)
        }
        if (pending != null || pendingEnd) settled(widget)
        pending = null
        pendingEnd = false
        read(widget)
    }

    // Marked as scrolling while the box's target stays put (a glide settling, or stopped): more frames
    // until the mark clears. A coast moves its target each frame and doesn't hold the host, as before.
    override fun isBehind(widget: Rid): Boolean =
        drawnScrollOffset(widget, vertical).roundToInt() != value || (isScrollInProgress && scrollOffset(widget, vertical) == lastTarget)

    /** The state moved the box itself, at once: not the user's scrolling, so not a scroll in progress. */
    private fun settled(widget: Rid) {
        lastDrawn = drawnScrollOffset(widget, vertical)
    }

    /** Reads the offset drawn, so effects that follow [value] move with the content while it glides; and the extents. */
    private fun read(widget: Rid) {
        val drawn = drawnScrollOffset(widget, vertical)
        val offset = drawn.roundToInt()
        if (offset != value) value = offset
        val (content, view) = scrollExtent(widget, vertical)
        val max = (content - view).coerceAtLeast(0f).roundToInt()
        if (max != maxValue) maxValue = max
        if (view.roundToInt() != viewportSize) viewportSize = view.roundToInt()
        // gliding, or moved since the last frame (a finger, a wheel)
        val target = scrollOffset(widget, vertical)
        val moving = drawn != target || (!lastDrawn.isNaN() && drawn != lastDrawn)
        lastDrawn = drawn
        lastTarget = target
        if (moving != isScrollInProgress) isScrollInProgress = moving
    }

    public companion object {
        /** Saves the offset. */
        public val Saver: Saver<ScrollState, Int> = Saver(save = { it.value }, restore = { ScrollState(it) })
    }
}

/** A [ScrollState] at [initial] dp, saved and restored wherever saveable state is kept. */
@Composable
public fun rememberScrollState(initial: Int = 0): ScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(initial) }

/**
 * What an app can ask of a `ListView`'s position: [revealItem]. Raven can't report the list's
 * position, so it isn't saved; on a state not attached to a list, [revealItem] does nothing.
 */
@Stable
public class ListViewState internal constructor() {
    internal var list: Rid? = null

    /** Scrolls just enough to show the row at [index] (`Rlist_view_scroll_to_item`). */
    public suspend fun revealItem(index: Int) {
        list?.takeIf { Rwidget_is_valid(it) == R_TRUE }?.let { Rlist_view_scroll_to_item(it, index) }
    }
}

/** A [ListViewState]. */
@Composable
public fun rememberListViewState(): ListViewState = remember { ListViewState() }

/** Points a [ListViewState] at its list while the list's node holds it. */
internal class ListViewFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: ListViewState? = null
        set(value) {
            if (value === field) return
            widget?.let { list ->
                if (field?.list == list) field?.list = null
                value?.attachTo(list)
            }
            field = value
        }

    private fun ListViewState.attachTo(list: Rid) {
        if (this.list != null && this.list != list) warnSecondScrollable("ListViewState") else this.list = list
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    override fun follow(widget: Rid) = Unit

    override fun detach(widget: Rid) {
        if (state?.list == widget) state?.list = null
        this.widget = null
    }
}
