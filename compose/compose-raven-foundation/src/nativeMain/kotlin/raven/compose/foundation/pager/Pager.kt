package raven.compose.foundation.pager

import kotlin.math.roundToInt
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.IntSize
import raven.compose.foundation.layout.size
import raven.cinterop.Rwidget_get_desired_size
import kotlinx.cinterop.value
import kotlinx.cinterop.ptr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.alloc
import kotlinx.cinterop.FloatVar
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_HORIZONTAL
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.R_TRUE
import raven.cinterop.R_VERTICAL
import raven.cinterop.R_WIDGET_CAROUSEL
import raven.cinterop.Rcarousel_prev
import raven.cinterop.Rcarousel_next
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.ROrientation
import raven.cinterop.Rcarousel_get_page
import raven.cinterop.Rcarousel_get_page_count
import raven.cinterop.Rcarousel_set_arrows_visible
import raven.cinterop.Rcarousel_set_autoplay
import raven.cinterop.Rcarousel_set_indicators_visible
import raven.cinterop.Rcarousel_set_loop
import raven.cinterop.Rcarousel_set_orientation
import raven.cinterop.Rcarousel_set_page
import raven.cinterop.Rid
import raven.cinterop.Rwidget_is_valid
import raven.compose.foundation.warnSecondScrollable
import raven.compose.ui.CarouselPageChanged
import raven.compose.ui.ChildKind
import raven.compose.ui.Modifier
import raven.compose.ui.PanelLayout
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import kotlin.time.Duration

private val CarouselWidget = WidgetDescriptor("Pager", R_WIDGET_CAROUSEL, ChildKind.Many, events = listOf(CarouselPageChanged))

/** The internal Box each page is in, the size of the pager. */
private val PageWidget = WidgetDescriptor("PagerPage", R_WIDGET_OVERLAY, ChildKind.Many, role = R_ROLE_NONE)

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

private val Orientation = Property<ROrientation> { widget, orientation -> Rcarousel_set_orientation(widget, orientation) }
private val Loop = Property<Boolean> { widget, loop -> Rcarousel_set_loop(widget, loop.toRaven()) }
private val Indicators = Property<Boolean> { widget, visible -> Rcarousel_set_indicators_visible(widget, visible.toRaven()) }
private val Arrows = Property<Boolean> { widget, visible -> Rcarousel_set_arrows_visible(widget, visible.toRaven()) }
private val Autoplay = Property<Duration?> { widget, every ->
    Rcarousel_set_autoplay(widget, every?.takeIf { it.isPositive() }?.inWholeMilliseconds?.div(1000.0) ?: 0.0)
}

/**
 * The page of a [HorizontalPager] or [VerticalPager], as Compose's: [currentPage], the page shown,
 * follows the user (a swipe, the keys, a dot, an arrow) and the autoplay; [scrollToPage] and
 * [animateScrollToPage] go to a page, clamped to the pages. A page asked for before the pager has
 * its pages is shown once it has. Remember it with [rememberPagerState], which saves the page.
 */
@Stable
public class PagerState(currentPage: Int = 0, pageCount: () -> Int) {
    /** How many pages there are, as the lambda given says, reading its state. */
    public val pageCount: Int get() = pageCountProvider()

    internal var pageCountProvider: () -> Int = pageCount

    /** The page shown, from 0. */
    public var currentPage: Int by mutableIntStateOf(currentPage)
        private set

    private var carousel: Rid? = null

    // A page asked for that the pager couldn't show yet, and whether to glide to it.
    private var pending: Pair<Int, Boolean>? = (currentPage to false).takeIf { currentPage > 0 }

    /** Shows [page] at once, clamped to the pages. */
    public suspend fun scrollToPage(page: Int): Unit = move(page, animated = false)

    /** Glides to [page] (`Rcarousel_set_page` animated), clamped to the pages. */
    public suspend fun animateScrollToPage(page: Int): Unit = move(page, animated = true)

    /**
     * Glides to the next page (`Rcarousel_next`); from the last, to the first in a pager that loops,
     * else nowhere. Before the pager is shown, as [animateScrollToPage] to the next page.
     */
    public suspend fun animateScrollToNextPage(): Unit = step(forward = true)

    /** Glides to the previous page (`Rcarousel_prev`); from the first, to the last in a pager that loops. */
    public suspend fun animateScrollToPreviousPage(): Unit = step(forward = false)

