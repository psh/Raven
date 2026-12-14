@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.graphics.vector

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import raven.cinterop.Rid
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.SolidColor
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.StrokeJoin
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.painter.BitmapPainter
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.painter.TextureRegion
import raven.compose.ui.graphics.painter.decodeToSvgPainter
import raven.compose.ui.LocalRavenHost
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * An [ImageVector] as a painter, as Compose's `rememberVectorPainter`: written out as SVG and drawn
 * by Raven's SVG reader, again at each size and density it is shown at, so it stays sharp. Its
 * [mask][Painter.mask] is the same vector in `currentColor`, which `Icon` draws in its tint or the
 * text colour around it. A vector of one colour is drawn as that mask alone, tinted with its colour.
 * Mirrored right to left when the vector says [ImageVector.autoMirror]. Its textures are shared
 * with every other painter of an equal vector, and freed when the last leaves the composition.
 */
@Composable
public fun rememberVectorPainter(image: ImageVector): Painter {
    val mirrored = image.autoMirror && LocalLayoutDirection.current == LayoutDirection.Rtl
    val host = LocalRavenHost.current
    val painter = remember(host, image, mirrored) {
        VectorPainter(image, mirrored, host.caches.getOrPut(VectorTextures.CacheKey) { VectorTextures() })
    }
    DisposableEffect(painter) { onDispose { painter.close() } }
    return painter
}

/**
 * A vector's textures: its mask in `currentColor`, and, for a vector of several colours, its own
 * colours too, made the first time an `Image` shows it. Both come from the host's [VectorTextures].
 */
public class VectorPainter internal constructor(
    public val image: ImageVector,
    private val mirrored: Boolean,
    private val textures: VectorTextures,
) : Painter() {
    private val colour = image.singleColour
    private var maskTexture: VectorTextures.Entry? = null
    private var colourTexture: VectorTextures.Entry? = null
    private var closed = false

    private fun maskEntry(): VectorTextures.Entry = maskTexture ?: acquire(mask = true) { image.maskSvg(mirrored) }.also { maskTexture = it }

    private fun shownEntry(): VectorTextures.Entry =
        if (colour.isSpecified) maskEntry() else colourTexture ?: acquire(mask = false) { image.toSvg(currentColor = false, mirrored = mirrored) }.also { colourTexture = it }

    private fun acquire(mask: Boolean, svg: () -> String): VectorTextures.Entry {
        check(!closed) { "the painter of ${image.name} left the composition" }
        return textures.acquire(VectorTextures.Key(image, mirrored, mask), svg)
    }

    @InternalComposeRavenApi
    override val texture: Rid get() = shownEntry().painter.texture

    @InternalComposeRavenApi
    override val region: TextureRegion get() = TextureRegion.Whole

    @InternalComposeRavenApi
    override fun addViewer(widget: Rid): Unit = shownEntry().painter.addViewer(widget)

    @InternalComposeRavenApi
    override val intrinsicTint: Color get() = colour

    @InternalComposeRavenApi
    override val mask: Painter = Mask()

    /** Lets go of its textures; the last painter of a vector frees them. */
    internal fun close() {
        if (closed) return
        closed = true
        maskTexture?.let { textures.release(it) }
        colourTexture?.let { textures.release(it) }
        maskTexture = null
        colourTexture = null
    }

    override fun toString(): String = "VectorPainter(${image.name})"

    /** The vector in `currentColor`, for `Icon`. */
    private inner class Mask : Painter() {
        override val texture: Rid get() = maskEntry().painter.texture
        override val region: TextureRegion get() = TextureRegion.Whole
        override fun addViewer(widget: Rid): Unit = maskEntry().painter.addViewer(widget)
        override val mask: Painter get() = this
        override fun toString(): String = "VectorPainter(${image.name}).mask"
    }
}

/**
 * The vector textures of a host, shared between painters: one per vector, mirroring and kind
 * (mask or colours), counted, and freed when the last painter lets go. Raven draws a shared SVG
 * texture at the largest size it is shown at in a frame, so one texture serves every size.
 */
internal class VectorTextures {
    data class Key(val image: ImageVector, val mirrored: Boolean, val mask: Boolean)

    class Entry(val key: Key, val painter: BitmapPainter) {
        var references = 0
    }

    private val entries = HashMap<Key, Entry>()

    /** How many textures are held: for tests. */
    val size: Int get() = entries.size

