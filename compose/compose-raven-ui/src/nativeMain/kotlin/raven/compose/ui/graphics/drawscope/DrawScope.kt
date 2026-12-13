@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.graphics.drawscope

import raven.compose.ui.unit.resolveSp
import raven.cinterop.Rid
import raven.compose.ui.geometry.Rect
import raven.cinterop.Rdraw_shadow
import raven.compose.ui.unit.LayoutDirection
import cnames.structs.RPainter
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import raven.cinterop.RShaderLook
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_LINE_CAP_BUTT
import raven.cinterop.R_LINE_CAP_ROUND
import raven.cinterop.R_LINE_CAP_SQUARE
import raven.cinterop.R_TRUE
import raven.cinterop.Rdraw_circle
import raven.cinterop.Rdraw_curve
import raven.cinterop.Rdraw_glass
import raven.cinterop.Rdraw_image
import raven.cinterop.Rdraw_image_region
import raven.cinterop.Rdraw_image_rotated
import raven.cinterop.Rdraw_line
import raven.cinterop.Rdraw_polyline
import raven.cinterop.Rdraw_pop_clip_rect
import raven.cinterop.Rdraw_push_clip_rect
import raven.cinterop.Rdraw_rect
import raven.cinterop.Rdraw_rect_outline
import raven.cinterop.Rdraw_shader
import raven.cinterop.Rdraw_text
import raven.cinterop.Rdraw_text_rotated
import raven.cinterop.Rdraw_triangle
import raven.cinterop.Rdraw_triangles
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenHost
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Size
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.EffectStyle
import raven.compose.ui.graphics.ImageBitmap
import raven.compose.ui.graphics.ShaderEffect
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.text.font.FontStyle
import raven.compose.ui.text.font.FontWeight
import raven.compose.ui.text.font.textFont
import raven.compose.ui.text.font.font
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.TextUnit
import raven.compose.ui.unit.isSpecified
import kotlin.math.PI

/** How a shape is drawn: filled, or its outline. */
public sealed interface DrawStyle

/** The shape filled. */
public data object Fill : DrawStyle

/**
 * The shape's outline, [width] thick, as Compose's: a rectangle's and a circle's drawn inside their
 * bounds, a path's and a brush's centred on the outline, its corners joined by [join] (sharp up to
 * [miter] widths) and its ends by [cap].
 */
public data class Stroke(
    val width: Float = 1f,
    val miter: Float = 4f,
    val cap: raven.compose.ui.graphics.StrokeCap = raven.compose.ui.graphics.StrokeCap.Butt,
    val join: raven.compose.ui.graphics.StrokeJoin = raven.compose.ui.graphics.StrokeJoin.Miter,
) : DrawStyle {
    init {
        require(width > 0f) { "a stroke's width must be positive, not $width" }
    }
}

/**
 * What a `Canvas` draws with: Raven's painter, over a widget of [size], in logical units from its top
 * left corner. Raven draws no paths: beside Compose's rectangles, circles and lines, it draws cubic
 * curves, triangles, glass and shader effects. Valid only while the `Canvas` draws.
 */
