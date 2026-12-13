package raven.compose.ui

import raven.compose.ui.unit.dp
import raven.compose.ui.graphics.Material
import raven.compose.ui.unit.Dp

// The layout elements of a Modifier chain. Foundation's modifier functions create them; the node
// folds them into slot and size settings (Layout.kt).

/** Space around the widget, inside its slot. Several paddings add up; none can be negative. */
@InternalComposeRavenApi
public data class PaddingElement(val start: Dp, val top: Dp, val end: Dp, val bottom: Dp) : Modifier.Element {
    init {
        require(start.value >= 0f && top.value >= 0f && end.value >= 0f && bottom.value >= 0f) {
            "padding must not be negative, not ($start, $top, $end, $bottom)"
        }
    }
}

/**
 * A move of the widget by [x] and [y], folded into the slot padding (left +x, right −x, top +y,
 * bottom −y), so it keeps its size and its neighbours keep their places. Offsets add up.
 */
@InternalComposeRavenApi
public data class OffsetElement(val x: Dp, val y: Dp) : Modifier.Element

/** The widget's size on each axis; [Dp.Unspecified] leaves an axis as it is. */
@InternalComposeRavenApi
public data class SizeElement(val width: Dp, val height: Dp) : Modifier.Element

/** Bounds on the widget's size; [Dp.Unspecified] leaves a bound as it is. */
@InternalComposeRavenApi
public data class SizeInElement(val minWidth: Dp, val minHeight: Dp, val maxWidth: Dp, val maxHeight: Dp) : Modifier.Element

/**
 * `width(IntrinsicSize.Min)` and the like: the widget at its desired size along the axis, its
 * parent's stretch, and a fill earlier in the chain, turned off.
 */
@InternalComposeRavenApi
public data class IntrinsicSizeElement(val horizontal: Boolean) : Modifier.Element

/**
 * Fills the space the parent gives on each axis where it is true, or [fraction] of the parent's
 * size: a share of the panel along a Row's or Column's axis, under 1.
 */
@InternalComposeRavenApi
public data class FillElement(val horizontal: Boolean, val vertical: Boolean, val fraction: Float = 1f) : Modifier.Element {
    init {
        require(fraction in 0f..1f) { "fraction must be from 0 to 1, not $fraction" }
    }
}

/**
 * `wrapContentSize`, `wrapContentWidth` and `wrapContentHeight`: a layer whose content sits at its
 * own size inside, placed by [horizontal] and [vertical] (null: filling on that axis).
 */
@InternalComposeRavenApi
public data class WrapContentElement(val horizontal: Alignment.Horizontal?, val vertical: Alignment.Vertical?, val unbounded: Boolean) : Modifier.Element

/** `aspectRatio`: a SizeBox layer sized by [ratio], width over height. */
@InternalComposeRavenApi
public data class AspectRatioElement(val ratio: Float, val matchHeightConstraintsFirst: Boolean) : Modifier.Element {
    init {
        require(ratio > 0f) { "aspectRatio must be above 0, not $ratio" }
    }
}

/**
 * `verticalScroll` and `horizontalScroll`: a scroll layer, a Raven ScrollBox around the rest of the
 * chain, followed by its [state] through the follower [follower] makes and [retarget] points at it.
 * Equal when the axis, the state and [enabled] are.
 */
@InternalComposeRavenApi
public class ScrollLayerElement(
    public val vertical: Boolean,
    public val state: Any,
    public val enabled: Boolean,
    public val follower: () -> WidgetFollower,
    public val retarget: (WidgetFollower) -> Unit,
) : Modifier.Element {
    override fun equals(other: Any?): Boolean =
        other is ScrollLayerElement && other.vertical == vertical && other.state === state && other.enabled == enabled

    override fun hashCode(): Int = (vertical.hashCode() * 31 + state.hashCode()) * 31 + enabled.hashCode()

    override fun toString(): String = "ScrollLayerElement(${if (vertical) "vertical" else "horizontal"}, enabled=$enabled)"
}

/**
 * What `animateContentSize` animates: told its content's desired size once a frame, it gives the
 * size to show, or a negative one while the layer is at rest (its content's own size).
 */
@InternalComposeRavenApi
public interface ContentSizeAnimation {
    public fun contentSize(width: Float, height: Float)

    public val shownWidth: Float
    public val shownHeight: Float

    /** Whether a size is held for an animation to start: the host isn't idle until it starts. */
    public val isMoving: Boolean
}

/**
 * `animateContentSize` in a chain: a size layer whose size [animation] gives, its content filling
 * it, or at its own size placed by [alignment] when one is given.
 */
@InternalComposeRavenApi
public data class AnimateContentSizeElement(val animation: ContentSizeAnimation, val alignment: Alignment? = null) : Modifier.Element

/**
 * compose-raven's default indication: a shade of the theme's hover (1) or press (2) colour over
 * what follows it in the chain, none at 0, its corners [shape]'s. `clickable` gives it from its
 * interactions; a clickable `Surface` with its shape.
 */
