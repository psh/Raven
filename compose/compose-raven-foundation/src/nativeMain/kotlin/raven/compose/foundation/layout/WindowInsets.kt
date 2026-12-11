package raven.compose.foundation.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import raven.compose.ui.Modifier
import raven.compose.ui.PaddingValues
import raven.compose.ui.composed
import raven.compose.ui.platform.LocalDensity
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.unit.Density
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

// Compose's window insets (spec section 6, Window insets). On the desktop, as in desktop Compose,
// every inset the system gives is zero; an app's own insets (`WindowInsets(16.dp)`) pad as given.

/**
 * Space taken from each side of a window, in pixels, as Compose's. compose-raven's system insets
 * ([WindowInsets.safeDrawing] and the rest) are all zero, as on desktop Compose.
 */
@Stable
public interface WindowInsets {
    public fun getLeft(density: Density, layoutDirection: LayoutDirection): Int
    public fun getTop(density: Density): Int
    public fun getRight(density: Density, layoutDirection: LayoutDirection): Int
    public fun getBottom(density: Density): Int

    public companion object
}

/** Insets of [left], [top], [right] and [bottom] lengths. */
public fun WindowInsets(left: Dp = 0.dp, top: Dp = 0.dp, right: Dp = 0.dp, bottom: Dp = 0.dp): WindowInsets = DpInsets(left, top, right, bottom)

/** Insets of [left], [top], [right] and [bottom] pixels. */
public fun WindowInsets(left: Int = 0, top: Int = 0, right: Int = 0, bottom: Int = 0): WindowInsets = PixelInsets(left, top, right, bottom)

@Immutable
private data class DpInsets(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = density.px(left)
    override fun getTop(density: Density): Int = density.px(top)
    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = density.px(right)
    override fun getBottom(density: Density): Int = density.px(bottom)
}

@Immutable
private data class PixelInsets(val left: Int, val top: Int, val right: Int, val bottom: Int) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int = left
    override fun getTop(density: Density): Int = top
    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int = right
    override fun getBottom(density: Density): Int = bottom
}

private fun Density.px(length: Dp): Int = with(this) { length.toPx() }.roundToInt()

private val Zero: WindowInsets = PixelInsets(0, 0, 0, 0)

/** The insets drawing must stay clear of. Zero on the desktop. */
public val WindowInsets.Companion.safeDrawing: WindowInsets get() = Zero

/** The insets content must stay clear of. Zero on the desktop. */
public val WindowInsets.Companion.safeContent: WindowInsets get() = Zero

/** The insets the system's gestures take. Zero on the desktop. */
public val WindowInsets.Companion.safeGestures: WindowInsets get() = Zero

/** The system bars' insets. Zero on the desktop. */
public val WindowInsets.Companion.systemBars: WindowInsets get() = Zero

/** The status bar's insets. Zero on the desktop. */
public val WindowInsets.Companion.statusBars: WindowInsets get() = Zero

/** The navigation bar's insets. Zero on the desktop. */
public val WindowInsets.Companion.navigationBars: WindowInsets get() = Zero

/** The on-screen keyboard's insets. Zero on the desktop. */
public val WindowInsets.Companion.ime: WindowInsets get() = Zero

/** A display cutout's insets. Zero on the desktop. */
public val WindowInsets.Companion.displayCutout: WindowInsets get() = Zero

/** The caption bar's insets. Zero on the desktop. */
public val WindowInsets.Companion.captionBar: WindowInsets get() = Zero

/** The insets of what the user can tap in the system bars. Zero on the desktop. */
public val WindowInsets.Companion.tappableElement: WindowInsets get() = Zero

/** A waterfall display's curved edges. Zero on the desktop. */
public val WindowInsets.Companion.waterfall: WindowInsets get() = Zero

/** Which sides of [WindowInsets] to keep: start and end follow the layout direction, left and right don't. */
@Immutable
public value class WindowInsetsSides private constructor(private val bits: Int) {
    public operator fun plus(sides: WindowInsetsSides): WindowInsetsSides = WindowInsetsSides(bits or sides.bits)

    internal fun hasLeft(direction: LayoutDirection): Boolean =
        bits and LEFT != 0 || bits and (if (direction == LayoutDirection.Ltr) START else END) != 0

    internal fun hasRight(direction: LayoutDirection): Boolean =
        bits and RIGHT != 0 || bits and (if (direction == LayoutDirection.Ltr) END else START) != 0

    internal val hasTop: Boolean get() = bits and TOP != 0
    internal val hasBottom: Boolean get() = bits and BOTTOM != 0

    public companion object {
        private const val LEFT = 1
        private const val RIGHT = 2
        private const val START = 4
        private const val END = 8
        private const val TOP = 16
        private const val BOTTOM = 32

        public val Start: WindowInsetsSides = WindowInsetsSides(START)
        public val End: WindowInsetsSides = WindowInsetsSides(END)
        public val Top: WindowInsetsSides = WindowInsetsSides(TOP)
        public val Bottom: WindowInsetsSides = WindowInsetsSides(BOTTOM)
        public val Left: WindowInsetsSides = WindowInsetsSides(LEFT)
        public val Right: WindowInsetsSides = WindowInsetsSides(RIGHT)
        public val Horizontal: WindowInsetsSides = WindowInsetsSides(START or END)
        public val Vertical: WindowInsetsSides = WindowInsetsSides(TOP or BOTTOM)
    }
}

