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
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * An [ImageVector] as a painter, as Compose's `rememberVectorPainter`: written out as SVG and drawn
 * by Raven's SVG reader, again at each size and density it is shown at, so it stays sharp. Its
 * [mask] is the same vector in `currentColor`, which `Icon` draws in its tint or the text colour
 * around it. Mirrored right to left when the vector says [ImageVector.autoMirror]. Its textures are
 * freed when it leaves the composition.
 */
@Composable
public fun rememberVectorPainter(image: ImageVector): Painter {
    val mirrored = image.autoMirror && LocalLayoutDirection.current == LayoutDirection.Rtl
    val painter = remember(image, mirrored) { VectorPainter(image, mirrored) }
    DisposableEffect(painter) { onDispose { painter.close() } }
    return painter
}

/** A vector's two textures: in its own colours, and in `currentColor` for an `Icon`. */
public class VectorPainter internal constructor(public val image: ImageVector, mirrored: Boolean) : Painter() {
    private val colours = svgPainter(image.toSvg(currentColor = false, mirrored = mirrored))
    private val currentColour by lazy { svgPainter(image.toSvg(currentColor = true, mirrored = mirrored)) }
    private var maskMade = false

    @InternalComposeRavenApi
    override val texture: Rid get() = colours.texture

    @InternalComposeRavenApi
    override val region: TextureRegion get() = TextureRegion.Whole

    @InternalComposeRavenApi
    override fun addViewer(widget: Rid): Unit = colours.addViewer(widget)

    @InternalComposeRavenApi
    override val mask: Painter get() = currentColour.also { maskMade = true }

    /** Frees both textures. */
    internal fun close() {
        colours.image.close()
        if (maskMade) currentColour.image.close()
    }

    override fun toString(): String = "VectorPainter(${image.name})"

    private companion object {
        fun svgPainter(svg: String): BitmapPainter = svg.encodeToByteArray().decodeToSvgPainter(0f) as BitmapPainter
    }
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
    fun opacity(brush: Brush?, alpha: Float): Float = when {
        currentColor || brush !is SolidColor -> alpha
        tintColor.isSpecified -> alpha * tintColor.alpha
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
