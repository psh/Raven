package raven.compose.material.icons

import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.refTo
import kotlinx.cinterop.value
import raven.cinterop.Rimage_decode
import raven.cinterop.Rpixels_free
import raven.compose.ui.graphics.PathFillType
import raven.compose.ui.graphics.vector.ImageVector
import raven.compose.ui.graphics.vector.PathNode
import raven.compose.ui.graphics.vector.VectorPath
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The bundled extended icons, against Compose's material-icons-extended: a sample drawn, chosen for
 * what core never has (even-odd paths, light layers other than 0.3) and for edge cases of names.
 */
class ExtendedIconsTest {
    private val sample = evenOddGetters + oddAlphaGetters + otherGetters

    @Test
    fun theSampleIsHereUnderItsNamesOnCoresIcons() {
        for ((name, getter) in sample) {
            val icon = getter()
            assertEquals(name.removePrefix("Icons."), icon.name, "the name Compose gives it")
            assertEquals(name.startsWith("Icons.AutoMirrored."), icon.autoMirror, "$name mirrors right to left only under AutoMirrored")
            assertEquals(24.dp, icon.defaultWidth, name)
            assertTrue(icon === getter(), "$name is made once")
        }
    }

    @Test
    fun evenOddPathsAndLightLayersAreKept() {
        for ((name, getter) in evenOddGetters) {
            val paths = getter().root.children.map { it as VectorPath }
            assertTrue(paths.any { it.pathFillType == PathFillType.EvenOdd }, "$name has an even-odd path")
        }
        for ((name, getter) in oddAlphaGetters) {
            val alphas = getter().root.children.map { (it as VectorPath).fillAlpha }
            assertTrue(alphas.any { it == 0.2f || it == 0.87f || it == 0.9f }, "$name: $alphas")
        }
    }

    @Test
    fun aBakedIconsTextAndItsRootDrawTheSamePixels() = runRavenTest {
        setContent {}
        for ((name, getter) in sample) assertDrawsAlike(name, getter())
    }

    private fun assertDrawsAlike(name: String, icon: ImageVector) {
        val baked = assertNotNull(icon.bakedSvg, "$name is baked")
        val nodes = icon.root.children.map { it as VectorPath }
        // At 96 pixels, four a unit, so a path read back wrongly shows.
        val big = baked.replace("width=\"24\" height=\"24\"", "width=\"96\" height=\"96\"")
        val fromRoot = buildString {
            append("<svg width=\"96\" height=\"96\" viewBox=\"0 0 24 24\">")
            for (path in nodes) {
                append("<path d=\"").append(svgPathData(path.pathData)).append("\" fill=\"currentColor\"")
                if (path.fillAlpha != 1f) append(" fill-opacity=\"").append(path.fillAlpha).append('"')
                if (path.pathFillType == PathFillType.EvenOdd) append(" fill-rule=\"evenodd\"")
                append("/>")
            }
            append("</svg>")
        }
        val expected = rgba(big)
        val actual = rgba(fromRoot)
        assertEquals(expected.size, actual.size, name)
        val worst = expected.indices.maxOf { abs((expected[it].toInt() and 0xFF) - (actual[it].toInt() and 0xFF)) }
        assertEquals(0, worst, "$name: its root draws as its text does")
    }

    // As CoreIconsTest's: a test module's helpers aren't shared.
    private fun rgba(svg: String): ByteArray = memScoped {
        val bytes = svg.encodeToByteArray()
        val width = alloc<IntVar>()
        val height = alloc<IntVar>()
        val pixels = assertNotNull(Rimage_decode(bytes.refTo(0), bytes.size.toULong(), width.ptr, height.ptr), "Raven can't draw $svg")
        try {
            pixels.readBytes(width.value * height.value * 4)
        } finally {
            Rpixels_free(pixels)
        }
    }

    /** [nodes] as SVG path data, written here so the test doesn't lean on the code it checks. */
    private fun svgPathData(nodes: List<PathNode>): String = nodes.joinToString(" ") { node ->
        fun f(vararg values: Float) = values.joinToString(" ")
        fun b(value: Boolean) = if (value) "1" else "0"
        when (node) {
            PathNode.Close -> "Z"
            is PathNode.MoveTo -> "M ${f(node.x, node.y)}"
            is PathNode.RelativeMoveTo -> "m ${f(node.dx, node.dy)}"
            is PathNode.LineTo -> "L ${f(node.x, node.y)}"
            is PathNode.RelativeLineTo -> "l ${f(node.dx, node.dy)}"
            is PathNode.HorizontalTo -> "H ${f(node.x)}"
            is PathNode.RelativeHorizontalTo -> "h ${f(node.dx)}"
            is PathNode.VerticalTo -> "V ${f(node.y)}"
            is PathNode.RelativeVerticalTo -> "v ${f(node.dy)}"
            is PathNode.CurveTo -> "C ${f(node.x1, node.y1, node.x2, node.y2, node.x3, node.y3)}"
            is PathNode.RelativeCurveTo -> "c ${f(node.dx1, node.dy1, node.dx2, node.dy2, node.dx3, node.dy3)}"
            is PathNode.ReflectiveCurveTo -> "S ${f(node.x1, node.y1, node.x2, node.y2)}"
            is PathNode.RelativeReflectiveCurveTo -> "s ${f(node.dx1, node.dy1, node.dx2, node.dy2)}"
            is PathNode.QuadTo -> "Q ${f(node.x1, node.y1, node.x2, node.y2)}"
            is PathNode.RelativeQuadTo -> "q ${f(node.dx1, node.dy1, node.dx2, node.dy2)}"
            is PathNode.ReflectiveQuadTo -> "T ${f(node.x, node.y)}"
            is PathNode.RelativeReflectiveQuadTo -> "t ${f(node.dx, node.dy)}"
            is PathNode.ArcTo -> "A ${f(node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta)} " +
                "${b(node.isMoreThanHalf)} ${b(node.isPositiveArc)} ${f(node.arcStartX, node.arcStartY)}"
            is PathNode.RelativeArcTo -> "a ${f(node.horizontalEllipseRadius, node.verticalEllipseRadius, node.theta)} " +
                "${b(node.isMoreThanHalf)} ${b(node.isPositiveArc)} ${f(node.arcStartDx, node.arcStartDy)}"
        }
    }
}