/** These insets on [sides] only, zero on the others. */
public fun WindowInsets.only(sides: WindowInsetsSides): WindowInsets = Combined(this, Zero) { a, _, side, direction ->
    when (side) {
        Side.Left -> if (sides.hasLeft(direction)) a else 0
        Side.Right -> if (sides.hasRight(direction)) a else 0
        Side.Top -> if (sides.hasTop) a else 0
        Side.Bottom -> if (sides.hasBottom) a else 0
    }
}

/** These insets and [insets] added, side by side. */
public fun WindowInsets.add(insets: WindowInsets): WindowInsets = Combined(this, insets) { a, b, _, _ -> a + b }

/** The larger of these insets and [insets], side by side. */
public fun WindowInsets.union(insets: WindowInsets): WindowInsets = Combined(this, insets) { a, b, _, _ -> max(a, b) }

/** These insets less [insets], side by side, never below zero. */
public fun WindowInsets.exclude(insets: WindowInsets): WindowInsets = Combined(this, insets) { a, b, _, _ -> max(a - b, 0) }

private enum class Side { Left, Top, Right, Bottom }

private class Combined(
    val first: WindowInsets,
    val second: WindowInsets,
    val combine: (Int, Int, Side, LayoutDirection) -> Int,
) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection): Int =
        combine(first.getLeft(density, layoutDirection), second.getLeft(density, layoutDirection), Side.Left, layoutDirection)

    override fun getTop(density: Density): Int = combine(first.getTop(density), second.getTop(density), Side.Top, LayoutDirection.Ltr)

    override fun getRight(density: Density, layoutDirection: LayoutDirection): Int =
        combine(first.getRight(density, layoutDirection), second.getRight(density, layoutDirection), Side.Right, layoutDirection)

    override fun getBottom(density: Density): Int = combine(first.getBottom(density), second.getBottom(density), Side.Bottom, LayoutDirection.Ltr)
}

/** These insets as padding for [density] and [layoutDirection]: the left inset is the start left to right. */
public fun WindowInsets.asPaddingValues(density: Density, layoutDirection: LayoutDirection = LayoutDirection.Ltr): PaddingValues {
    fun dp(px: Int): Dp = with(density) { px.toDp() }
    val left = dp(getLeft(density, layoutDirection))
    val right = dp(getRight(density, layoutDirection))
    return PaddingValues(
        start = if (layoutDirection == LayoutDirection.Ltr) left else right,
        top = dp(getTop(density)),
        end = if (layoutDirection == LayoutDirection.Ltr) right else left,
        bottom = dp(getBottom(density)),
    )
}

/** These insets as padding where they are composed, as Compose's. */
@Composable
public fun WindowInsets.asPaddingValues(): PaddingValues = asPaddingValues(LocalDensity.current, LocalLayoutDirection.current)

/**
 * Pads the content by [insets], as Compose's. Consumption isn't tracked (compose-raven has no
 * modifier locals): a `windowInsetsPadding` inside another pads by its insets too, which on the
 * desktop, where the system insets are zero, only an app's own insets would show.
 */
public fun Modifier.windowInsetsPadding(insets: WindowInsets): Modifier = composed {
    val padding = insets.asPaddingValues()
    if (padding.start == 0.dp && padding.top == 0.dp && padding.end == 0.dp && padding.bottom == 0.dp) Modifier
    else Modifier.padding(padding.start, padding.top, padding.end, padding.bottom)
}

/** Pads by [WindowInsets.safeDrawing]. Nothing on the desktop. */
public fun Modifier.safeDrawingPadding(): Modifier = windowInsetsPadding(WindowInsets.safeDrawing)

/** Pads by [WindowInsets.safeContent]. Nothing on the desktop. */
public fun Modifier.safeContentPadding(): Modifier = windowInsetsPadding(WindowInsets.safeContent)

/** Pads by [WindowInsets.systemBars]. Nothing on the desktop. */
public fun Modifier.systemBarsPadding(): Modifier = windowInsetsPadding(WindowInsets.systemBars)

/** Pads by [WindowInsets.statusBars]. Nothing on the desktop. */
public fun Modifier.statusBarsPadding(): Modifier = windowInsetsPadding(WindowInsets.statusBars)

/** Pads by [WindowInsets.navigationBars]. Nothing on the desktop. */
public fun Modifier.navigationBarsPadding(): Modifier = windowInsetsPadding(WindowInsets.navigationBars)

/** Pads by [WindowInsets.ime]. Nothing on the desktop. */
public fun Modifier.imePadding(): Modifier = windowInsetsPadding(WindowInsets.ime)

/** Accepted, as Compose's; consumption isn't tracked (see [windowInsetsPadding]). */
public fun Modifier.consumeWindowInsets(@Suppress("UNUSED_PARAMETER") insets: WindowInsets): Modifier = this

/** Accepted, as Compose's; consumption isn't tracked (see [windowInsetsPadding]). */
public fun Modifier.consumeWindowInsets(@Suppress("UNUSED_PARAMETER") paddingValues: PaddingValues): Modifier = this

/** As tall as [insets]' top. */
public fun Modifier.windowInsetsTopHeight(insets: WindowInsets): Modifier = composed { height(insets.asPaddingValues().top) }

/** As tall as [insets]' bottom. */
public fun Modifier.windowInsetsBottomHeight(insets: WindowInsets): Modifier = composed { height(insets.asPaddingValues().bottom) }

/** As wide as [insets]' start. */
public fun Modifier.windowInsetsStartWidth(insets: WindowInsets): Modifier = composed { width(insets.asPaddingValues().start) }

/** As wide as [insets]' end. */
public fun Modifier.windowInsetsEndWidth(insets: WindowInsets): Modifier = composed { width(insets.asPaddingValues().end) }