    fun acquire(key: Key, svg: () -> String): Entry =
        entries.getOrPut(key) { Entry(key, svgPainter(svg())) }.also { it.references++ }

    fun release(entry: Entry) {
        if (--entry.references > 0) return
        if (entries[entry.key] === entry) entries.remove(entry.key)
        entry.painter.image.close()
    }

    companion object {
        /** The host cache's key. */
        val CacheKey: Any = Any()

        fun svgPainter(svg: String): BitmapPainter = svg.encodeToByteArray().decodeToSvgPainter(0f) as BitmapPainter
    }
}

/**
 * This vector in `currentColor`, for its mask: a baked vector's own text, flipped across for
 * [mirrored]; otherwise written from its nodes.
 */
internal fun ImageVector.maskSvg(mirrored: Boolean): String {
    val baked = svg ?: return toSvg(currentColor = true, mirrored = mirrored)
    if (!mirrored) return baked
    val open = baked.indexOf('>') + 1
    val close = baked.lastIndexOf("</svg>")
    return baked.substring(0, open) + "<g transform=\"matrix(-1 0 0 1 " + number(viewportWidth) + " 0)\">" +
        baked.substring(open, close) + "</g>" + baked.substring(close)
}

// ------------------------------------------------------------------------------------------------
// The SVG writer.

/**
 * This vector as SVG text: groups as `<g transform>` (Compose's order: to the pivot, rotated,
 * scaled, back, then moved), clips as `<clipPath>`, paths with their fill rule, colours, alphas and
 * strokes. With [currentColor], every paint is `currentColor`, so Raven draws it in the tint or the
 * text colour; [mirrored] flips it across. A [tintColor][ImageVector.tintColor] paints every path.
 */
internal fun ImageVector.toSvg(currentColor: Boolean, mirrored: Boolean): String = buildString {
    append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(number(defaultWidth.value))
    append("\" height=\"").append(number(defaultHeight.value))
    append("\" viewBox=\"0 0 ").append(number(viewportWidth)).append(' ').append(number(viewportHeight)).append("\">")
    var clips = 0
    fun paint(brush: Brush?): String? = when {
        brush == null -> null
        currentColor -> "currentColor"
        tintColor.isSpecified -> colour(tintColor)
        brush is SolidColor -> colour(brush.value)
        // A brush SVG can't give from here (none yet): black, as a missing paint is.
        else -> "#000000"
    }
    // In currentColor a solid paint keeps its own alpha, so the mask has each path's.
    fun opacity(brush: Brush?, alpha: Float): Float = when {
        brush !is SolidColor -> alpha
        tintColor.isSpecified && !currentColor -> alpha * tintColor.alpha
        else -> alpha * brush.value.alpha
    }
    fun node(node: VectorNode) {
        when (node) {
            is VectorGroup -> {
                val transform = node.transform()
                val clip = node.clipPathData.takeIf { it.isNotEmpty() }?.let { data ->
                    val id = "c${clips++}"
                    append("<clipPath id=\"").append(id).append("\"><path d=\"").append(pathData(data)).append("\"/></clipPath>")
                    id
                }
                append("<g")
                if (transform != null) append(" transform=\"").append(transform).append('"')
                if (clip != null) append(" clip-path=\"url(#").append(clip).append(")\"")
                append('>')
                node.children.forEach { node(it) }
                append("</g>")
            }
            is VectorPath -> {
                append("<path d=\"").append(pathData(node.pathData)).append('"')
                val fill = paint(node.fill)
                append(" fill=\"").append(fill ?: "none").append('"')
                if (fill != null) {
                    val alpha = opacity(node.fill, node.fillAlpha)
                    if (alpha != 1f) append(" fill-opacity=\"").append(number(alpha)).append('"')
                    if (node.pathFillType == PathFillType.EvenOdd) append(" fill-rule=\"evenodd\"")
                }
                val stroke = paint(node.stroke)
                if (stroke != null && node.strokeLineWidth > 0f) {
                    append(" stroke=\"").append(stroke).append("\" stroke-width=\"").append(number(node.strokeLineWidth)).append('"')
                    val alpha = opacity(node.stroke, node.strokeAlpha)
                    if (alpha != 1f) append(" stroke-opacity=\"").append(number(alpha)).append('"')
                    append(" stroke-linecap=\"").append(node.strokeLineCap.svg).append('"')
                    append(" stroke-linejoin=\"").append(node.strokeLineJoin.svg).append('"')
                    append(" stroke-miterlimit=\"").append(number(node.strokeLineMiter)).append('"')
                }
                append("/>")
            }
        }
    }
    if (mirrored) append("<g transform=\"matrix(-1 0 0 1 ").append(number(viewportWidth)).append(" 0)\">")
    root.children.forEach { node(it) }
    if (mirrored) append("</g>")
    append("</svg>")
}

