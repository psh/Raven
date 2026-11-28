package raven.sample.blocks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import raven.compose.foundation.Block
import raven.compose.foundation.BlockEditor
import raven.compose.foundation.BlockEditorState
import raven.compose.foundation.BlockKind
import raven.compose.foundation.BlockShape
import raven.compose.foundation.Button
import raven.compose.foundation.Canvas
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.HorizontalSplitter
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.padding
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.application
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// A sample of compose-raven's own, as no C example uses BlockEditor: a turtle.
//
//   BlockEditor(program, onProgramChange, kinds)   the program as Raven's saved text, kept here
//   onScriptClick                                  picks the script Run steps through
//   state.scripts()                                the program read as a tree, to run it
//   state.glow(block, on)                          the block running now
//
// The turtle starts in the middle of the canvas, heading up, its pen up.

fun main() = application {
    RavenTheme(dark = true) {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1180.dp, 720.dp)),
            title = "Raven - blocks",
        ) { BlocksScreen() }
    }
}

internal val TurtleKinds = listOf(
    BlockKind("start", "when Run is clicked", BlockShape.Hat, "Events"),
    BlockKind("move", "move %n{40}", category = "Motion"),
    BlockKind("turn", "turn %n{90} degrees", category = "Motion"),
    BlockKind("pendown", "pen down", category = "Pen"),
    BlockKind("penup", "pen up", category = "Pen"),
    BlockKind("repeat", "repeat %n{4}", BlockShape.C, "Control"),
    BlockKind("if", "if %b", BlockShape.C, "Control"),
    BlockKind("isdown", "pen is down", BlockShape.Boolean, "Pen"),
)

internal val CategoryColors = mapOf(
    "Events" to Color(0xFFFFBF00), "Motion" to Color(0xFF4C97FF), "Pen" to Color(0xFF0FBD8C), "Control" to Color(0xFFFFAB19),
)

/** A square, then a step aside with the pen up, and a smaller square only if the pen is down. */
internal val StartingProgram = """
    (script 40 40
      (block "start" ())
      (block "pendown" ())
      (block "repeat" ("4")
        (body 0
          (block "move" ("80"))
          (block "turn" ("90"))))
      (block "penup" ())
      (block "move" ("120"))
      (block "if" ("")
        (in 0
          (block "isdown" ()))
        (body 0
          (block "move" ("999")))))
""".trimIndent() + "\n"

/** Where the turtle is, from the middle of the canvas, its heading in degrees (0 up, clockwise), and its pen. */
internal data class Turtle(val position: Offset = Offset.Zero, val heading: Double = 0.0, val penDown: Boolean = false)

/** A line the pen drew. */
internal data class Segment(val from: Offset, val to: Offset)

/** One step of a run: the block, and the turtle after it. */
internal data class Step(val block: Int, val turtle: Turtle, val segment: Segment?)

/** At most this many steps: a script that would run longer stops there. */
internal const val MaxSteps = 10_000