    private fun step(forward: Boolean) {
        val box = carousel?.takeIf { Rwidget_is_valid(it) == R_TRUE && pending == null }
        if (box == null) {
            move(currentPage + if (forward) 1 else -1, animated = true)
            return
        }
        if (forward) Rcarousel_next(box) else Rcarousel_prev(box)
        // (the page changed callback follows the glide's start: currentPage is read back now)
        shown(Rcarousel_get_page(box))
    }

    internal fun move(page: Int, animated: Boolean) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        if (target != currentPage) currentPage = target
        val box = carousel?.takeIf { Rwidget_is_valid(it) == R_TRUE }
        if (box != null && target < Rcarousel_get_page_count(box)) {
            Rcarousel_set_page(box, target, animated.toRaven())
            pending = null
        } else {
            pending = target to animated
        }
    }

    /** The user or the autoplay went to [page]. */
    internal fun shown(page: Int) {
        pending = null
        if (page != currentPage) currentPage = page
    }

    /** Takes [widget]; false when another pager holds the state, which logs an error when [warn]. */
    internal fun attach(widget: Rid, warn: Boolean = true): Boolean {
        if (carousel != null && carousel != widget) {
            if (warn) warnSecondScrollable("PagerState")
            return false
        }
        carousel = widget
        return true
    }

    internal fun detach(widget: Rid) {
        if (carousel != widget) return
        carousel = null
        // A pager that comes back starts where this one was.
        pending = (currentPage to false).takeIf { currentPage > 0 }
    }

    /** Once the frame's pages are in: a page asked for is shown, and the page shown is read. */
    internal fun settle(widget: Rid) {
        val count = Rcarousel_get_page_count(widget)
        pending?.let { (page, animated) ->
            // Clamped to the pages the state counts; shown once Raven has that page.
            val target = page.coerceAtMost((pageCount - 1).coerceAtLeast(0))
            if (target < count) {
                Rcarousel_set_page(widget, target, animated.toRaven())
                pending = null
            }
        }
        // Raven keeps the page shown as pages come and go, and clamps it when its page goes.
        if (pending == null && count > 0) Rcarousel_get_page(widget).let { if (it != currentPage) currentPage = it }
    }

    internal companion object {
        /** Saves the page; the count is the composition's again. */
        val Saver: Saver<PagerState, Int> = Saver(save = { it.currentPage }, restore = { PagerState(it) { 0 } })
    }
}

/** A [PagerState] at [initialPage], with [pageCount] pages, saved and restored wherever saveable state is kept. */
@Composable
public fun rememberPagerState(initialPage: Int = 0, pageCount: () -> Int): PagerState =
    rememberSaveable(saver = PagerState.Saver) { PagerState(initialPage, pageCount) }.apply { pageCountProvider = pageCount }

/** Points a [PagerState] at its carousel while the carousel's node holds it. */
private class PagerFollower : WidgetFollower {
    private var widget: Rid? = null
    private var attached: PagerState? = null

    var state: PagerState? = null
        set(value) {
            if (value === field) return
            widget?.let { box ->
                attached?.detach(box)
                attached = value?.takeIf { it.attach(box, warn = false) }
            }
            field = value
        }

    // Whether this pager said once that another holds its state.
    private var warned = false

    override fun attach(widget: Rid) {
        this.widget = widget
        attached = state?.takeIf { it.attach(widget, warn = false) }
    }

    override fun follow(widget: Rid) = Unit

    override fun settle(widget: Rid) {
        // A pager put in another's place (HorizontalPager swapped for VerticalPager over one state)
        // can be attached before the other lets the state go: it takes the state once it is free.
        // Still held once the frame's changes are in, the other pager is there too: that is an error.
        if (attached == null) {
            attached = state?.takeIf { it.attach(widget, warn = false) }
            if (attached == null && state != null && !warned) {
                warnSecondScrollable("PagerState")
                warned = true
            }
        }
        attached?.settle(widget)
    }

    override fun detach(widget: Rid) {
        attached?.detach(widget)
        attached = null
        this.widget = null
    }
}

/**
 * Pages shown one at a time side by side, over Raven's Carousel, as Compose's: `content(page)` for
 * each of the [state]'s pages, every page composed, Raven painting only the page shown and the one
 * coming in. The user swipes them with the pointer, a finger or a trackpad, and goes to one with the
 * keys, a dot ([indicators]), an arrow ([arrows], shown under the pointer) or the wheel. [loop] lets
 * the user and the [autoplay] go from the last page to the first; [autoplay], Raven's timer, goes to
 * the next page every so long (null: never), waiting while the pointer or the keyboard is in the pager.
 */
