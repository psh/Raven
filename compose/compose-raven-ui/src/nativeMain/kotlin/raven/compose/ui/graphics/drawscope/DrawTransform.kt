package raven.compose.ui.graphics.drawscope

import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.graphics.vector.PathNode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The turn and move a drawing is under (`rotate`, `translate`, `withTransform`): a point p is drawn
 * at R p + t, R a turn by [degrees] clockwise. Rigid only: Raven draws no scaled or skewed shapes.
 */
@PublishedApi
internal class DrawTurn(var degrees: Float = 0f, var c: Float = 1f, var s: Float = 0f, var tx: Float = 0f, var ty: Float = 0f) {
    val isIdentity: Boolean get() = c == 1f && s == 0f && tx == 0f && ty == 0f
    val isTurned: Boolean get() = c != 1f || s != 0f

    fun copy(): DrawTurn = DrawTurn(degrees, c, s, tx, ty)

    fun set(other: DrawTurn) {
        degrees = other.degrees
        c = other.c
        s = other.s
        tx = other.tx
        ty = other.ty
    }

    fun mapX(x: Float, y: Float): Float = c * x - s * y + tx
    fun mapY(x: Float, y: Float): Float = s * x + c * y + ty
    fun map(p: Offset): Offset = Offset(mapX(p.x, p.y), mapY(p.x, p.y))

    /** The box around [rect] once turned. */
    fun mapBounds(rect: Rect): Rect {
        val xs = floatArrayOf(mapX(rect.left, rect.top), mapX(rect.right, rect.top), mapX(rect.right, rect.bottom), mapX(rect.left, rect.bottom))
        val ys = floatArrayOf(mapY(rect.left, rect.top), mapY(rect.right, rect.top), mapY(rect.right, rect.bottom), mapY(rect.left, rect.bottom))
        return Rect(xs.min(), ys.min(), xs.max(), ys.max())
    }

    /** Turned by [by] degrees about [pivot], in the drawing's coordinates now. */
    fun rotate(by: Float, pivot: Offset) {
        val r = by * (PI.toFloat() / 180f)
        val dc = cos(r)
        val ds = sin(r)
        // pivot - Rd pivot, then through the turn so far
        val qx = pivot.x - (dc * pivot.x - ds * pivot.y)
        val qy = pivot.y - (ds * pivot.x + dc * pivot.y)
        tx += c * qx - s * qy
        ty += s * qx + c * qy
        val nc = c * dc - s * ds
        val ns = s * dc + c * ds
        c = nc
        s = ns
        degrees += by
    }

    /** Moved by ([dx], [dy]) in the drawing's coordinates now. */
    fun translate(dx: Float, dy: Float) {
        tx += c * dx - s * dy
        ty += s * dx + c * dy
    }

    /** [nodes] made absolute and turned: horizontal and vertical lines become lines, reflections explicit. */
    fun map(nodes: List<PathNode>): List<PathNode> {
        val out = ArrayList<PathNode>(nodes.size)
        var x = 0f
        var y = 0f
        var startX = 0f
        var startY = 0f
        // the last control point of a cubic, and of a quadratic, for reflections (NaN: none)
        var cubicX = Float.NaN
        var cubicY = Float.NaN
        var quadX = Float.NaN
        var quadY = Float.NaN
        fun lineTo(nx: Float, ny: Float) {
            out += PathNode.LineTo(mapX(nx, ny), mapY(nx, ny))
            x = nx
            y = ny
        }
        fun cubic(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            out += PathNode.CurveTo(mapX(x1, y1), mapY(x1, y1), mapX(x2, y2), mapY(x2, y2), mapX(x3, y3), mapY(x3, y3))
            cubicX = x2
            cubicY = y2
            x = x3
            y = y3
        }
        fun quad(x1: Float, y1: Float, x2: Float, y2: Float) {
            out += PathNode.QuadTo(mapX(x1, y1), mapY(x1, y1), mapX(x2, y2), mapY(x2, y2))
            quadX = x1
            quadY = y1
            x = x2
            y = y2
        }
        fun arc(node: PathNode, rx: Float, ry: Float, theta: Float, large: Boolean, positive: Boolean, ex: Float, ey: Float) {
            out += PathNode.ArcTo(rx, ry, theta + degrees, large, positive, mapX(ex, ey), mapY(ex, ey))
            x = ex
            y = ey
        }
        for (node in nodes) {
            val wasCubic = node is PathNode.CurveTo || node is PathNode.RelativeCurveTo || node is PathNode.ReflectiveCurveTo || node is PathNode.RelativeReflectiveCurveTo
            val wasQuad = node is PathNode.QuadTo || node is PathNode.RelativeQuadTo || node is PathNode.ReflectiveQuadTo || node is PathNode.RelativeReflectiveQuadTo
            // a reflection mirrors the last control point of a curve of its kind just before, else the current point
            val reflectCubicX = if (cubicX.isNaN()) x else 2 * x - cubicX
            val reflectCubicY = if (cubicY.isNaN()) y else 2 * y - cubicY
            val reflectQuadX = if (quadX.isNaN()) x else 2 * x - quadX
            val reflectQuadY = if (quadY.isNaN()) y else 2 * y - quadY
            when (node) {
                PathNode.Close -> {
                    out += PathNode.Close
                    x = startX
                    y = startY
                }
                is PathNode.MoveTo -> {
                    out += PathNode.MoveTo(mapX(node.x, node.y), mapY(node.x, node.y))
                    x = node.x; y = node.y; startX = x; startY = y
                }
                is PathNode.RelativeMoveTo -> {
                    val nx = x + node.dx
                    val ny = y + node.dy
                    out += PathNode.MoveTo(mapX(nx, ny), mapY(nx, ny))
                    x = nx; y = ny; startX = x; startY = y
                }
                is PathNode.LineTo -> lineTo(node.x, node.y)
                is PathNode.RelativeLineTo -> lineTo(x + node.dx, y + node.dy)
                is PathNode.HorizontalTo -> lineTo(node.x, y)
                is PathNode.RelativeHorizontalTo -> lineTo(x + node.dx, y)
                is PathNode.VerticalTo -> lineTo(x, node.y)
                is PathNode.RelativeVerticalTo -> lineTo(x, y + node.dy)
                is PathNode.CurveTo -> cubic(node.x1, node.y1, node.x2, node.y2, node.x3, node.y3)
                is PathNode.RelativeCurveTo -> cubic(x + node.dx1, y + node.dy1, x + node.dx2, y + node.dy2, x + node.dx3, y + node.dy3)
                is PathNode.ReflectiveCurveTo -> cubic(reflectCubicX, reflectCubicY, node.x1, node.y1, node.x2, node.y2)
                is PathNode.RelativeReflectiveCurveTo -> cubic(reflectCubicX, reflectCubicY, x + node.dx1, y + node.dy1, x + node.dx2, y + node.dy2)
                is PathNode.QuadTo -> quad(node.x1, node.y1, node.x2, node.y2)
                is PathNode.RelativeQuadTo -> quad(x + node.dx1, y + node.dy1, x + node.dx2, y + node.dy2)
                is PathNode.ReflectiveQuadTo -> quad(reflectQuadX, reflectQuadY, node.x, node.y)
                is PathNode.RelativeReflectiveQuadTo -> quad(reflectQuadX, reflectQuadY, x + node.dx, y + node.dy)
                is PathNode.ArcTo -> arc(node, node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta, node.isMoreThanHalf, node.isPositiveArc, node.arcStartX, node.arcStartY)
                is PathNode.RelativeArcTo -> arc(node, node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta, node.isMoreThanHalf, node.isPositiveArc, x + node.arcStartDx, y + node.arcStartDy)
            }
            if (!wasCubic) { cubicX = Float.NaN; cubicY = Float.NaN }
            if (!wasQuad) { quadX = Float.NaN; quadY = Float.NaN }
        }
        return out
    }
}