/** The steps of running the chain from [first], from [start]: repeats unrolled, conditions read as the turtle is then. */
internal fun trace(first: Block?, start: Turtle = Turtle()): List<Step> {
    val steps = ArrayList<Step>()
    var turtle = start
    fun number(block: Block, slot: Int) = block.values.getOrNull(slot)?.trim()?.toDoubleOrNull() ?: 0.0
    fun condition(block: Block?): Boolean = when (block?.kind) {
        "isdown" -> turtle.penDown
        else -> false
    }
    fun run(chain: Block?) {
        var block = chain
        while (block != null && steps.size < MaxSteps) {
            when (block.kind) {
                "move" -> {
                    val angle = turtle.heading * PI / 180.0
                    val distance = number(block, 0)
                    val to = turtle.position + Offset((sin(angle) * distance).toFloat(), (-cos(angle) * distance).toFloat())
                    val segment = if (turtle.penDown) Segment(turtle.position, to) else null
                    turtle = turtle.copy(position = to)
                    steps += Step(block.id, turtle, segment)
                }
                "turn" -> {
                    turtle = turtle.copy(heading = (turtle.heading + number(block, 0)) % 360.0)
                    steps += Step(block.id, turtle, null)
                }
                "pendown", "penup" -> {
                    turtle = turtle.copy(penDown = block.kind == "pendown")
                    steps += Step(block.id, turtle, null)
                }
                "repeat" -> {
                    steps += Step(block.id, turtle, null)
                    repeat(number(block, 0).toInt().coerceIn(0, MaxSteps)) { run(block.bodies.firstOrNull()) }
                }
                "if" -> {
                    steps += Step(block.id, turtle, null)
                    if (condition(block.inputs.firstOrNull())) run(block.bodies.firstOrNull())
                }
                else -> steps += Step(block.id, turtle, null)
            }
            block = block.next
        }
    }
    run(first)
    return steps
}

/** The turtle's world: the script picked, the steps of a run under way, and what the pen drew. */
@Stable
internal class TurtleWorld(val editor: BlockEditorState) {
    var picked: Int? by mutableStateOf(null)
    var turtle: Turtle by mutableStateOf(Turtle())
    var segments: List<Segment> by mutableStateOf(emptyList())

    /** The steps of the run under way; null when none. Each run is a new list. */
    var run: List<Step>? by mutableStateOf(null)

    /** Picks the script [top] for Run. */
    fun pick(top: Int) {
        picked = top
    }

    /** Starts the picked script (or the first) again from the middle, the canvas cleared. */
    fun start() {
        val scripts = editor.scripts()
        val script = scripts.firstOrNull { it.id == picked } ?: scripts.firstOrNull() ?: return
        turtle = Turtle()
        segments = emptyList()
        run = trace(script)
    }

    /** One step done: the turtle moves, and the pen draws. */
    fun apply(step: Step) {
        turtle = step.turtle
        step.segment?.let { segments = segments + it }
    }

    fun clear() {
        run = null
        turtle = Turtle()
        segments = emptyList()
    }
}

/** How long each block glows as it runs. */
internal const val StepMillis = 120L

@Composable
internal fun BlocksScreen(world: TurtleWorld = remember { TurtleWorld(BlockEditorState()) }, stepMillis: Long = StepMillis) {
    var program by rememberSaveable { mutableStateOf(StartingProgram) }
    val editor = world.editor
    // Each run steps through its blocks, each glowing while it runs.
    val steps = world.run
    LaunchedEffect(steps) {
        if (steps == null) return@LaunchedEffect
        for (step in steps) {
            editor.glow(step.block, true)
            world.apply(step)
            delay(stepMillis)
            editor.glow(step.block, false)
        }
        world.run = null
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = world::start, modifier = Modifier.testTag("run"), enabled = world.run == null) { Text("Run") }
            OutlinedButton(onClick = world::clear, modifier = Modifier.testTag("clear")) { Text("Clear") }
            Text(
                world.picked?.let { "Run steps through the script clicked last" } ?: "Click a script, then Run",
                Modifier.align(Alignment.CenterVertically).testTag("hint"),
            )
        }
        HorizontalSplitter(Modifier.fillMaxSize()) {
            BlockEditor(
                program, { program = it }, TurtleKinds, Modifier.weight(3f).testTag("blocks"),
                state = editor, categoryColors = CategoryColors, onScriptClick = world::pick,
            )
            Canvas(Modifier.weight(2f).testTag("canvas")) {
                val origin = center
                for (segment in world.segments) drawLine(Color(0xFF4C97FF), origin + segment.from, origin + segment.to, strokeWidth = 3f)
                drawCircle(if (world.turtle.penDown) Color(0xFF0FBD8C) else Color(0xFF8E8E93), radius = 7f, center = origin + world.turtle.position)
            }
        }
    }
}