private fun VectorGroup.transform(): String? {
    val moved = translationX != 0f || translationY != 0f
    if (!moved && rotation == 0f && scaleX == 1f && scaleY == 1f) return null
    if (rotation == 0f && scaleX == 1f && scaleY == 1f) return "translate(${number(translationX)} ${number(translationY)})"
    return "translate(${number(translationX + pivotX)} ${number(translationY + pivotY)}) rotate(${number(rotation)}) " +
        "scale(${number(scaleX)} ${number(scaleY)}) translate(${number(-pivotX)} ${number(-pivotY)})"
}

/** [nodes] as an SVG path's `d`. */
internal fun pathData(nodes: List<PathNode>): String = buildString {
    fun command(letter: Char, vararg values: Float) {
        if (isNotEmpty()) append(' ')
        append(letter)
        values.forEach { append(' ').append(number(it)) }
    }
    fun flag(value: Boolean) = if (value) 1f else 0f
    for (node in nodes) {
        when (node) {
            PathNode.Close -> command('Z')
            is PathNode.MoveTo -> command('M', node.x, node.y)
            is PathNode.RelativeMoveTo -> command('m', node.dx, node.dy)
            is PathNode.LineTo -> command('L', node.x, node.y)
            is PathNode.RelativeLineTo -> command('l', node.dx, node.dy)
            is PathNode.HorizontalTo -> command('H', node.x)
            is PathNode.RelativeHorizontalTo -> command('h', node.dx)
            is PathNode.VerticalTo -> command('V', node.y)
            is PathNode.RelativeVerticalTo -> command('v', node.dy)
            is PathNode.CurveTo -> command('C', node.x1, node.y1, node.x2, node.y2, node.x3, node.y3)
            is PathNode.RelativeCurveTo -> command('c', node.dx1, node.dy1, node.dx2, node.dy2, node.dx3, node.dy3)
            is PathNode.ReflectiveCurveTo -> command('S', node.x1, node.y1, node.x2, node.y2)
            is PathNode.RelativeReflectiveCurveTo -> command('s', node.dx1, node.dy1, node.dx2, node.dy2)
            is PathNode.QuadTo -> command('Q', node.x1, node.y1, node.x2, node.y2)
            is PathNode.RelativeQuadTo -> command('q', node.dx1, node.dy1, node.dx2, node.dy2)
            is PathNode.ReflectiveQuadTo -> command('T', node.x, node.y)
            is PathNode.RelativeReflectiveQuadTo -> command('t', node.dx, node.dy)
            is PathNode.ArcTo -> command(
                'A', node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta,
                flag(node.isMoreThanHalf), flag(node.isPositiveArc), node.arcStartX, node.arcStartY,
            )
            is PathNode.RelativeArcTo -> command(
                'a', node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta,
                flag(node.isMoreThanHalf), flag(node.isPositiveArc), node.arcStartDx, node.arcStartDy,
            )
        }
    }
}

/** [value] in plain decimal, to four places, with no exponent (SVG readers differ on those). */
internal fun number(value: Float): String {
    val scaled = (value.toDouble() * 10_000).roundToLong()
    if (scaled == 0L) return "0"
    val sign = if (scaled < 0) "-" else ""
    val whole = abs(scaled) / 10_000
    val fraction = (abs(scaled) % 10_000).toString().padStart(4, '0').trimEnd('0')
    return if (fraction.isEmpty()) "$sign$whole" else "$sign$whole.$fraction"
}

private fun colour(color: Color): String {
    fun hex(channel: Float) = (channel * 255f + 0.5f).toInt().coerceIn(0, 255).toString(16).padStart(2, '0')
    return "#" + hex(color.red) + hex(color.green) + hex(color.blue)
}

private val StrokeCap.svg: String get() = when (this) {
    StrokeCap.Butt -> "butt"
    StrokeCap.Round -> "round"
    StrokeCap.Square -> "square"
}

private val StrokeJoin.svg: String get() = when (this) {
    StrokeJoin.Miter -> "miter"
    StrokeJoin.Round -> "round"
    StrokeJoin.Bevel -> "bevel"
}
