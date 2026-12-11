@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.Path
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.graphics.drawscope.Stroke
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** drawPath and brushes in a Canvas, and background(brush), through Raven's SVG reader. */
class PathDrawingTest {
    @Test
    fun aCanvasKeepsItsShapesBetweenPaintsAndFreesThemWithIt() = runRavenTest {
        var colour by mutableStateOf(Color.Red)
        var shown by mutableStateOf(true)
        var draws = 0
        setContent {
            if (shown) {
                Canvas(Modifier.size(100.dp)) {
                    draws++
                    val triangle = Path().apply { moveTo(10f, 10f); lineTo(90f, 10f); lineTo(50f, 90f); close() }
                    drawPath(triangle, colour)
                    drawPath(triangle, Color.Black, style = Stroke(2f))
                    drawRect(Brush.verticalGradient(listOf(Color.White, colour)), Offset(0f, 0f), size.copy(height = 10f))
                    drawCircle(Brush.linearGradient(listOf(Color.Blue, Color.Green)), 8f, Offset(50f, 50f), alpha = 0.5f)
                }
            }
        }
        assertTrue(draws > 0, "it drew")
        assertEquals(4, host.svgShapeCount, "one texture a shape")
        colour = Color.Green
        waitForIdle()
        frame()
        assertEquals(4, host.svgShapeCount, "a changed paint makes new ones and frees the old")
        shown = false
        waitForIdle()
        frame()
        assertEquals(0, host.svgShapeCount, "gone with the canvas")
    }

    @Test
    fun aBrushBackgroundIsADrawingDecoration() = runRavenTest {
        setContent {
            Box(Modifier.testTag("box").background(Brush.horizontalGradient(listOf(Color.Red, Color.Blue)), RoundedCornerShape(25)).size(80.dp, 40.dp)) {}
        }
        waitForIdle()
        assertEquals(1, onNodeWithTag("box").fetchNode().decorationWidgets.size)
        assertEquals(1, host.svgShapeCount, "drawn through SVG")
    }
}
