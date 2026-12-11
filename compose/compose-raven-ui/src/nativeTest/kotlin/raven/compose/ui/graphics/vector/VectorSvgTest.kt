package raven.compose.ui.graphics.vector

import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.SolidColor
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.StrokeJoin
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** An ImageVector written out as the SVG Raven's reader draws (Drawing and colour: ImageVector). */
class VectorSvgTest {
    private fun vector(block: ImageVector.Builder.() -> Unit, tint: Color = Color.Unspecified, mirror: Boolean = false) =
        ImageVector.Builder("test", 24.dp, 24.dp, 24f, 24f, tint, mirror).apply(block).build()

    @Test
    fun everyCommandIsWrittenAsSvgsLetter() {
        val nodes = PathBuilder()
            .moveTo(1f, 2f).moveToRelative(1f, 1f).lineTo(3f, 4f).lineToRelative(-1f, 0f)
            .horizontalLineTo(5f).horizontalLineToRelative(1f).verticalLineTo(6f).verticalLineToRelative(-2f)
            .curveTo(1f, 2f, 3f, 4f, 5f, 6f).curveToRelative(1f, 1f, 2f, 2f, 3f, 3f)
            .reflectiveCurveTo(1f, 2f, 3f, 4f).reflectiveCurveToRelative(1f, 1f, 2f, 2f)
            .quadTo(1f, 2f, 3f, 4f).quadToRelative(1f, 1f, 2f, 2f).reflectiveQuadTo(1f, 2f).reflectiveQuadToRelative(1f, 1f)
            .arcTo(2f, 3f, 45f, true, false, 4f, 5f).arcToRelative(2f, 2f, 0f, false, true, 1f, 1f)
            .close().nodes
        assertEquals(
            "M 1 2 m 1 1 L 3 4 l -1 0 H 5 h 1 V 6 v -2 C 1 2 3 4 5 6 c 1 1 2 2 3 3 S 1 2 3 4 s 1 1 2 2 " +
                "Q 1 2 3 4 q 1 1 2 2 T 1 2 t 1 1 A 2 3 45 1 0 4 5 a 2 2 0 0 1 1 1 Z",
            pathData(nodes),
        )
    }

    @Test
    fun numbersAreDecimalWithoutExponents() {
        assertEquals("0", number(0.00001f))
        assertEquals("0.0001", number(0.0001f))
        assertEquals("-1.5", number(-1.5f))
        assertEquals("1200000", number(1.2e6f))
        assertEquals("3.1416", number(3.14159f))
    }

    @Test
    fun aPathKeepsItsFillRuleAlphaAndStroke() {
        val svg = vector({
            path(fill = SolidColor(Color.Red.copy(alpha = 0.5f)), fillAlpha = 0.5f, pathFillType = PathFillType.EvenOdd) { moveTo(0f, 0f); lineTo(1f, 1f) }
            path(stroke = SolidColor(Color.Blue), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Miter) { moveTo(0f, 0f) }
        }).toSvg(currentColor = false, mirrored = false)
        assertEquals(
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"24\" height=\"24\" viewBox=\"0 0 24 24\">" +
                "<path d=\"M 0 0 L 1 1\" fill=\"#ff0000\" fill-opacity=\"0.251\" fill-rule=\"evenodd\"/>" +
                "<path d=\"M 0 0\" fill=\"none\" stroke=\"#0000ff\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"miter\" stroke-miterlimit=\"4\"/>" +
                "</svg>",
            svg,
        )
    }

    @Test
    fun aGroupIsMovedAsComposeMovesItAndClipped() {
        val svg = vector({
            group(rotate = 90f, pivotX = 12f, pivotY = 12f, translationX = 2f, clipPathData = PathBuilder().moveTo(0f, 0f).close().nodes) {
                path(fill = SolidColor(Color.Black)) { moveTo(1f, 1f) }
            }
            group(translationY = 3f) { path(fill = SolidColor(Color.Black)) { moveTo(2f, 2f) } }
        }).toSvg(currentColor = false, mirrored = false)
        assertTrue(
            "<clipPath id=\"c0\"><path d=\"M 0 0 Z\"/></clipPath><g transform=\"translate(14 12) rotate(90) scale(1 1) translate(-12 -12)\" clip-path=\"url(#c0)\">" in svg,
            svg,
        )
        assertTrue("<g transform=\"translate(0 3)\">" in svg, svg)
    }

    @Test
    fun currentColourPaintsEveryPathAndATintOrAMirrorApplies() {
        val block: ImageVector.Builder.() -> Unit = {
            path(fill = SolidColor(Color.Red)) { moveTo(0f, 0f) }
            path(stroke = SolidColor(Color.Blue), strokeLineWidth = 1f) { moveTo(0f, 0f) }
        }
        val icon = vector(block).toSvg(currentColor = true, mirrored = false)
        assertTrue("fill=\"currentColor\"" in icon && "stroke=\"currentColor\"" in icon && "#" !in icon, icon)
        assertTrue("fill=\"#00ff00\"" in vector(block, tint = Color.Green).toSvg(currentColor = false, mirrored = false), "a tint paints every path")
        assertTrue("<g transform=\"matrix(-1 0 0 1 24 0)\">" in vector(block, mirror = true).toSvg(currentColor = false, mirrored = true))
    }

    @Test
    fun theBuilderNestsGroupsAndBuildsOnce() {
        val builder = ImageVector.Builder(defaultWidth = 10.dp, defaultHeight = 10.dp, viewportWidth = 10f, viewportHeight = 10f)
        builder.addGroup("outer").addGroup("inner").addPath(emptyList())
        val built = builder.build()
        val outer = built.root.children.single() as VectorGroup
        assertEquals("outer", outer.name)
        assertEquals("inner", (outer.children.single() as VectorGroup).name, "open groups are closed by build")
        assertFailsWith<IllegalStateException> { builder.addPath(emptyList()) }
    }
}
