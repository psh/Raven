@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.ui.graphics.drawscope

import kotlinx.cinterop.refTo
import raven.cinterop.R_INVALID_ID
import raven.cinterop.Rid
import raven.cinterop.Rtexture_create_from_svg
import raven.compose.ui.geometry.Rect
import raven.compose.ui.geometry.Size
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.LinearGradient
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.SolidColor
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.StrokeJoin
import raven.compose.ui.graphics.TileMode
import raven.compose.ui.graphics.imageBitmapOf
import raven.compose.ui.graphics.vector.number

/**
 * The shapes one canvas drew through Raven's SVG reader, each a texture kept by its SVG text, so a
 * shape drawn again unchanged costs nothing. Each paint keeps what it drew and frees what the paint
 * before drew and this one didn't; the host frees the rest when the canvas goes.
 */
internal class SvgShapeCache {
    private val textures = HashMap<String, ImageBitmap>()
    private val drawn = HashSet<String>()

    /** How many shapes are kept, for tests. */
    val size: Int get() = textures.size

    /** A paint starts: what the last one didn't draw is freed. */
    fun beginPaint() {
        val unused = textures.keys - drawn
        unused.forEach { textures.remove(it)?.close() }
        drawn.clear()
    }

    /** The texture of [svg], made the first time; null for SVG Raven can't draw. */
    fun texture(svg: String): ImageBitmap? {
        drawn += svg
        textures[svg]?.let { return it }
        val bytes = svg.encodeToByteArray()
        val texture: Rid = Rtexture_create_from_svg(bytes.refTo(0), bytes.size.toULong(), 0f)
        if (texture == R_INVALID_ID) return null
        return imageBitmapOf(texture).also { textures[svg] = it }
    }

    fun close() {
        textures.values.forEach { it.close() }
        textures.clear()
        drawn.clear()
    }
}

/**
 * A shape as SVG over [bounds] (in the canvas's units): its path [data], filled or stroked by
 * [brush] as [style] says. A gradient's coordinates are the canvas's, an infinite one being the far
 * side of [area], as Compose's are.
 */
internal fun shapeSvg(data: String, fillType: PathFillType, brush: Brush, style: DrawStyle, bounds: Rect, area: Rect): String = buildString {
    append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append(number(bounds.width)).append("\" height=\"").append(number(bounds.height))
    append("\" viewBox=\"").append(number(bounds.left)).append(' ').append(number(bounds.top)).append(' ')
    append(number(bounds.width)).append(' ').append(number(bounds.height)).append("\">")
    val paint = when (brush) {
        is SolidColor -> colour(brush.value)
        is LinearGradient -> {
            fun x(value: Float) = if (value.isInfinite()) area.right else value
            fun y(value: Float) = if (value.isInfinite()) area.bottom else value
            append("<defs><linearGradient id=\"g\" gradientUnits=\"userSpaceOnUse\"")
            append(" x1=\"").append(number(x(brush.start.x))).append("\" y1=\"").append(number(y(brush.start.y)))
            append("\" x2=\"").append(number(x(brush.end.x))).append("\" y2=\"").append(number(y(brush.end.y))).append('"')
            when (brush.tileMode) {
                TileMode.Repeated -> append(" spreadMethod=\"repeat\"")
                TileMode.Mirror -> append(" spreadMethod=\"reflect\"")
                TileMode.Clamp, TileMode.Decal -> Unit
            }
            append('>')
            brush.colors.forEachIndexed { i, color ->
                val stop = brush.stops?.get(i) ?: (i.toFloat() / (brush.colors.size - 1))
                append("<stop offset=\"").append(number(stop)).append("\" stop-color=\"").append(hex(color)).append('"')
                if (color.alpha != 1f) append(" stop-opacity=\"").append(number(color.alpha)).append('"')
                append("/>")
            }
            append("</linearGradient></defs>")
            "url(#g)" to 1f
        }
    }
    append("<path d=\"").append(data).append('"')
    when (style) {
        Fill -> {
            append(" fill=\"").append(paint.first).append('"')
            if (paint.second != 1f) append(" fill-opacity=\"").append(number(paint.second)).append('"')
            if (fillType == PathFillType.EvenOdd) append(" fill-rule=\"evenodd\"")
        }
        is Stroke -> {
            append(" fill=\"none\" stroke=\"").append(paint.first).append("\" stroke-width=\"").append(number(style.width)).append('"')
            if (paint.second != 1f) append(" stroke-opacity=\"").append(number(paint.second)).append('"')
            append(" stroke-linecap=\"").append(style.cap.svg).append("\" stroke-linejoin=\"").append(style.join.svg).append('"')
            append(" stroke-miterlimit=\"").append(number(style.miter)).append('"')
        }
    }
    append("/></svg>")
}

/** Where a shape of [bounds] drawn in [style] reaches: a stroke reaches half its width (its miter, at joins) past them. */
internal fun drawnBounds(bounds: Rect, style: DrawStyle): Rect {
    val pad = when (style) {
        Fill -> 1f
        is Stroke -> style.width / 2 * (if (style.join == StrokeJoin.Miter) style.miter.coerceAtLeast(1f) else 1f) + 1f
    }
    return Rect(bounds.left - pad, bounds.top - pad, bounds.right + pad, bounds.bottom + pad)
}

private fun colour(color: Color): Pair<String, Float> = hex(color) to color.alpha

private fun hex(color: Color): String {
    fun two(channel: Float) = (channel * 255f + 0.5f).toInt().coerceIn(0, 255).toString(16).padStart(2, '0')
    return "#" + two(color.red) + two(color.green) + two(color.blue)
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
