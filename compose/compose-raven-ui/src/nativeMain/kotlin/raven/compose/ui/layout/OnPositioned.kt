package raven.compose.ui.layout

import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.unit.IntSize

// onSizeChanged and onGloballyPositioned (spec section 6, Measuring): a node carrying either reads
// its widget's rectangle once a frame, after Raven's layout, and calls back when it changed.

/**
 * Where a laid-out node is, as Compose's: its [size], and where it is in the window's content (the
 * root) and in the window, in pixels as Compose's are: Raven's logical units times the window's
 * scale, `LocalDensity`'s density, so `with(density) { size.height.toDp() }` gives dp. Right to
 * left is not mirrored.
 * A coordinates object is what was read when it was given; [isAttached] is whether the node is
 * still in the composition.
 */
public interface LayoutCoordinates {
    public val size: IntSize
    public val isAttached: Boolean
}

/** compose-raven's coordinates: where the node was read, in the root and in the window. */
internal interface ReadCoordinates : LayoutCoordinates {
    val inRoot: Offset
    val inWindow: Offset
}

/** Its top-left corner in the window's content, as Compose's. */
public fun LayoutCoordinates.positionInRoot(): Offset = (this as ReadCoordinates).inRoot

/** Its top-left corner in the window, as Compose's. */
public fun LayoutCoordinates.positionInWindow(): Offset = (this as ReadCoordinates).inWindow

/** Its rectangle in the window's content, as Compose's. */
public fun LayoutCoordinates.boundsInRoot(): Rect = positionInRoot().let { Rect(it.x, it.y, it.x + size.width, it.y + size.height) }

/** Its rectangle in the window, as Compose's. */
public fun LayoutCoordinates.boundsInWindow(): Rect = positionInWindow().let { Rect(it.x, it.y, it.x + size.width, it.y + size.height) }

/** [onSizeChanged] or [onGloballyPositioned] in a chain; every one in the chain is called. */
internal class OnPositionedElement(
    val onSize: ((IntSize) -> Unit)?,
    val onPositioned: ((LayoutCoordinates) -> Unit)?,
) : Modifier.Element

/**
 * Calls [onSizeChanged] with the node's size, in pixels, at its first layout and whenever it changes,
 * as Compose's: read once a frame after Raven's layout.
 */
public fun Modifier.onSizeChanged(onSizeChanged: (IntSize) -> Unit): Modifier = this then OnPositionedElement(onSizeChanged, null)

/**
 * Calls [onGloballyPositioned] with the node's [LayoutCoordinates] at its first layout and whenever
 * its size or its place in the window changes, as Compose's: read once a frame after Raven's layout.
 */
public fun Modifier.onGloballyPositioned(onGloballyPositioned: (LayoutCoordinates) -> Unit): Modifier =
    this then OnPositionedElement(null, onGloballyPositioned)