public open class DrawScope internal constructor(
    private val realPainter: CPointer<RPainter>,
    private val host: RavenHost,
    /** The size of the widget drawn on. */
    public val size: Size,
    /** The direction the widget is laid out in. Drawing isn't mirrored: a drawing that should be reads this. */
    public val layoutDirection: LayoutDirection = LayoutDirection.Ltr,
    // The widget drawn on, whose shapes drawn through SVG are kept between paints; none keeps none.
    private val widget: Rid = R_INVALID_ID,
) {
    // A new paint frees the shapes the last one drew and this one doesn't.
    init {
        if (widget != R_INVALID_ID) host.svgShapes[widget]?.beginPaint()
    }

    /** Draws nothing while true: the half of a `drawWithContent` lambda another canvas draws. */
    internal var muted: Boolean = false

    // (Raven's draws do nothing given no painter)
    private val painter: CPointer<RPainter>? get() = if (muted) null else realPainter

    /** What `rotate`, `translate` and `withTransform` have turned and moved the drawing by. */
    @PublishedApi
    internal val turn: DrawTurn = DrawTurn()

    /** A part of the drawing Raven can't turn, drawn moved but unturned. */
    private fun unturned(what: String) {
        if (turn.isTurned) raven.compose.ui.warnOnce("DrawScope: Raven can't turn $what, so it is drawn unturned")
    }

    private val shapes: SvgShapeCache by lazy {
        if (widget == R_INVALID_ID) SvgShapeCache() else host.svgShapes.getOrPut(widget) { SvgShapeCache() }
    }

    /**
     * [path] filled or stroked with [color] at [alpha], as Compose's `drawPath`: drawn through
     * Raven's SVG reader (spec section 6, Drawing and colour), kept until the path or the paint changes.
     */
    public fun drawPath(path: raven.compose.ui.graphics.Path, color: Color, alpha: Float = 1f, style: DrawStyle = Fill): Unit =
        drawPath(path, raven.compose.ui.graphics.SolidColor(color), alpha, style)

    /** [path] filled or stroked with [brush] at [alpha]: a gradient's coordinates are the canvas's. */
    public fun drawPath(path: raven.compose.ui.graphics.Path, brush: raven.compose.ui.graphics.Brush, alpha: Float = 1f, style: DrawStyle = Fill) {
        if (path.isEmpty) return
        drawShapePath(path, brush, alpha, style, path.getBounds(), Rect(0f, 0f, size.width, size.height))
    }

    /** A path's shape through SVG; under a turn, the turn baked into its points (a gradient stays the canvas's). */
    private fun drawShapePath(path: raven.compose.ui.graphics.Path, brush: raven.compose.ui.graphics.Brush, alpha: Float, style: DrawStyle, bounds: Rect, area: Rect) {
        if (turn.isIdentity) {
            drawSvgShape(raven.compose.ui.graphics.vector.pathData(path.nodes), path.fillType, brush, alpha, style, bounds, area)
        } else {
            drawSvgShape(raven.compose.ui.graphics.vector.pathData(turn.map(path.nodes)), path.fillType, brush, alpha, style, turn.mapBounds(bounds), area)
        }
    }

    /** A rectangle filled or stroked with [brush], as Compose's; a gradient's infinite end is the rectangle's far side. */
    public fun drawRect(brush: raven.compose.ui.graphics.Brush, topLeft: Offset = Offset.Zero, size: Size = this.size, alpha: Float = 1f, style: DrawStyle = Fill) {
        val rect = Rect(topLeft, size)
        val path = raven.compose.ui.graphics.Path().apply { addRect(rect) }
        drawShapePath(path, brush, alpha, style, rect, rect)
    }

    /** A rectangle with corners of [cornerRadius], filled or stroked with [brush]. */
    public fun drawRoundRect(
        brush: raven.compose.ui.graphics.Brush,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        cornerRadius: raven.compose.ui.geometry.CornerRadius = raven.compose.ui.geometry.CornerRadius.Zero,
        alpha: Float = 1f,
        style: DrawStyle = Fill,
    ) {
        val rect = Rect(topLeft, size)
        val path = raven.compose.ui.graphics.Path().apply { addRoundRect(raven.compose.ui.geometry.RoundRect(rect, cornerRadius)) }
        drawShapePath(path, brush, alpha, style, rect, rect)
    }

    /** A circle filled or stroked with [brush]. */
    public fun drawCircle(
        brush: raven.compose.ui.graphics.Brush,
        radius: Float = size.minDimension / 2,
        center: Offset = this.center,
        alpha: Float = 1f,
        style: DrawStyle = Fill,
    ) {
        val rect = Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
        val path = raven.compose.ui.graphics.Path().apply { addOval(rect) }
        drawShapePath(path, brush, alpha, style, rect, rect)
    }

    private fun drawSvgShape(
        data: String,
        fillType: raven.compose.ui.graphics.PathFillType,
        brush: raven.compose.ui.graphics.Brush,
        alpha: Float,
        style: DrawStyle,
        bounds: Rect,
        area: Rect,
    ) {
        if (muted) return
        val drawn = drawnBounds(bounds, style)
        if (drawn.width <= 0f || drawn.height <= 0f) return
        val texture = shapes.texture(shapeSvg(data, fillType, brush, style, drawn, area)) ?: return
        Rdraw_image(painter, texture.texture, drawn.left, drawn.top, drawn.width, drawn.height, 1f, 1f, 1f, alpha.coerceIn(0f, 1f))
    }

    /** The middle of the widget. */
    public val center: Offset get() = size.center

    /** A rectangle, its top left corner at [topLeft]. */
    public fun drawRect(color: Color, topLeft: Offset = Offset.Zero, size: Size = this.size, style: DrawStyle = Fill): Unit =
        drawRoundRect(color, topLeft, size, 0f, style)

    /** A rectangle with corners of [cornerRadius]. */
    public fun drawRoundRect(
        color: Color,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        cornerRadius: Float = 0f,
        style: DrawStyle = Fill,
    ) {
        if (turn.isTurned) {
            // turned: a path, its turn baked in
            val rect = Rect(topLeft, size)
            val path = raven.compose.ui.graphics.Path().apply {
                if (cornerRadius > 0f) addRoundRect(raven.compose.ui.geometry.RoundRect(rect, raven.compose.ui.geometry.CornerRadius(cornerRadius))) else addRect(rect)
            }
            drawShapePath(path, raven.compose.ui.graphics.SolidColor(color), 1f, style, rect, rect)
            return
        }
        val x = topLeft.x + turn.tx
        val y = topLeft.y + turn.ty
        color.toRaven { r, g, b, a ->
            when (style) {
                Fill -> Rdraw_rect(painter, x, y, size.width, size.height, cornerRadius, r, g, b, a)
                is Stroke -> Rdraw_rect_outline(painter, x, y, size.width, size.height, cornerRadius, style.width, r, g, b, a)
            }
        }
    }

    /**
     * A soft shadow or glow: a rectangle at [topLeft] of [size], with corners of [cornerRadius],
     * blurred by [blur]. Offset it for a drop shadow, or draw it under a shape for a glow (Raven's
     * `Rdraw_shadow`). A zero or negative size or blur draws nothing.
     */
    public fun drawShadow(
        color: Color,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        cornerRadius: Float = 0f,
        blur: Float = 8f,
    ) {
        unturned("a shadow")
        val at = turn.map(topLeft)
        color.toRaven { r, g, b, a -> Rdraw_shadow(painter, at.x, at.y, size.width, size.height, cornerRadius, blur, r, g, b, a) }
    }

    /** A circle of [radius] around [center]; its outline is drawn inside it. */
    public fun drawCircle(color: Color, radius: Float = size.minDimension / 2, center: Offset = this.center, style: DrawStyle = Fill): Unit =
        when (style) {
            Fill -> {
                val at = turn.map(center)
                color.toRaven { r, g, b, a -> Rdraw_circle(painter, at.x, at.y, radius, r, g, b, a) }
            }
            is Stroke -> drawRoundRect(color, Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2), radius, style)
        }

    /** A line from [start] to [end], [strokeWidth] thick, with round caps. */
    public fun drawLine(color: Color, start: Offset, end: Offset, strokeWidth: Float = 1f): Unit =
        color.toRaven { r, g, b, a ->
            Rdraw_line(painter, turn.mapX(start.x, start.y), turn.mapY(start.x, start.y), turn.mapX(end.x, end.y), turn.mapY(end.x, end.y), strokeWidth, r, g, b, a)
        }

    /**
     * Lines through many [points] (x, y pairs) of one [color] and [strokeWidth], in one call, each
     * point drawn at [offset] + its coordinates times [scale], joined round where they turn and
     * ended with [cap]. A NaN x ends a line and the next point starts another, so the dashes of a
     * dashed line go in one call. Raven's (`Rdraw_polyline`).
     */
    public fun drawPolyline(
        color: Color,
        points: FloatArray,
        offset: Offset = Offset.Zero,
        scale: Float = 1f,
        strokeWidth: Float = 1f,
        cap: StrokeCap = StrokeCap.Round,
    ) {
        if (points.size < 4) return
        val ravenCap = when (cap) {
            StrokeCap.Butt -> R_LINE_CAP_BUTT
            StrokeCap.Round -> R_LINE_CAP_ROUND
            StrokeCap.Square -> R_LINE_CAP_SQUARE
        }
        if (!turn.isIdentity) {
            // the points turned here, offset and scale applied first (a NaN stays one)
            val turned = FloatArray(points.size)
            for (i in 0 until points.size / 2) {
                val px = offset.x + points[2 * i] * scale
                val py = offset.y + points[2 * i + 1] * scale
                turned[2 * i] = if (px.isNaN()) Float.NaN else turn.mapX(px, py)
                turned[2 * i + 1] = if (px.isNaN()) py else turn.mapY(px, py)
            }
            turned.usePinned { pinned ->
                color.toRaven { r, g, b, a -> Rdraw_polyline(painter, pinned.addressOf(0), turned.size / 2, 0f, 0f, 1f, strokeWidth, ravenCap, r, g, b, a) }
            }
            return
        }
        points.usePinned { pinned ->
            color.toRaven { r, g, b, a -> Rdraw_polyline(painter, pinned.addressOf(0), points.size / 2, offset.x, offset.y, scale, strokeWidth, ravenCap, r, g, b, a) }
        }
    }

    /** A cubic Bézier curve from [start] to [end], pulled by [control1] and [control2]. Raven's. */
    public fun drawCubic(color: Color, start: Offset, control1: Offset, control2: Offset, end: Offset, strokeWidth: Float = 1f): Unit =
        color.toRaven { r, g, b, a ->
            val s0 = turn.map(start)
            val c1 = turn.map(control1)
            val c2 = turn.map(control2)
            val e = turn.map(end)
            Rdraw_curve(painter, s0.x, s0.y, c1.x, c1.y, c2.x, c2.y, e.x, e.y, strokeWidth, r, g, b, a)
        }

    /** A filled triangle. Raven's. */
    public fun drawTriangle(color: Color, p0: Offset, p1: Offset, p2: Offset): Unit =
        color.toRaven { r, g, b, a ->
            val q0 = turn.map(p0)
            val q1 = turn.map(p1)
            val q2 = turn.map(p2)
            Rdraw_triangle(painter, q0.x, q0.y, q1.x, q1.y, q2.x, q2.y, r, g, b, a)
        }

    /**
     * Many filled triangles of one [color] in one call, a mesh such as a triangulated polygon:
     * [vertices] holds six floats a triangle (x0, y0, x1, y1, x2, y2), each point drawn at
     * [offset] + its coordinates times [scale]. They are filled without anti-aliasing, so
     * triangles that share an edge show no seam there and cover no pixel twice; the mesh's outer
     * edges are aliased too, and an outline drawn over them smooths them. Raven's (`Rdraw_triangles`).
     */
    public fun drawTriangles(color: Color, vertices: FloatArray, offset: Offset = Offset.Zero, scale: Float = 1f) {
        if (vertices.size < 6) return
        if (!turn.isIdentity) {
            val turned = FloatArray(vertices.size)
            for (i in 0 until vertices.size / 2) {
                val px = offset.x + vertices[2 * i] * scale
                val py = offset.y + vertices[2 * i + 1] * scale
                turned[2 * i] = turn.mapX(px, py)
                turned[2 * i + 1] = turn.mapY(px, py)
            }
            turned.usePinned { pinned ->
                color.toRaven { r, g, b, a -> Rdraw_triangles(painter, pinned.addressOf(0), turned.size / 6, 0f, 0f, 1f, r, g, b, a) }
            }
            return
        }
        vertices.usePinned { pinned ->
            color.toRaven { r, g, b, a -> Rdraw_triangles(painter, pinned.addressOf(0), vertices.size / 6, offset.x, offset.y, scale, r, g, b, a) }
        }
    }

    /**
     * [text] in [color], its first line's top left corner at [topLeft], at [fontSize] (the theme's when
     * unspecified) in [fontFamily] (the theme's when null), [fontWeight] and [fontStyle] choosing its
     * bold or italic face (Raven draws them from the regular one when the family has none), turned by
     * [rotation] degrees clockwise about [topLeft] (Raven's `Rdraw_text_rotated`).
     */
    public fun drawText(
        text: String,
        topLeft: Offset,
        color: Color,
        fontSize: TextUnit = TextUnit.Unspecified,
        fontFamily: FontFamily? = null,
        rotation: Float = 0f,
        fontWeight: FontWeight? = null,
        fontStyle: FontStyle? = null,
    ) {
        val font = host.textFont(fontFamily, fontWeight, fontStyle)
        val size = fontSize.resolveSp(raven.compose.ui.unit.TextUnit.Unspecified) { raven.cinterop.Rtheme_get_metric(raven.cinterop.R_METRIC_FONT_SIZE) }
        // under a turn: its corner turned, and the text turned with it about that corner
        val at = turn.map(topLeft)
        val degrees = rotation + turn.degrees
        color.toRaven { r, g, b, a ->
            if (degrees == 0f) {
                Rdraw_text(painter, font, size, at.x, at.y, text, r, g, b, a)
            } else {
                Rdraw_text_rotated(painter, font, size, at.x, at.y, degrees * (PI.toFloat() / 180f), text, r, g, b, a)
            }
        }
    }

    /**
     * The part of [image] from [srcOffset], [srcSize] large (in its pixels), stretched over [size]
     * at [topLeft] and multiplied by [tint], turned by [rotation] degrees clockwise about its centre:
     * one icon of a sprite sheet. Raven's (`Rdraw_image_region`, `Rdraw_image_rotated`).
     */
    public fun drawImage(
        image: ImageBitmap,
        srcOffset: IntOffset,
        srcSize: IntSize,
        topLeft: Offset,
        size: Size,
        tint: Color = Color.White,
        rotation: Float = 0f,
    ) {
        if (image.width <= 0 || image.height <= 0) return
        val w = image.width.toFloat()
        val h = image.height.toFloat()
        val u0 = srcOffset.x / w
        val v0 = srcOffset.y / h
        val u1 = (srcOffset.x + srcSize.width) / w
        val v1 = (srcOffset.y + srcSize.height) / h
        drawTexture(image.texture, topLeft, size, u0, v0, u1, v1, tint, rotation)
    }

    /** A texture's part over [size] at [topLeft], turned about its centre by [rotation] and the drawing's turn. */
    private fun drawTexture(texture: Rid, topLeft: Offset, size: Size, u0: Float, v0: Float, u1: Float, v1: Float, tint: Color, rotation: Float) {
        val centre = turn.map(Offset(topLeft.x + size.width / 2, topLeft.y + size.height / 2))
        val x = centre.x - size.width / 2
        val y = centre.y - size.height / 2
        val degrees = rotation + turn.degrees
        tint.toRaven { r, g, b, a ->
            if (degrees == 0f) {
                Rdraw_image_region(painter, texture, x, y, size.width, size.height, u0, v0, u1, v1, r, g, b, a)
            } else {
                Rdraw_image_rotated(painter, texture, x, y, size.width, size.height, u0, v0, u1, v1, degrees * (PI.toFloat() / 180f), r, g, b, a)
            }
        }
    }

    /**
     * [painter]'s whole texture stretched over [size] at [topLeft], multiplied by [tint]. Raven draws
     * a texture whole, so a `BitmapPainter` of part of an image draws all of it.
     */
    public fun drawImage(painter: Painter, topLeft: Offset = Offset.Zero, size: Size = this.size, tint: Color = Color.White) {
        if (turn.isIdentity) {
            tint.toRaven { r, g, b, a -> Rdraw_image(this.painter, painter.texture, topLeft.x, topLeft.y, size.width, size.height, r, g, b, a) }
        } else {
            drawTexture(painter.texture, topLeft, size, 0f, 0f, 1f, 1f, tint, 0f)
        }
    }

    /**
     * A rectangle of glass with corners of [cornerRadius]: what was drawn before it, frosted and bent
     * along its rim, under [tint], whose alpha is its strength. Raven's; it needs a backend with glass.
     */
    public fun drawGlass(topLeft: Offset = Offset.Zero, size: Size = this.size, cornerRadius: Float = 0f, tint: Color = Color.Transparent) {
        unturned("glass")
        val at = turn.map(topLeft)
        tint.toRaven { r, g, b, a -> Rdraw_glass(painter, at.x, at.y, size.width, size.height, cornerRadius, r, g, b, a) }
    }

    /** [effect] drawn over a rectangle, in [style], with corners of [cornerRadius]. Raven's. */
    public fun drawShader(
        effect: ShaderEffect,
        topLeft: Offset = Offset.Zero,
        size: Size = this.size,
        style: EffectStyle = EffectStyle(),
        cornerRadius: Float = 0f,
    ) {
        val shader = effect.shader(host)
        if (shader == R_INVALID_ID) return
        memScoped {
            val look = alloc<RShaderLook>()
            style.fill(look.ptr, shader, cornerRadius)
            unturned("a shader effect")
            val at = turn.map(topLeft)
            Rdraw_shader(painter, shader, at.x, at.y, size.width, size.height, look.ptr)
        }
    }

    /** A clip at its place under the turn: turned, the box around it (Raven clips to upright boxes). */
    @PublishedApi
    internal fun pushClip(x: Float, y: Float, width: Float, height: Float) {
        if (turn.isIdentity) {
            Rdraw_push_clip_rect(painter, x, y, width, height)
            return
        }
        unturned("a clip")
        val box = turn.mapBounds(Rect(x, y, x + width, y + height))
        Rdraw_push_clip_rect(painter, box.left, box.top, box.width, box.height)
    }

    @PublishedApi
    internal fun popClip(): Unit = Rdraw_pop_clip_rect(painter)
}

