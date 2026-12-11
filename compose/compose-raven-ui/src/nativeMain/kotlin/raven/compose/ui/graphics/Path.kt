package raven.compose.ui.graphics

import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.geometry.RoundRect
import raven.compose.ui.graphics.vector.PathNode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * A shape made of lines and curves, as Compose's `Path`, for `DrawScope.drawPath`. compose-raven
 * draws it through Raven's SVG reader (spec section 6, Drawing and colour). Its bounds include the
 * curves' control points, as Compose's do.
 */
public class Path {
    private val commands = ArrayList<PathNode>()
    private var current = Offset.Zero
    private var subpathStart = Offset.Zero
    private var minX = Float.POSITIVE_INFINITY
    private var minY = Float.POSITIVE_INFINITY
    private var maxX = Float.NEGATIVE_INFINITY
    private var maxY = Float.NEGATIVE_INFINITY

    /** Which parts of a path that crosses itself are filled. */
    public var fillType: PathFillType = PathFillType.NonZero

    /** The commands, for the SVG writer. */
    internal val nodes: List<PathNode> get() = commands

    /** Whether the path has nothing in it. */
    public val isEmpty: Boolean get() = commands.isEmpty()

    public fun moveTo(x: Float, y: Float): Unit = add(PathNode.MoveTo(x, y), Offset(x, y)).also { subpathStart = current }
    public fun relativeMoveTo(dx: Float, dy: Float): Unit = add(PathNode.RelativeMoveTo(dx, dy), current + Offset(dx, dy)).also { subpathStart = current }
    public fun lineTo(x: Float, y: Float): Unit = add(PathNode.LineTo(x, y), Offset(x, y))
    public fun relativeLineTo(dx: Float, dy: Float): Unit = add(PathNode.RelativeLineTo(dx, dy), current + Offset(dx, dy))

    public fun quadraticTo(x1: Float, y1: Float, x2: Float, y2: Float) {
        include(x1, y1)
        add(PathNode.QuadTo(x1, y1, x2, y2), Offset(x2, y2))
    }

    public fun relativeQuadraticTo(dx1: Float, dy1: Float, dx2: Float, dy2: Float) {
        include(current.x + dx1, current.y + dy1)
        add(PathNode.RelativeQuadTo(dx1, dy1, dx2, dy2), current + Offset(dx2, dy2))
    }

    /** As [quadraticTo]: Compose's older name. */
    public fun quadraticBezierTo(x1: Float, y1: Float, x2: Float, y2: Float): Unit = quadraticTo(x1, y1, x2, y2)

