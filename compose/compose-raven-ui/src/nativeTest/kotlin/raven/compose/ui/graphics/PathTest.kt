package raven.compose.ui.graphics

import raven.compose.ui.geometry.CornerRadius
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.geometry.RoundRect
import raven.compose.ui.graphics.drawscope.Fill
import raven.compose.ui.graphics.drawscope.Stroke
import raven.compose.ui.graphics.drawscope.drawnBounds
import raven.compose.ui.graphics.drawscope.shapeSvg
import raven.compose.ui.graphics.vector.pathData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Path and Brush, written as the SVG Raven's reader draws (Drawing and colour: Path and Brush). */
class PathTest {
    @Test
    fun aPathsCommandsAndBounds() {
        val path = Path().apply {
            moveTo(10f, 10f)
            lineTo(30f, 10f)
            relativeLineTo(0f, 20f)
            quadraticTo(40f, 40f, 20f, 40f)
            cubicTo(0f, 50f, -5f, 30f, 10f, 10f)
            close()
        }
        assertEquals("M 10 10 L 30 10 l 0 20 Q 40 40 20 40 C 0 50 -5 30 10 10 Z", pathData(path.nodes))
        assertEquals(Rect(-5f, 10f, 40f, 50f), path.getBounds(), "the control points count, as Compose's")
        path.translate(Offset(5f, 0f))
        assertEquals(Rect(0f, 10f, 45f, 50f), path.getBounds())
        assertTrue(pathData(path.nodes).startsWith("M 15 10 L 35 10 l 0 20"), "relative commands stay as they are")
        path.reset()
        assertTrue(path.isEmpty)
        assertEquals(Rect(0f, 0f, 0f, 0f), path.getBounds())
    }

    @Test
    fun rectanglesOvalsAndArcs() {
        assertEquals("M 0 0 L 10 0 L 10 5 L 0 5 Z", pathData(Path().apply { addRect(Rect(0f, 0f, 10f, 5f)) }.nodes))
        val oval = Path().apply { addOval(Rect(0f, 0f, 20f, 10f)) }
        assertEquals(Rect(0f, 0f, 20f, 10f), oval.getBounds())
        assertTrue(pathData(oval.nodes).startsWith("M 20 5 A 10 5 0 0 1 "), pathData(oval.nodes))
        val round = Path().apply { addRoundRect(RoundRect(0f, 0f, 20f, 10f, CornerRadius(2f), CornerRadius(2f), CornerRadius(2f), CornerRadius(2f))) }
        assertEquals("M 2 0 L 18 0 A 2 2 0 0 1 20 2 L 20 8 A 2 2 0 0 1 18 10 L 2 10 A 2 2 0 0 1 0 8 L 0 2 A 2 2 0 0 1 2 0 Z", pathData(round.nodes))
        val arc = Path().apply { moveTo(0f, 0f); arcTo(Rect(0f, 0f, 10f, 10f), 0f, 90f, forceMoveTo = false) }
        assertTrue(pathData(arc.nodes).startsWith("M 0 0 L 10 5 A 5 5 0 0 1"), "joined by a line: ${pathData(arc.nodes)}")
    }

    @Test
    fun aGradientIsAnSvgLinearGradientWithItsInfiniteEndAtTheFarSide() {
        val area = Rect(0f, 0f, 100f, 50f)
        val svg = shapeSvg("M 0 0 Z", PathFillType.NonZero, Brush.verticalGradient(listOf(Color.Red, Color.Blue)), Fill, drawnBounds(area, Fill), area)
        assertTrue("<linearGradient id=\"g\" gradientUnits=\"userSpaceOnUse\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"50\">" in svg, svg)
        assertTrue("<stop offset=\"0\" stop-color=\"#ff0000\"/><stop offset=\"1\" stop-color=\"#0000ff\"/>" in svg, svg)
        assertTrue("fill=\"url(#g)\"" in svg)
        val stops = shapeSvg(
            "M 0 0 Z", PathFillType.EvenOdd,
            Brush.horizontalGradient(0f to Color.Red, 0.25f to Color.Green.copy(alpha = 0.5f), 1f to Color.Blue, tileMode = TileMode.Mirror),
            Fill, area, area,
        )
        assertTrue("x2=\"100\" y2=\"0\" spreadMethod=\"reflect\"" in stops, stops)
        assertTrue("<stop offset=\"0.25\" stop-color=\"#00ff00\" stop-opacity=\"0.502\"/>" in stops, stops)
        assertTrue("fill-rule=\"evenodd\"" in stops)
    }

    @Test
    fun aStrokeIsCentredAndReachesPastItsShape() {
        val style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val svg = shapeSvg("M 0 0 L 10 0", PathFillType.NonZero, SolidColor(Color.Black.copy(alpha = 0.5f)), style, Rect(0f, 0f, 10f, 0f), Rect(0f, 0f, 10f, 0f))
        assertTrue("fill=\"none\" stroke=\"#000000\" stroke-width=\"4\" stroke-opacity=\"0.502\" stroke-linecap=\"round\" stroke-linejoin=\"round\"" in svg, svg)
        assertEquals(Rect(-3f, -3f, 13f, 3f), drawnBounds(Rect(0f, 0f, 10f, 0f), style), "half the width, and a unit to spare")
    }
}