/**
 * What a `withTransform` block turns and moves the drawing by, as Compose's. Raven draws rigid
 * shapes only: [scale] and [inset] are taken and ignored, with a warning (section 12).
 */
public interface DrawTransform {
    /** Turned [degrees] clockwise about [pivot] (the middle by default). */
    public fun rotate(degrees: Float, pivot: Offset)

    /** Moved by [left], [top]. */
    public fun translate(left: Float = 0f, top: Float = 0f)

    /** Not drawn: Raven draws no scaled shapes, so it is ignored with a warning. */
    public fun scale(scaleX: Float, scaleY: Float, pivot: Offset)

    /** Not drawn: ignored with a warning. */
    public fun inset(left: Float, top: Float, right: Float, bottom: Float)
}

/** Turned by [degrees] about the middle of what is drawn on. */
public fun DrawTransform.rotate(degrees: Float): Unit = rotate(degrees, center)

/** The middle of what a [DrawTransform] turns, for its defaults. */
private val DrawTransform.center: Offset get() = (this as ScopeTransform).scope.center

@PublishedApi
internal class ScopeTransform(@PublishedApi internal val scope: DrawScope) : DrawTransform {
    override fun rotate(degrees: Float, pivot: Offset) = scope.turn.rotate(degrees, pivot)

    override fun translate(left: Float, top: Float) = scope.turn.translate(left, top)

    override fun scale(scaleX: Float, scaleY: Float, pivot: Offset) {
        if (scaleX != 1f || scaleY != 1f) raven.compose.ui.warnOnce("DrawScope: Raven draws no scaled shapes, so withTransform's scale is ignored")
    }

    override fun inset(left: Float, top: Float, right: Float, bottom: Float) {
        if (left != 0f || top != 0f || right != 0f || bottom != 0f) raven.compose.ui.warnOnce("DrawScope: withTransform's inset is ignored")
    }
}

/** Draws [block] turned [degrees] clockwise about [pivot], as Compose's. */
public inline fun DrawScope.rotate(degrees: Float, pivot: Offset = center, block: DrawScope.() -> Unit) {
    val saved = turn.copy()
    turn.rotate(degrees, pivot)
    try {
        block()
    } finally {
        turn.set(saved)
    }
}

/** Draws [block] turned [radians] clockwise about [pivot], as Compose's. */
public inline fun DrawScope.rotateRad(radians: Float, pivot: Offset = center, block: DrawScope.() -> Unit): Unit =
    rotate(radians * (180f / PI.toFloat()), pivot, block)

/** Draws [block] moved by [left], [top], as Compose's. */
public inline fun DrawScope.translate(left: Float = 0f, top: Float = 0f, block: DrawScope.() -> Unit) {
    val saved = turn.copy()
    turn.translate(left, top)
    try {
        block()
    } finally {
        turn.set(saved)
    }
}

/** Draws [drawBlock] under what [transformBlock] sets, as Compose's. */
public inline fun DrawScope.withTransform(transformBlock: DrawTransform.() -> Unit, drawBlock: DrawScope.() -> Unit) {
    val saved = turn.copy()
    ScopeTransform(this).transformBlock()
    try {
        drawBlock()
    } finally {
        turn.set(saved)
    }
}
