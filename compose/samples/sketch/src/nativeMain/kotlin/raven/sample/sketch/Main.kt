package raven.sample.sketch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import raven.compose.foundation.Canvas
import raven.compose.foundation.ContextMenuArea
import raven.compose.foundation.ContextMenuItem
import raven.compose.foundation.Text
import raven.compose.foundation.TextButton
import raven.compose.foundation.gestures.awaitEachGesture
import raven.compose.foundation.gestures.rememberTransformableState
import raven.compose.foundation.gestures.transformable
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.application
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.PointerType
import raven.compose.ui.input.pointer.awaitFirstDown
import raven.compose.ui.input.pointer.pointerInput
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

// A sketch pad for a pen, a finger and a trackpad:
//
//   a pen        draws strokes whose width follows its pressure and whose shade its tilt (penTilt);
//                its eraser end erases the strokes it touches
//   a finger     draws too, at a fixed width; a long press on a stroke offers Delete
//   two fingers  pinch to zoom and move together to pan the page (Modifier.transformable), as a
//                trackpad's pinch and Ctrl with the wheel do

fun main() = application {
    Window(onCloseRequest = ::exitApplication, state = rememberWindowState(size = DpSize(900.dp, 640.dp)), title = "Sketch") {
        SketchApp()
    }
}

/** A point of a stroke, in page units, with the stroke's width there. */
data class StrokePoint(val x: Float, val y: Float, val width: Float)

/** A stroke: its points, its shade (1 dark, from an upright pen, to 0.4), and what drew it. */
class Stroke(val type: PointerType, val shade: Float) {
    val points = mutableStateListOf<StrokePoint>()
}

/** The page: its strokes, and the view of it (zoom and pan). */
class Sketch {
    val strokes = mutableStateListOf<Stroke>()
    var zoom by mutableFloatStateOf(1f)
    var pan by mutableStateOf(Offset.Zero)

    /** Where a point of the canvas is on the page. */
    fun toPage(position: Offset): Offset = Offset((position.x - pan.x) / zoom, (position.y - pan.y) / zoom)

    /** Where a point of the page is on the canvas. */
    fun toCanvas(x: Float, y: Float): Offset = Offset(x * zoom + pan.x, y * zoom + pan.y)

    /** The topmost stroke passing within its width (and a little more) of [page]. */
    fun strokeAt(page: Offset, slack: Float = 6f): Stroke? = strokes.lastOrNull { stroke ->
        stroke.points.any { hypot(it.x - page.x, it.y - page.y) <= it.width / 2 + slack }
    }

    /** Removes every stroke [page] touches, as an eraser [radius] wide. */
    fun erase(page: Offset, radius: Float = 10f) {
        strokes.removeAll { stroke -> stroke.points.any { hypot(it.x - page.x, it.y - page.y) <= it.width / 2 + radius } }
    }

    fun transform(zoomChange: Float, panChange: Offset) {
        zoom = (zoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        pan += panChange
    }

    companion object {
        const val MIN_ZOOM = 0.25f
        const val MAX_ZOOM = 8f

        /** The widest a pen's stroke gets, at full pressure; a finger draws half as wide. */
        const val PEN_WIDTH = 10f

        /** A pen's tilt shades its stroke: upright is darkest, 60 degrees and more the lightest. */
        fun shadeOf(tilt: Offset?): Float {
            if (tilt == null) return 1f
            val leaning = minOf(hypot(tilt.x, tilt.y), 60f) / 60f
            return 1f - 0.6f * leaning
        }
    }
}

@Composable
fun SketchApp(sketch: Sketch = remember { Sketch() }) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Zoom ${(sketch.zoom * 100).roundToInt()}%", Modifier.testTag("zoom"))
            Text("${sketch.strokes.size} strokes", Modifier.testTag("count"))
            TextButton({ sketch.strokes.clear() }, Modifier.testTag("clear")) { Text("Clear") }
        }
        Page(sketch, Modifier.weight(1f).fillMaxWidth())
    }
}

@Composable
private fun Page(sketch: Sketch, modifier: Modifier) {
    // Where a long press (or a right click) was, on the page: the stroke the menu is for.
    var pressedAt by remember { mutableStateOf<Offset?>(null) }
    val transform = rememberTransformableState { zoom, pan, _ -> sketch.transform(zoom, pan) }
    ContextMenuArea({
        val stroke = pressedAt?.let { sketch.strokeAt(it) }
        if (stroke == null) emptyList() else listOf(ContextMenuItem("Delete") { sketch.strokes.remove(stroke) })
    }, modifier = modifier) {
        Box(
            Modifier.fillMaxSize().testTag("page")
                .transformable(transform)
                .pointerInput(sketch) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (currentEvent.button != PointerButton.Primary) {
                            // A finger's long press or a right click: the menu, for the stroke under it.
                            pressedAt = sketch.toPage(down.position)
                            return@awaitEachGesture
                        }
                        down.consume()
                        if (down.type == PointerType.Eraser) {
                            sketch.erase(sketch.toPage(down.position))
                        } else {
                            val stroke = Stroke(down.type, Sketch.shadeOf(down.penTilt))
                            stroke.add(sketch, down.position, down.pressure)
                            sketch.strokes += stroke
                        }
                        val stroke = sketch.strokes.lastOrNull()?.takeIf { down.type != PointerType.Eraser }
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes[0]
                            if (event.type == PointerEventType.Release) break
                            if (event.type != PointerEventType.Move || !change.pressed) continue
                            if (down.type == PointerType.Eraser) sketch.erase(sketch.toPage(change.position)) else stroke?.add(sketch, change.position, change.pressure)
                            change.consume()
                        }
                    }
                },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color(0xFFFAF7F0))
                for (stroke in sketch.strokes) {
                    val ink = Color(0.12f, 0.2f, 0.45f, 0.35f + 0.65f * stroke.shade)
                    val points = stroke.points
                    if (points.size == 1) {
                        val p = points[0]
                        drawCircle(ink, p.width * sketch.zoom / 2, sketch.toCanvas(p.x, p.y))
                    }
                    for (i in 1 until points.size) {
                        val a = points[i - 1]
                        val b = points[i]
                        drawLine(ink, sketch.toCanvas(a.x, a.y), sketch.toCanvas(b.x, b.y), (a.width + b.width) / 2 * sketch.zoom)
                    }
                }
            }
        }
    }
}

/** Adds the point under [position] of the canvas, its width from [pressure]: a pen's, or a finger's fixed width. */
private fun Stroke.add(sketch: Sketch, position: Offset, pressure: Float) {
    val page = sketch.toPage(position)
    val width = if (type == PointerType.Stylus) maxOf(1f, Sketch.PEN_WIDTH * pressure) else Sketch.PEN_WIDTH / 2
    val last = points.lastOrNull()
    // (a move too small to see adds nothing)
    if (last != null && abs(last.x - page.x) < 0.5f && abs(last.y - page.y) < 0.5f) return
    points += StrokePoint(page.x, page.y, width)
}
