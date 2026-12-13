@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_set_clip_radii
import raven.cinterop.Rwidget_set_clipping
import raven.cinterop.Rwidget_set_opacity
import raven.cinterop.Rwidget_set_render_transform
import raven.compose.ui.graphics.Shape

// How the widget is drawn, whatever it is: its opacity and whether it clips its children. The node
// folds them with the rest of the Modifier (Layout.kt) and sets them on its outer widget.

/** An opacity. The last one in the chain wins. */
internal data class AlphaElement(val alpha: Float) : Modifier.Element {
    init {
        require(alpha in 0f..1f) { "alpha must be between 0 and 1, not $alpha" }
    }
}

/**
 * Draws the widget and its children at [alpha], from 0, unseen, to 1, opaque. The widget still
 * takes its place and its input. Without it, the widget is opaque.
 */
public fun Modifier.alpha(alpha: Float): Modifier = this then AlphaElement(alpha)

/** Clipping to the widget's bounds. It makes no difference how many times it is in the chain. */
internal data object ClipToBoundsElement : Modifier.Element

/** Clips the widget's descendants to its bounds, so a child larger than it is cut at its edges. */
public fun Modifier.clipToBounds(): Modifier = this then ClipToBoundsElement

/** Clipping to a shape. The last one in the chain gives the shape. */
internal data class ClipElement(val shape: Shape) : Modifier.Element

/**
 * Clips what comes after it in the chain, and the composable itself, to [shape], as Compose's: a
 * [RoundedCornerShape][raven.compose.ui.graphics.RoundedCornerShape] or
 * [CircleShape][raven.compose.ui.graphics.CircleShape] cuts at its corners, anti-aliased, start and
 * end mirrored under right-to-left; [RectangleShape][raven.compose.ui.graphics.RectangleShape] is
 * [clipToBounds]. A shape with corners is a decoration: a hidden clipping `Border` around the rest
 * (spec section 6, Rounded clipping), so a `background` after it is cut too. An `Image` also rounds
 * its own corners to it.
 */
public fun Modifier.clip(shape: Shape): Modifier = this then ClipElement(shape)

/** The shape of the last `clip` in the chain, null when there is none: for an `Image`'s corners. */
@InternalComposeRavenApi
public fun Modifier.clipShape(): Shape? = foldIn<Shape?>(null) { shape, element -> if (element is ClipElement) element.shape else shape }

/** The Raven calls of `Modifier.alpha` and `clipToBounds`. Raven has no getter, so tests replace them to see them. */
internal open class DrawCalls {
    open fun setAlpha(widget: Rid, alpha: Float) = Rwidget_set_opacity(widget, alpha)

    open fun setRenderTransform(widget: Rid, t: RenderTransformElement) =
        Rwidget_set_render_transform(widget, t.translationX, t.translationY, t.scaleX, t.scaleY, t.originX, t.originY)

    open fun setClipping(widget: Rid, clip: Boolean) = Rwidget_set_clipping(widget, if (clip) R_TRUE else R_FALSE)

    /** An image's picture turned [degrees] about ([x], [y]), fractions of its size: Raven has no getter, so the tests see it here. */
    open fun setImageRotation(widget: Rid, degrees: Float, x: Float, y: Float) {
        raven.cinterop.Rimage_set_rotation(widget, degrees)
        raven.cinterop.Rimage_set_rotation_origin(widget, x, y)
    }

    open fun setClipRadii(widget: Rid, radii: FloatArray) = Rwidget_set_clip_radii(widget, radii[0], radii[1], radii[2], radii[3])
}

internal var drawCalls: DrawCalls = DrawCalls()

/**
 * Moves and scales what the widget and its children draw (`Rwidget_set_render_transform`): scaled
 * by [scaleX], [scaleY] about ([originX], [originY]) in the widget's units, then moved by
 * [translationX], [translationY]. Layout and hit-testing are untouched. The last in a chain wins.
 */
@InternalComposeRavenApi
public data class RenderTransformElement(
    val translationX: Float = 0f,
    val translationY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val originX: Float = 0f,
    val originY: Float = 0f,
) : Modifier.Element {
    internal val isIdentity: Boolean get() = translationX == 0f && translationY == 0f && scaleX == 1f && scaleY == 1f
}