@Composable
public fun HorizontalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    loop: Boolean = false,
    indicators: Boolean = true,
    arrows: Boolean = true,
    autoplay: Duration? = null,
    beyondViewportPageCount: Int = 0,
    key: ((page: Int) -> Any)? = null,
    content: @Composable (page: Int) -> Unit,
) {
    Pager(R_HORIZONTAL, state, modifier, loop, indicators, arrows, autoplay, beyondViewportPageCount, key, content)
}

/** Pages shown one at a time one above the other, as [HorizontalPager] shows them side by side. */
@Composable
public fun VerticalPager(
    state: PagerState,
    modifier: Modifier = Modifier,
    loop: Boolean = false,
    indicators: Boolean = true,
    arrows: Boolean = true,
    autoplay: Duration? = null,
    beyondViewportPageCount: Int = 0,
    key: ((page: Int) -> Any)? = null,
    content: @Composable (page: Int) -> Unit,
) {
    Pager(R_VERTICAL, state, modifier, loop, indicators, arrows, autoplay, beyondViewportPageCount, key, content)
}

@Composable
private fun Pager(
    orientation: ROrientation,
    state: PagerState,
    modifier: Modifier,
    loop: Boolean,
    indicators: Boolean,
    arrows: Boolean,
    autoplay: Duration?,
    beyondViewportPageCount: Int,
    key: ((page: Int) -> Any)?,
    content: @Composable (page: Int) -> Unit,
) {
    require(beyondViewportPageCount >= 0) { "beyondViewportPageCount must not be negative, not $beyondViewportPageCount" }
    val follower = remember { PagerFollower() }
    val holder = rememberSaveableStateHolder()
    val sizes = remember { PageSizes() }
    val count = state.pageCount
    // The page shown and those on each side composed; the others are empty Boxes of their size.
    val reach = 1 + beyondViewportPageCount
    fun composed(page: Int): Boolean {
        val distance = kotlin.math.abs(page - state.currentPage)
        return distance <= reach || (loop && count - distance <= reach)
    }
    RavenWidget(CarouselWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(orientation, Orientation)
        bind(loop, Loop)
        bind(indicators, Indicators)
        bind(arrows, Arrows)
        bind(autoplay, Autoplay)
        bind({ page: Int -> state.shown(page) }, CarouselPageChanged)
    }) {
        repeat(count) { page ->
            val pageKey = key?.invoke(page) ?: page
            key(pageKey) {
                val shown = composed(page)
                val sizeFollower = remember { PageSizeFollower(sizes, pageKey) }
                val held = if (shown) Modifier else sizes.sizeOf(pageKey)?.let { Modifier.size(it.width.dp, it.height.dp) } ?: Modifier
                RavenWidget(PageWidget, held, {
                    bind(PanelLayout.Box)
                    bind(sizeFollower.takeIf { shown })
                }) {
                    // A page leaving the window is disposed; its rememberSaveable is kept under its key.
                    if (shown) holder.SaveableStateProvider(pageKey) { content(page) }
                }
            }
        }
    }
}

/** The sizes pages had when composed, by key, for the empty Boxes standing in for them. */
private class PageSizes {
    private val sizes = HashMap<Any, IntSize>()

    fun put(key: Any, size: IntSize) {
        if (size.width > 0 || size.height > 0) sizes[key] = size
    }

    /** The size the page last had, or the average of those measured; null before any is. */
    fun sizeOf(key: Any): IntSize? = sizes[key] ?: sizes.values.takeIf { it.isNotEmpty() }?.let { all ->
        IntSize(all.sumOf { it.width } / all.size, all.sumOf { it.height } / all.size)
    }
}

/** Records a composed page's desired size once a frame. */
private class PageSizeFollower(private val sizes: PageSizes, private val key: Any) : WidgetFollower {
    override fun attach(widget: Rid) {}

    override fun follow(widget: Rid) {
        memScoped {
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            Rwidget_get_desired_size(widget, w.ptr, h.ptr)
            sizes.put(key, IntSize(w.value.roundToInt(), h.value.roundToInt()))
        }
    }

    override fun detach(widget: Rid) {}
}
