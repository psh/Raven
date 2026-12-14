package raven.compose.ui.graphics.vector

import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.SolidColor
import raven.compose.ui.graphics.StrokeCap
import raven.compose.ui.graphics.StrokeJoin
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A baked vector: an ImageVector carrying its SVG text (Drawing: baked ImageVector and shared vector textures). */
class BakedVectorTest {
    private val starPath = "M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 9.19 8.63 2 9.24l5.46 4.73L5.82 21z"
    private val starSvg = "<svg width=\"24\" height=\"24\" viewBox=\"0 0 24 24\"><path d=\"$starPath\" fill=\"currentColor\"/></svg>"

    private fun baked(svg: String = starSvg, name: String = "Filled.Star", mirror: Boolean = false) =
        ImageVector.baked(name, 24.dp, 24.dp, 24f, 24f, svg, Color.Black, mirror)

    // The same star as Material's helpers write it, path by path.
    private fun handBuilt(name: String = "Filled.Star") =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            addPathNodes(starPath), fill = SolidColor(Color.Black), strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt, strokeLineJoin = StrokeJoin.Bevel, strokeLineMiter = 1f,
        ).build()

    @Test
    fun itsRootIsReadFromItsTextAsMaterialPathWritesIt() {
        val twoTone = "<svg width=\"24\" height=\"24\" viewBox=\"0 0 24 24\">" +
            "<path d=\"M1 1h2v2z\" fill=\"currentColor\" fill-opacity=\"0.3\"/>" +
            "<path d=\"M0 0h4v4h-4zM1 1v2h2v-2z\" fill=\"currentColor\" fill-rule=\"evenodd\"/></svg>"
        val paths = baked(twoTone).root.children.map { it as VectorPath }
        assertEquals(2, paths.size)
        assertEquals(0.3f, paths[0].fillAlpha)
        assertEquals(PathFillType.NonZero, paths[0].pathFillType)
        assertEquals(1f, paths[1].fillAlpha)
        assertEquals(PathFillType.EvenOdd, paths[1].pathFillType, "the even-odd rule survives the round trip")
        assertEquals(SolidColor(Color.Black), paths[1].fill)
        assertEquals(addPathNodes("M0 0h4v4h-4zM1 1v2h2v-2z"), paths[1].pathData)
    }

    @Test
    fun equalityIsStructuralAndHashingNeverReadsTheRoot() {
        assertEquals(baked(), baked(), "two baked vectors compare by their text")
        assertNotEquals(baked(), baked(starSvg.replace("12 17.27", "12 17.5")))
        assertNotEquals(baked(), baked(name = "Outlined.Star"))
        assertNotEquals(baked(), baked(mirror = true))
        assertEquals(baked(), handBuilt(), "a baked star equals the same star built by hand")
        assertEquals(handBuilt(), baked())
        assertEquals(baked().hashCode(), handBuilt().hashCode())
        assertNotEquals(handBuilt(), baked(starSvg.replace("12 17.27", "12 17.5")))
    }

    @Test
    fun aBakedVectorIsOneColourAndItsMaskIsItsText() {
        val star = baked()
        assertEquals(Color.Black, star.singleColour)
        assertEquals(starSvg, star.maskSvg(mirrored = false), "the text is used as it is")
        assertEquals(
            "<svg width=\"24\" height=\"24\" viewBox=\"0 0 24 24\"><g transform=\"matrix(-1 0 0 1 24 0)\">" +
                "<path d=\"$starPath\" fill=\"currentColor\"/></g></svg>",
            star.maskSvg(mirrored = true),
            "mirrored by wrapping it in a flip",
        )
        assertEquals(Color.Unspecified, star.tintColor)
    }

    @Test
    fun aHandBuiltVectorIsOneColourWhenEverySolidPaintSharesItsRgb() {
        fun vector(block: ImageVector.Builder.() -> Unit, tint: Color = Color.Unspecified) =
            ImageVector.Builder("v", 24.dp, 24.dp, 24f, 24f, tint).apply(block).build()
        val square: PathBuilder.() -> Unit = { moveTo(0f, 0f); lineTo(1f, 0f); lineTo(1f, 1f); close() }
        assertEquals(
            Color.Red,
            vector({ path(fill = SolidColor(Color.Red), pathBuilder = square); path(fill = SolidColor(Color.Red.copy(alpha = 0.3f)), pathBuilder = square) }).singleColour,
            "each path keeps its own alpha",
        )
        assertEquals(
            Color.Unspecified,
            vector({ path(fill = SolidColor(Color.Red), pathBuilder = square); path(fill = SolidColor(Color.Blue), pathBuilder = square) }).singleColour,
        )
        assertEquals(
            Color.Unspecified,
            vector({ path(fill = SolidColor(Color.Red), stroke = SolidColor(Color.Blue), strokeLineWidth = 1f, pathBuilder = square) }).singleColour,
        )
        assertEquals(
            Color.Red,
            vector({ path(fill = SolidColor(Color.Red), stroke = SolidColor(Color.Blue), strokeLineWidth = 0f, pathBuilder = square) }).singleColour,
            "a stroke of no width paints nothing",
        )
        assertEquals(
            Color.Unspecified,
            vector({ path(fill = Brush.linearGradient(listOf(Color.Red, Color.Red)), pathBuilder = square) }).singleColour,
        )
        assertEquals(Color.Green, vector({ path(fill = SolidColor(Color.Blue), pathBuilder = square) }, tint = Color.Green).singleColour)
        assertEquals(Color.Unspecified, vector({}).singleColour, "no paint, no colour")
    }

    @Test
    fun theMaskKeepsEachSolidPaintsAlpha() {
        val svg = ImageVector.Builder("v", 24.dp, 24.dp, 24f, 24f)
            .path(fill = SolidColor(Color.Black.copy(alpha = 0.5f)), fillAlpha = 0.5f) { moveTo(0f, 0f); lineTo(1f, 1f) }
            .build().maskSvg(mirrored = false)
        assertTrue("fill=\"currentColor\" fill-opacity=\"0.251\"" in svg, svg)
    }

    @Test
    fun aVectorWithNoTextHasNone() {
        assertNull(handBuilt().svg)
    }
}
