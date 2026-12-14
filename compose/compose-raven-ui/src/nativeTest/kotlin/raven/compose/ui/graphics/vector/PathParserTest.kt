package raven.compose.ui.graphics.vector

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** SVG path data read into PathNodes, as Compose's PathParser (Drawing: baked ImageVector). */
class PathParserTest {
    @Test
    fun everyCommandIsReadBackFromWhatTheWriterWrites() {
        val nodes = PathBuilder()
            .moveTo(1f, 2f).moveToRelative(1f, 1f).lineTo(3f, 4f).lineToRelative(-1f, 0f)
            .horizontalLineTo(5f).horizontalLineToRelative(1f).verticalLineTo(6f).verticalLineToRelative(-2f)
            .curveTo(1f, 2f, 3f, 4f, 5f, 6f).curveToRelative(1f, 1f, 2f, 2f, 3f, 3f)
            .reflectiveCurveTo(1f, 2f, 3f, 4f).reflectiveCurveToRelative(1f, 1f, 2f, 2f)
            .quadTo(1f, 2f, 3f, 4f).quadToRelative(1f, 1f, 2f, 2f).reflectiveQuadTo(1f, 2f).reflectiveQuadToRelative(1f, 1f)
            .arcTo(2f, 3f, 45f, true, false, 4f, 5f).arcToRelative(2f, 2f, 0f, false, true, 1f, 1f)
            .close().nodes
        assertEquals(nodes, addPathNodes(pathData(nodes)))
    }

    @Test
    fun compactNumbersAreSplitAsSvgSplitsThem() {
        assertEquals(
            listOf(PathNode.MoveTo(-1f, -2f), PathNode.LineTo(1.5f, 0.5f), PathNode.RelativeLineTo(0.25f, 100f)),
            addPathNodes("M-1-2L1.5.5l.25,1e2"),
        )
        assertEquals(listOf(PathNode.RelativeLineTo(2f, -0.5f)), addPathNodes(" l 2 , -.5 "))
    }

    @Test
    fun pairsAfterAMoveAreLinesAndACommandRepeats() {
        assertEquals(
            listOf(
                PathNode.MoveTo(0f, 0f), PathNode.LineTo(1f, 1f), PathNode.RelativeMoveTo(1f, 0f), PathNode.RelativeLineTo(0f, 1f),
                PathNode.RelativeCurveTo(1f, 2f, 3f, 4f, 5f, 6f), PathNode.RelativeCurveTo(7f, 8f, 9f, 10f, 11f, 12f), PathNode.Close,
            ),
            addPathNodes("M0 0 1 1m1 0 0 1c1 2 3 4 5 6 7 8 9 10 11 12z"),
        )
    }

    @Test
    fun arcFlagsMayBeWrittenTogether() {
        assertEquals(
            listOf(PathNode.RelativeArcTo(1f, 1f, 0f, false, true, 1f, 1f), PathNode.ArcTo(2f, 2f, 30f, true, false, 3f, 4f)),
            addPathNodes("a1 1 0 011 1A2,2,30,1,0,3,4"),
        )
    }

    @Test
    fun nothingReadsAsNoNodesAndTheParserKeepsItsOwn() {
        assertEquals(emptyList(), addPathNodes(null))
        assertEquals(emptyList(), addPathNodes("  "))
        val parser = PathParser().parsePathString("M1 1").addPathNodes(listOf(PathNode.Close))
        assertEquals(listOf(PathNode.MoveTo(1f, 1f), PathNode.Close), parser.toNodes())
        parser.parsePathString("h2")
        assertEquals(listOf(PathNode.RelativeHorizontalTo(2f)), parser.toNodes(), "a new string replaces what was read")
        parser.clear()
        assertTrue(parser.toNodes().isEmpty())
    }

    @Test
    fun whatIsNoPathDataIsRefused() {
        assertFailsWith<IllegalArgumentException> { addPathNodes("M1 1 X2 2") }
        assertFailsWith<IllegalArgumentException> { addPathNodes("1 1") }
        assertFailsWith<IllegalArgumentException> { addPathNodes("M1") }
        assertFailsWith<IllegalArgumentException> { addPathNodes("a1 1 0 2 1 1 1") }
    }
}