/**
 * Draws [block] clipped to the rectangle from ([left], [top]) to ([right], [bottom]), as Compose's
 * `clipRect`: an extension, as Compose's is, so code that imports it by name compiles.
 */
public inline fun DrawScope.clipRect(
    left: Float = 0f,
    top: Float = 0f,
    right: Float = size.width,
    bottom: Float = size.height,
    block: DrawScope.() -> Unit,
) {
    pushClip(left, top, right - left, bottom - top)
    try {
        block()
    } finally {
        popClip()
    }
}

/**
 * What a `drawWithContent` lambda draws with, as Compose's: a [DrawScope] with [drawContent]. What it
 * draws before [drawContent] is behind the content, what it draws after is over it. Raven draws the
 * content itself, so it is drawn even where [drawContent] isn't called (section 12).
 */
public class ContentDrawScope internal constructor(
    painter: CPointer<RPainter>,
    host: raven.compose.ui.RavenHost,
    size: Size,
    layoutDirection: LayoutDirection,
    widget: Rid,
    /** Whether this canvas is the one over the content: it draws what comes after drawContent. */
    private val over: Boolean,
) : DrawScope(painter, host, size, layoutDirection, widget) {
    init {
        muted = over
    }

    /** Where the content is drawn: what came before is behind it, what follows over it. */
    public fun drawContent() {
        muted = !over
    }
}
