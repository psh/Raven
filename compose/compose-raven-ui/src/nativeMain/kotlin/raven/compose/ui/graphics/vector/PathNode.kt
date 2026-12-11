package raven.compose.ui.graphics.vector

import androidx.compose.runtime.Immutable

/** One command of a vector path, as Compose's and SVG's: the relative ones move from where the last ended. */
@Immutable
public sealed class PathNode {
    public data object Close : PathNode()
    public data class MoveTo(val x: Float, val y: Float) : PathNode()
    public data class RelativeMoveTo(val dx: Float, val dy: Float) : PathNode()
    public data class LineTo(val x: Float, val y: Float) : PathNode()
    public data class RelativeLineTo(val dx: Float, val dy: Float) : PathNode()
    public data class HorizontalTo(val x: Float) : PathNode()
    public data class RelativeHorizontalTo(val dx: Float) : PathNode()
    public data class VerticalTo(val y: Float) : PathNode()
    public data class RelativeVerticalTo(val dy: Float) : PathNode()
    public data class CurveTo(val x1: Float, val y1: Float, val x2: Float, val y2: Float, val x3: Float, val y3: Float) : PathNode()
    public data class RelativeCurveTo(val dx1: Float, val dy1: Float, val dx2: Float, val dy2: Float, val dx3: Float, val dy3: Float) : PathNode()
    public data class ReflectiveCurveTo(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : PathNode()
    public data class RelativeReflectiveCurveTo(val dx1: Float, val dy1: Float, val dx2: Float, val dy2: Float) : PathNode()
    public data class QuadTo(val x1: Float, val y1: Float, val x2: Float, val y2: Float) : PathNode()
    public data class RelativeQuadTo(val dx1: Float, val dy1: Float, val dx2: Float, val dy2: Float) : PathNode()
    public data class ReflectiveQuadTo(val x: Float, val y: Float) : PathNode()
    public data class RelativeReflectiveQuadTo(val dx: Float, val dy: Float) : PathNode()
    public data class ArcTo(
        val horizontalEllipseRadius: Float,
        val verticalEllipseRadius: Float,
        val theta: Float,
        val isMoreThanHalf: Boolean,
        val isPositiveArc: Boolean,
        val arcStartX: Float,
        val arcStartY: Float,
    ) : PathNode()
    public data class RelativeArcTo(
        val horizontalEllipseRadius: Float,
        val verticalEllipseRadius: Float,
        val theta: Float,
        val isMoreThanHalf: Boolean,
        val isPositiveArc: Boolean,
        val arcStartDx: Float,
        val arcStartDy: Float,
    ) : PathNode()
}

/** Builds a path's [nodes] command by command, as Compose's. */
public class PathBuilder {
    private val list = ArrayList<PathNode>()

    /** The commands so far. */
    public val nodes: List<PathNode> get() = list

    public fun close(): PathBuilder = add(PathNode.Close)
    public fun moveTo(x: Float, y: Float): PathBuilder = add(PathNode.MoveTo(x, y))
    public fun moveToRelative(dx: Float, dy: Float): PathBuilder = add(PathNode.RelativeMoveTo(dx, dy))
    public fun lineTo(x: Float, y: Float): PathBuilder = add(PathNode.LineTo(x, y))
    public fun lineToRelative(dx: Float, dy: Float): PathBuilder = add(PathNode.RelativeLineTo(dx, dy))
    public fun horizontalLineTo(x: Float): PathBuilder = add(PathNode.HorizontalTo(x))
    public fun horizontalLineToRelative(dx: Float): PathBuilder = add(PathNode.RelativeHorizontalTo(dx))
    public fun verticalLineTo(y: Float): PathBuilder = add(PathNode.VerticalTo(y))
    public fun verticalLineToRelative(dy: Float): PathBuilder = add(PathNode.RelativeVerticalTo(dy))
    public fun curveTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float): PathBuilder = add(PathNode.CurveTo(x1, y1, x2, y2, x3, y3))
    public fun curveToRelative(dx1: Float, dy1: Float, dx2: Float, dy2: Float, dx3: Float, dy3: Float): PathBuilder =
        add(PathNode.RelativeCurveTo(dx1, dy1, dx2, dy2, dx3, dy3))
    public fun reflectiveCurveTo(x1: Float, y1: Float, x2: Float, y2: Float): PathBuilder = add(PathNode.ReflectiveCurveTo(x1, y1, x2, y2))
    public fun reflectiveCurveToRelative(dx1: Float, dy1: Float, dx2: Float, dy2: Float): PathBuilder = add(PathNode.RelativeReflectiveCurveTo(dx1, dy1, dx2, dy2))
    public fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float): PathBuilder = add(PathNode.QuadTo(x1, y1, x2, y2))
    public fun quadToRelative(dx1: Float, dy1: Float, dx2: Float, dy2: Float): PathBuilder = add(PathNode.RelativeQuadTo(dx1, dy1, dx2, dy2))
    public fun reflectiveQuadTo(x1: Float, y1: Float): PathBuilder = add(PathNode.ReflectiveQuadTo(x1, y1))
    public fun reflectiveQuadToRelative(dx1: Float, dy1: Float): PathBuilder = add(PathNode.RelativeReflectiveQuadTo(dx1, dy1))
    public fun arcTo(
        horizontalEllipseRadius: Float,
        verticalEllipseRadius: Float,
        theta: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        x1: Float,
        y1: Float,
    ): PathBuilder = add(PathNode.ArcTo(horizontalEllipseRadius, verticalEllipseRadius, theta, isMoreThanHalf, isPositiveArc, x1, y1))
    public fun arcToRelative(
        a: Float,
        b: Float,
        theta: Float,
        isMoreThanHalf: Boolean,
        isPositiveArc: Boolean,
        dx1: Float,
        dy1: Float,
    ): PathBuilder = add(PathNode.RelativeArcTo(a, b, theta, isMoreThanHalf, isPositiveArc, dx1, dy1))

    private fun add(node: PathNode): PathBuilder = apply { list += node }
}