    public fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        include(x1, y1)
        include(x2, y2)
        add(PathNode.CurveTo(x1, y1, x2, y2, x3, y3), Offset(x3, y3))
    }

    public fun relativeCubicTo(dx1: Float, dy1: Float, dx2: Float, dy2: Float, dx3: Float, dy3: Float) {
        include(current.x + dx1, current.y + dy1)
        include(current.x + dx2, current.y + dy2)
        add(PathNode.RelativeCurveTo(dx1, dy1, dx2, dy2, dx3, dy3), current + Offset(dx3, dy3))
    }

    /**
     * An arc of the oval in [rect], from [startAngleDegrees] clockwise by [sweepAngleDegrees], as
     * Compose's: joined to the path by a line, or started afresh with [forceMoveTo] (or on an empty path).
     */
    public fun arcTo(rect: Rect, startAngleDegrees: Float, sweepAngleDegrees: Float, forceMoveTo: Boolean) {
        val rx = rect.width / 2
        val ry = rect.height / 2
        val cx = rect.left + rx
        val cy = rect.top + ry
        fun point(degrees: Float): Offset {
            val radians = degrees * PI / 180
            return Offset((cx + rx * cos(radians)).toFloat(), (cy + ry * sin(radians)).toFloat())
        }
        val start = point(startAngleDegrees)
        if (forceMoveTo || commands.isEmpty()) moveTo(start.x, start.y) else lineTo(start.x, start.y)
        // An SVG arc can't go all the way round, so a sweep of more than half is two arcs.
        val sweep = sweepAngleDegrees.coerceIn(-359.99f, 359.99f)
        val half = sweep / 2
        val positive = sweep > 0
        for (end in listOf(startAngleDegrees + half, startAngleDegrees + sweep)) {
            val to = point(end)
            add(PathNode.ArcTo(rx, ry, 0f, false, positive, to.x, to.y), to)
        }
        include(rect.left, rect.top)
        include(rect.right, rect.bottom)
    }

    /** As [arcTo], in radians. */
    public fun arcToRad(rect: Rect, startAngleRadians: Float, sweepAngleRadians: Float, forceMoveTo: Boolean): Unit =
        arcTo(rect, (startAngleRadians * 180 / PI).toFloat(), (sweepAngleRadians * 180 / PI).toFloat(), forceMoveTo)

    /** A closed rectangle. */
    public fun addRect(rect: Rect) {
        moveTo(rect.left, rect.top)
        lineTo(rect.right, rect.top)
        lineTo(rect.right, rect.bottom)
        lineTo(rect.left, rect.bottom)
        close()
    }

    /** A closed oval inside [oval]. */
    public fun addOval(oval: Rect) {
        arcTo(oval, 0f, 359.99f, forceMoveTo = true)
        close()
    }

    /** A closed rectangle with rounded corners. */
    public fun addRoundRect(roundRect: RoundRect) {
        val r = roundRect
        val tl = r.topLeftCornerRadius
        val tr = r.topRightCornerRadius
        val br = r.bottomRightCornerRadius
        val bl = r.bottomLeftCornerRadius
        moveTo(r.left + tl.x, r.top)
        lineTo(r.right - tr.x, r.top)
        if (tr.x > 0f || tr.y > 0f) add(PathNode.ArcTo(tr.x, tr.y, 0f, false, true, r.right, r.top + tr.y), Offset(r.right, r.top + tr.y))
        lineTo(r.right, r.bottom - br.y)
        if (br.x > 0f || br.y > 0f) add(PathNode.ArcTo(br.x, br.y, 0f, false, true, r.right - br.x, r.bottom), Offset(r.right - br.x, r.bottom))
        lineTo(r.left + bl.x, r.bottom)
        if (bl.x > 0f || bl.y > 0f) add(PathNode.ArcTo(bl.x, bl.y, 0f, false, true, r.left, r.bottom - bl.y), Offset(r.left, r.bottom - bl.y))
        lineTo(r.left, r.top + tl.y)
        if (tl.x > 0f || tl.y > 0f) add(PathNode.ArcTo(tl.x, tl.y, 0f, false, true, r.left + tl.x, r.top), Offset(r.left + tl.x, r.top))
        close()
    }

    /** [path]'s commands, moved by [offset]. */
    public fun addPath(path: Path, offset: Offset = Offset.Zero) {
        val moved = if (offset == Offset.Zero) path else path.copy().also { it.translate(offset) }
        for (node in moved.commands) commands += node
        if (!moved.isEmpty) {
            include(moved.minX, moved.minY)
            include(moved.maxX, moved.maxY)
            current = moved.current
            subpathStart = moved.subpathStart
        }
    }

    /** Closes the current part, back to where it started. */
    public fun close() {
        commands += PathNode.Close
        current = subpathStart
    }

    /** Empties the path, keeping its [fillType]. */
    public fun reset() {
        commands.clear()
        current = Offset.Zero
        subpathStart = Offset.Zero
        minX = Float.POSITIVE_INFINITY
        minY = Float.POSITIVE_INFINITY
        maxX = Float.NEGATIVE_INFINITY
        maxY = Float.NEGATIVE_INFINITY
    }

    /** As [reset]. */
    public fun rewind(): Unit = reset()

    /** Moves every point by [offset]. */
    public fun translate(offset: Offset) {
        val moved = commands.map { node ->
            when (node) {
                is PathNode.MoveTo -> PathNode.MoveTo(node.x + offset.x, node.y + offset.y)
                is PathNode.LineTo -> PathNode.LineTo(node.x + offset.x, node.y + offset.y)
                is PathNode.HorizontalTo -> PathNode.HorizontalTo(node.x + offset.x)
                is PathNode.VerticalTo -> PathNode.VerticalTo(node.y + offset.y)
                is PathNode.QuadTo -> PathNode.QuadTo(node.x1 + offset.x, node.y1 + offset.y, node.x2 + offset.x, node.y2 + offset.y)
                is PathNode.CurveTo -> PathNode.CurveTo(
                    node.x1 + offset.x, node.y1 + offset.y, node.x2 + offset.x, node.y2 + offset.y, node.x3 + offset.x, node.y3 + offset.y,
                )
                is PathNode.ArcTo -> node.copy(arcStartX = node.arcStartX + offset.x, arcStartY = node.arcStartY + offset.y)
                else -> node
            }
        }
        commands.clear()
        commands += moved
        if (!isEmpty) {
            minX += offset.x
            maxX += offset.x
            minY += offset.y
            maxY += offset.y
        }
        current += offset
        subpathStart += offset
    }

    /** The smallest rectangle holding every point and control point; [Rect.Zero] when empty. */
    public fun getBounds(): Rect = if (isEmpty || minX > maxX) Rect(0f, 0f, 0f, 0f) else Rect(minX, minY, maxX, maxY)

    private fun copy(): Path = Path().also { other ->
        other.commands += commands
        other.current = current
        other.subpathStart = subpathStart
        other.minX = minX
        other.minY = minY
        other.maxX = maxX
        other.maxY = maxY
        other.fillType = fillType
    }

    private fun add(node: PathNode, to: Offset) {
        commands += node
        include(to.x, to.y)
        current = to
    }

    private fun include(x: Float, y: Float) {
        minX = min(minX, x)
        minY = min(minY, y)
        maxX = max(maxX, x)
        maxY = max(maxY, y)
    }
}