@InternalComposeRavenApi
public data class IndicationShadeElement(val level: Int, val shape: raven.compose.ui.graphics.Shape = raven.compose.ui.graphics.RectangleShape) : Modifier.Element

/** `BoxScope.matchParentSize`: fills the Box and is left out of its measuring. */
@InternalComposeRavenApi
public data object MatchParentSizeElement : Modifier.Element

/** A share of the space left along a Row's or Column's main axis. */
@InternalComposeRavenApi
public data class WeightElement(val weight: Float, val fill: Boolean = true) : Modifier.Element {
    init {
        require(weight > 0f) { "weight must be positive, not $weight" }
    }
}

/** The cell of a Grid's child: its column and row, from 0, and how many of each it spans. */
@InternalComposeRavenApi
public data class GridCellElement(val column: Int, val row: Int, val columnSpan: Int, val rowSpan: Int) : Modifier.Element {
    init {
        require(column >= 0 && row >= 0) { "a cell's column and row must not be negative, not $column and $row" }
        require(columnSpan >= 1 && rowSpan >= 1) { "a cell spans one column and one row at least, not $columnSpan and $rowSpan" }
    }
}

/** Alignment in the parent: both axes in a Box, the cross axis in a Row or Column. */
@InternalComposeRavenApi
public data class AlignElement(val horizontal: Alignment.Horizontal?, val vertical: Alignment.Vertical?) : Modifier.Element

/** A tag that tests find the node by. It makes no Raven call. */
internal data class TestTagElement(val tag: String) : Modifier.Element

/** Tags the composable for tests to find with `onNodeWithTag`. */
public fun Modifier.testTag(tag: String): Modifier = this then TestTagElement(tag)

/** Padding on the left and right whatever the layout direction. */
internal data class AbsolutePaddingElement(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp) : Modifier.Element {
    init {
        require(left.value >= 0f && top.value >= 0f && right.value >= 0f && bottom.value >= 0f) {
            "padding must not be negative, not ($left, $top, $right, $bottom)"
        }
    }
}

/** Padding on the [left] and [right] whatever the layout direction, as Compose's `absolutePadding`. */
public fun Modifier.absolutePadding(left: Dp = 0.dp, top: Dp = 0.dp, right: Dp = 0.dp, bottom: Dp = 0.dp): Modifier =
    this then AbsolutePaddingElement(left, top, right, bottom)

/** A tooltip. The last one in the chain wins. */
internal data class TooltipElement(val text: String) : Modifier.Element

/** Shows [text] when the pointer rests on the widget. Text only: there is no composable tooltip. */
public fun Modifier.tooltip(text: String): Modifier = this then TooltipElement(text)

/** A material of the widget's own. The last one in the chain wins. */
internal data class MaterialElement(val material: Material) : Modifier.Element

/**
 * Gives the widget [material] of its own, whatever the theme's: a widget that draws no surface gets
 * one, so any widget can be a panel of glass. On a `Surface`, its `color` tints the glass.
 * [Material.Default] follows the theme again.
 */
public fun Modifier.material(material: Material): Modifier = this then MaterialElement(material)

/** `drawWithContent` in a chain: [onDraw] split at its `drawContent()` around what follows. */
@InternalComposeRavenApi
public class DrawWithContentElement(public val onDraw: raven.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit) : Modifier.Element {
    // A lambda compares by identity: a new one draws again.
    override fun equals(other: Any?): Boolean = other is DrawWithContentElement && other.onDraw === onDraw

    override fun hashCode(): Int = onDraw.hashCode()
}

/** `drawWithCache` in a chain: [build] run once per size, and again when what it read changes. */
@InternalComposeRavenApi
public class DrawWithCacheElement(public val build: CacheDrawScope.() -> DrawResult) : Modifier.Element {
    override fun equals(other: Any?): Boolean = other is DrawWithCacheElement && other.build === build

    override fun hashCode(): Int = build.hashCode()
}

/** What a `drawWithCache` block builds, as Compose's: the drawing it keeps until the size or a read state changes. */
public class DrawResult internal constructor(internal val draw: raven.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit)

/**
 * What a `drawWithCache` block runs in, as Compose's: the [size] drawn over, to make what the drawing
 * keeps (a gradient, a path) once, and [onDrawBehind] or [onDrawWithContent] to say how it draws.
 */
public class CacheDrawScope internal constructor(
    /** The size of what is drawn over. */
    public val size: raven.compose.ui.geometry.Size,
    /** The direction it is laid out in. */
    public val layoutDirection: raven.compose.ui.unit.LayoutDirection,
) {
    /** Draws [block] behind the content. */
    public fun onDrawBehind(block: raven.compose.ui.graphics.drawscope.DrawScope.() -> Unit): DrawResult = DrawResult {
        block()
        drawContent()
    }

    /** Draws [block], split at its `drawContent()` as `drawWithContent`'s. */
    public fun onDrawWithContent(block: raven.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit): DrawResult = DrawResult(block)
}
