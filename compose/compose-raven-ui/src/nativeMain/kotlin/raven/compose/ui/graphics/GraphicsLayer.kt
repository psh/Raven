package raven.compose.ui.graphics

import raven.compose.ui.Modifier

/** What a `graphicsLayer { }` block sets, as Compose's `GraphicsLayerScope`: the drawing only, not layout. */
public interface GraphicsLayerScope {
    public var scaleX: Float
    public var scaleY: Float
    public var alpha: Float
    /** In dp. */
    public var translationX: Float
    /** In dp. */
    public var translationY: Float
    public var transformOrigin: TransformOrigin
}

internal class GraphicsLayerValues : GraphicsLayerScope {
    override var scaleX: Float = 1f
    override var scaleY: Float = 1f
    override var alpha: Float = 1f
    override var translationX: Float = 0f
    override var translationY: Float = 0f
    override var transformOrigin: TransformOrigin = TransformOrigin.Center
}

/** A graphics layer in a chain: [block] is run once a frame, so the values it reads don't recompose. */
internal class GraphicsLayerElement(val block: GraphicsLayerScope.() -> Unit) : Modifier.Element

/**
 * Moves, scales and fades what the widget and its children draw, as Compose's `graphicsLayer`:
 * its layout and hit-testing are untouched. Over Raven's render transform and opacity.
 */
public fun Modifier.graphicsLayer(
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    alpha: Float = 1f,
    translationX: Float = 0f,
    translationY: Float = 0f,
    transformOrigin: TransformOrigin = TransformOrigin.Center,
): Modifier = graphicsLayer {
    this.scaleX = scaleX
    this.scaleY = scaleY
    this.alpha = alpha
    this.translationX = translationX
    this.translationY = translationY
    this.transformOrigin = transformOrigin
}

/**
 * As `graphicsLayer(...)`, its values set by [block], which is run once a frame rather than in
 * composition: an animated value it reads moves the drawing without recomposing.
 */
public fun Modifier.graphicsLayer(block: GraphicsLayerScope.() -> Unit): Modifier = this then GraphicsLayerElement(block)
