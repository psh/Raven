package raven.compose.ui

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_WIDGET_IMAGE
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.Rid
import raven.compose.animation.core.LinearEasing
import raven.compose.animation.core.RepeatMode
import raven.compose.animation.core.animateFloat
import raven.compose.animation.core.animateFloatAsState
import raven.compose.animation.core.infiniteRepeatable
import raven.compose.animation.core.rememberInfiniteTransition
import raven.compose.animation.core.tween
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.Rect
import raven.compose.ui.graphics.TransformOrigin
import raven.compose.ui.graphics.drawscope.DrawTurn
import raven.compose.ui.graphics.graphicsLayer
import raven.compose.ui.graphics.rotate
import raven.compose.ui.graphics.vector.PathNode
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Modifier.rotate and rotationZ on an image's picture, and DrawScope's turn (spec section 6, Rotation). */
class RotationTest {
    private val ImageDesc = WidgetDescriptor("Image", R_WIDGET_IMAGE)
    private val BoxDesc = WidgetDescriptor("Box", R_WIDGET_OVERLAY)
    private val turns = mutableListOf<Triple<Float, Float, Float>>()
    private val previousCalls = drawCalls

    @BeforeTest
    fun record() {
        drawCalls = object : DrawCalls() {
            override fun setImageRotation(widget: Rid, degrees: Float, x: Float, y: Float) {
                turns += Triple(degrees, x, y)
                super.setImageRotation(widget, degrees, x, y)
            }
        }
    }

    @AfterTest
    fun restore() {
        drawCalls = previousCalls
    }

    /** A host stepping animations 1/60 s a frame, for [frames] frames after [content] starts. */
    private fun frames(content: @androidx.compose.runtime.Composable () -> Unit, block: RavenHost.() -> Unit) {
        val host = RavenHost(headless = true, animationTimeStep = 1.0 / 60, liveReload = false, followSystemAccessibility = false)
        try {
            host.start { Window(onCloseRequest = {}) { content() } }
            repeat(3) { host.frame() }
            host.block()
        } finally {
            host.close()
        }
        host.error?.let { throw it }
    }

    @Test
    fun aRotateTurnsAnImagesPictureAboutItsOrigin() {
        var angle by mutableStateOf(90f)
        withHost({
            Window(onCloseRequest = {}) {
                RavenWidget(ImageDesc, Modifier.rotate(angle), {})
                RavenWidget(ImageDesc, Modifier.graphicsLayer(rotationZ = 30f, transformOrigin = TransformOrigin(0f, 1f)), {})
            }
        }) {
            assertTrue(Triple(90f, 0.5f, 0.5f) in turns, "$turns")
            assertTrue(Triple(30f, 0f, 1f) in turns, "the layer's origin: $turns")
            angle = 0f
            runUntilIdle()
            assertEquals(Triple(0f, 0.5f, 0.5f), turns.last(), "back upright")
        }
    }

    @Test
    fun aGraphicsLayersAngleIsReadEachFrameWithoutRecomposing() {
        val angle = mutableStateOf(0f)
        var compositions = 0
        frames({
            SideEffect { compositions++ }
            RavenWidget(ImageDesc, Modifier.graphicsLayer { rotationZ = angle.value }, {})
        }) {
            val before = compositions
            angle.value = 45f
            frame()
            frame()
            assertEquals(45f, turns.last().first)
            assertEquals(before, compositions, "the frame read it, the composition didn't")
        }
    }

    @Test
    fun aChevronTurnsByAnAnimatedAngle() {
        var open by mutableStateOf(false)
        frames({
            val angle by animateFloatAsState(if (open) 180f else 0f, tween(200, easing = LinearEasing))
            RavenWidget(ImageDesc, Modifier.graphicsLayer { rotationZ = angle }, {})
        }) {
            open = true
            repeat(6) { frame() }
            val mid = turns.last().first
            assertTrue(mid > 10f && mid < 170f, "partway: $mid")
            repeat(30) { frame() }
            assertEquals(180f, turns.last().first)
        }
    }

    @Test
    fun aSpinnerTurnsOnAnInfiniteTransition() {
        frames({
            val angle by rememberInfiniteTransition().animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Restart))
            RavenWidget(ImageDesc, Modifier.graphicsLayer { rotationZ = angle }, {})
        }) {
            repeat(10) { frame() }
            val a = turns.last().first
            repeat(10) { frame() }
            val b = turns.last().first
            assertTrue(b != a, "still turning: $a then $b")
        }
    }

    @Test
    fun anythingButAnImageStaysUprightWithAWarning() {
        val warnings = mutableListOf<String>()
        val sink = layoutWarningSink
        layoutWarningSink = { warnings += it }
        try {
            withHost({ Window(onCloseRequest = {}) { RavenWidget(BoxDesc, Modifier.rotate(20f), {}) } })
        } finally {
            layoutWarningSink = sink
        }
        assertTrue(turns.isEmpty())
        // warned once a process: an earlier test may have had it
        assertTrue(warnings.all { "Box" in it && "rotation" in it }, "$warnings")
    }

    private fun near(expected: Float, actual: Float) = assertTrue(abs(expected - actual) < 1e-3f, "expected $expected, was $actual")

    @Test
    fun aTurnMapsPointsAboutItsPivotAndComposes() {
        val turn = DrawTurn()
        turn.rotate(90f, Offset(50f, 50f))
        // clockwise on screen: right of the pivot goes below it
        near(50f, turn.mapX(100f, 50f))
        near(100f, turn.mapY(100f, 50f))
        turn.translate(10f, 0f)
        // moved along the turned x axis: down the screen
        near(50f, turn.mapX(100f, 50f))
        near(110f, turn.mapY(100f, 50f))
        turn.rotate(-90f, Offset(0f, 0f))
        near(0f, turn.degrees)
        assertEquals(Rect(0f, 0f, 10f, 10f).width, turn.mapBounds(Rect(0f, 0f, 10f, 10f)).width)
    }

    @Test
    fun aTurnedPathIsAbsoluteWithItsLinesAndArcsTurned() {
        val turn = DrawTurn()
        turn.rotate(90f, Offset(0f, 0f))
        val nodes = turn.map(listOf(PathNode.MoveTo(10f, 0f), PathNode.RelativeHorizontalTo(10f), PathNode.VerticalTo(5f), PathNode.ArcTo(3f, 4f, 0f, false, true, 0f, 0f), PathNode.Close))
        val move = nodes[0] as PathNode.MoveTo
        near(0f, move.x); near(10f, move.y)
        val h = nodes[1] as PathNode.LineTo
        near(0f, h.x); near(20f, h.y)
        val v = nodes[2] as PathNode.LineTo
        near(-5f, v.x); near(20f, v.y)
        val arc = nodes[3] as PathNode.ArcTo
        near(90f, arc.theta)
        assertEquals(3f, arc.horizontalEllipseRadius)
        assertEquals(PathNode.Close, nodes[4])
    }
}
