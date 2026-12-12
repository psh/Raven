package raven.compose.foundation.layout

import raven.compose.ui.Alignment
import raven.compose.ui.AspectRatioElement
import raven.compose.ui.FillElement
import raven.compose.ui.Modifier
import raven.compose.ui.OffsetElement
import raven.compose.ui.PaddingElement
import raven.compose.ui.SizeElement
import raven.compose.ui.SizeInElement
import raven.compose.ui.WrapContentElement
import raven.compose.ui.unit.Dp

/**
 * Space around the widget. Paddings in one chain add up. Padding is always outside the widget, and
 * a negative one is an error, as in Compose: [offset] moves a widget.
 */
public fun Modifier.padding(all: Dp): Modifier = this then PaddingElement(all, all, all, all)

public fun Modifier.padding(horizontal: Dp = Dp(0f), vertical: Dp = Dp(0f)): Modifier =
    this then PaddingElement(horizontal, vertical, horizontal, vertical)

public fun Modifier.padding(start: Dp = Dp(0f), top: Dp = Dp(0f), end: Dp = Dp(0f), bottom: Dp = Dp(0f)): Modifier =
    this then PaddingElement(start, top, end, bottom)

/**
 * Moves the widget [x] to the right and [y] down from where it is placed, without changing its size
 * or its neighbours' places, as Compose's `offset` does: `Modifier.align(Alignment.BottomEnd)
 * .offset(10.dp, 8.dp)` hangs a badge over a corner. Offsets add up, and to any padding.
 */
public fun Modifier.offset(x: Dp = Dp(0f), y: Dp = Dp(0f)): Modifier = this then OffsetElement(x, y)

/** A fixed size. The last size in the chain wins on each axis. */
public fun Modifier.size(size: Dp): Modifier = this then SizeElement(size, size)

public fun Modifier.size(width: Dp, height: Dp): Modifier = this then SizeElement(width, height)

public fun Modifier.width(width: Dp): Modifier = this then SizeElement(width, Dp.Unspecified)

public fun Modifier.height(height: Dp): Modifier = this then SizeElement(Dp.Unspecified, height)

/** Bounds on the size; [Dp.Unspecified] leaves a bound as it is. */
public fun Modifier.sizeIn(
    minWidth: Dp = Dp.Unspecified,
    minHeight: Dp = Dp.Unspecified,
    maxWidth: Dp = Dp.Unspecified,
    maxHeight: Dp = Dp.Unspecified,
): Modifier = this then SizeInElement(minWidth, minHeight, maxWidth, maxHeight)

public fun Modifier.widthIn(min: Dp = Dp.Unspecified, max: Dp = Dp.Unspecified): Modifier =
    this then SizeInElement(min, Dp.Unspecified, max, Dp.Unspecified)

public fun Modifier.heightIn(min: Dp = Dp.Unspecified, max: Dp = Dp.Unspecified): Modifier =
    this then SizeInElement(Dp.Unspecified, min, Dp.Unspecified, max)

/**
 * Fills [fraction] of the parent's width, all of it by default. On a Row's main axis, the whole
 * width is the space left, like `weight(1f)`, and a smaller fraction is that share of the Row.
 */
public fun Modifier.fillMaxWidth(fraction: Float = 1f): Modifier = this then FillElement(horizontal = true, vertical = false, fraction = fraction)

/**
 * Fills [fraction] of the parent's height, all of it by default. On a Column's main axis, the
 * whole height is the space left, like `weight(1f)`, and a smaller fraction is that share of it.
 */
public fun Modifier.fillMaxHeight(fraction: Float = 1f): Modifier = this then FillElement(horizontal = false, vertical = true, fraction = fraction)

/** Fills [fraction] of the parent's width and height, as [fillMaxWidth] and [fillMaxHeight] do. */
public fun Modifier.fillMaxSize(fraction: Float = 1f): Modifier = this then FillElement(horizontal = true, vertical = true, fraction = fraction)

/**
 * Lets the content be its own size inside the room the chain before gives, placed there by
 * [align], as Compose's: `fillMaxSize().wrapContentSize(Alignment.Center)` centres the content in
 * all the room. compose-raven makes it a size layer, an `Overlay` around the rest of the chain
 * (spec section 6, Layout, arrangements and sizes). Raven never lets content be larger than its
 * room, so [unbounded] is taken and changes nothing.
 */
public fun Modifier.wrapContentSize(align: Alignment = Alignment.Center, unbounded: Boolean = false): Modifier =
    this then WrapContentElement(align.horizontal, align.vertical, unbounded)

/** As [wrapContentSize], across only: the content its own width, placed by [align]. */
public fun Modifier.wrapContentWidth(align: Alignment.Horizontal = Alignment.CenterHorizontally, unbounded: Boolean = false): Modifier =
    this then WrapContentElement(align, null, unbounded)

/** As [wrapContentSize], down only: the content its own height, placed by [align]. */
public fun Modifier.wrapContentHeight(align: Alignment.Vertical = Alignment.CenterVertically, unbounded: Boolean = false): Modifier =
    this then WrapContentElement(null, align, unbounded)

/**
 * Sizes the rest of the chain to [ratio], width over height, as Compose's: from the width it is
 * given (its own, else all the parent offers), or from the height with
 * [matchHeightConstraintsFirst]. A size layer, a Raven `SizeBox` sized by its ratio
 * (`Rsize_box_set_aspect_sizing`).
 */
public fun Modifier.aspectRatio(ratio: Float, matchHeightConstraintsFirst: Boolean = false): Modifier =
    this then AspectRatioElement(ratio, matchHeightConstraintsFirst)

/**
 * The intrinsic size asked of `width(…)` and `height(…)`, as Compose's: the widget's desired size
 * along the axis, its parent's stretch turned off. Raven has one desired size, so [Min] and [Max]
 * are the same, and a text's minimum width (its longest word) isn't offered (section 12).
 */
public enum class IntrinsicSize { Min, Max }

/** As wide as its content wants, as Compose's `width(IntrinsicSize)`: a fill or stretch along the width turned off. */
@OptIn(raven.compose.ui.InternalComposeRavenApi::class)
public fun Modifier.width(@Suppress("UNUSED_PARAMETER") intrinsicSize: IntrinsicSize): Modifier = this then raven.compose.ui.IntrinsicSizeElement(horizontal = true)

/** As tall as its content wants: a `Row(Modifier.height(IntrinsicSize.Min))` is as tall as its tallest child, and a `fillMaxHeight()` child fills it. */
@OptIn(raven.compose.ui.InternalComposeRavenApi::class)
public fun Modifier.height(@Suppress("UNUSED_PARAMETER") intrinsicSize: IntrinsicSize): Modifier = this then raven.compose.ui.IntrinsicSizeElement(horizontal = false)

/** [width] by [intrinsicSize], whatever the parent asks: the same, as Raven's desired size is never overridden by it. */
public fun Modifier.requiredWidth(intrinsicSize: IntrinsicSize): Modifier = width(intrinsicSize)

/** [height] by [intrinsicSize], whatever the parent asks. */
public fun Modifier.requiredHeight(intrinsicSize: IntrinsicSize): Modifier = height(intrinsicSize)
