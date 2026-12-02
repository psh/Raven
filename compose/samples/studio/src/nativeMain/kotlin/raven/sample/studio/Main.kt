package raven.sample.studio

import kotlin.math.roundToInt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import compose_raven.samples.studio.generated.resources.Res
import raven.compose.foundation.Button
import raven.compose.foundation.Checkbox
import raven.compose.foundation.ColorPicker
import raven.compose.foundation.ComboBox
import raven.compose.foundation.GraphLink
import raven.compose.foundation.GraphNode
import raven.compose.foundation.GraphPin
import raven.compose.foundation.HorizontalDivider
import raven.compose.foundation.MarkdownText
import raven.compose.foundation.NodeGraph
import raven.compose.foundation.NodeGraphPreset
import raven.compose.foundation.NodeGraphState
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.PinRef
import raven.compose.foundation.PinShape
import raven.compose.foundation.PinType
import raven.compose.foundation.Slider
import raven.compose.foundation.Text
import raven.compose.foundation.TextButton
import raven.compose.foundation.Timeline
import raven.compose.foundation.TimelineItem
import raven.compose.foundation.TimelineMarker
import raven.compose.foundation.TimelinePreset
import raven.compose.foundation.TimelineState
import raven.compose.foundation.TimelineTrack
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.Spacer
import raven.compose.foundation.layout.VerticalScroll
import raven.compose.foundation.layout.VerticalSplitter
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.width
import raven.compose.foundation.rememberNodeGraphState
import raven.compose.foundation.rememberTimelineState
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.rememberWindowState
import raven.compose.ui.res.painterResource
import raven.compose.ui.testTag
import raven.compose.ui.text.font.FontFamily
import raven.compose.ui.theme.Look
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.tooltip
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.sp

// A port of Raven's examples/studio: the widgets of creative tools.
//
//   NodeGraph(nodes, links, canLink)   the app decides which links are allowed: none that makes a loop
//   onSelectionChange                  what is selected, shown elsewhere, and coloured from the ColorPicker
//   content = { node -> }              any composable inside a node
//   Timeline(tracks, state)            the playhead, scrubbed or playing, in a TimelineState
//   preset                             the look of the graph and of the timeline (Auto follows the theme)
//
// The C example watches studio.xml and reloads it while it runs; here the composition is the source.

fun main() = application {
    StudioApp(remember { Studio() }, onCloseRequest = ::exitApplication)
}

/** The studio's window, in the theme its Theme box picks. */
@Composable
internal fun StudioApp(studio: Studio, onCloseRequest: () -> Unit) {
    RavenTheme(look = studio.theme.look, dark = studio.theme.dark) {
        Window(
            onCloseRequest = onCloseRequest,
            state = rememberWindowState(size = DpSize(1280.dp, 800.dp)),
            title = "Raven - studio",
        ) { StudioScreen(studio) }
    }
}

/** A theme of the Theme box: a look, dark or light. */
internal enum class StudioTheme(val label: String, val look: Look, val dark: Boolean) {
    Dark("Dark", Look.Raven, true),
    Light("Light", Look.Raven, false),
    GlassDark("Glass dark", Look.Glass, true),
    GlassLight("Glass light", Look.Glass, false),
    Windows("Windows", Look.Windows, true),
    Macos("macOS", Look.Macos, true),
    Gnome("GNOME", Look.Gnome, true),
}

internal val Types = mapOf(
    // a shape for each type of data: it reads at a glance, in every look
    "vector" to PinType(Color(0xFFBF5AF2), PinShape.Square),
    "number" to PinType(Color(0xFF64D2FF)),
    "color" to PinType(Color(0xFFFFD60A), PinShape.Diamond),
)

private fun pin(key: String, label: String, type: String = "") = GraphPin(key, label, type)

/** The example's graph, without the Time node's icon, which is a resource. */
internal fun startingNodes(clock: Painter?) = listOf(
    GraphNode("uv", "Texture coordinates", Offset(40f, 60f), outputs = listOf(pin("uv", "UV", "vector")), color = Color(0xFFFF375F)),
    GraphNode("time", "Time", Offset(60f, 260f), outputs = listOf(pin("seconds", "Seconds", "number")), color = Color(0xFF30D158), icon = clock),
    GraphNode(
        "noise", "Noise", Offset(300f, 40f),
        inputs = listOf(pin("uv", "UV", "vector"), pin("scale", "Scale", "number")),
        outputs = listOf(pin("value", "Value", "number")), color = Color(0xFFFF9F0A),
    ),
    GraphNode(
        "mix", "Multiply", Offset(330f, 290f),
        inputs = listOf(pin("a", "A", "number"), pin("b", "B", "number")),
        outputs = listOf(pin("out", "Result", "number")), color = Color(0xFFBF5AF2),
    ),
    GraphNode(
        "ramp", "Color ramp", Offset(560f, 120f),
        inputs = listOf(pin("t", "Factor", "number")),
        outputs = listOf(pin("color", "Color", "color"), pin("alpha", "Alpha", "number")), color = Color(0xFF0A84FF),
    ),
    GraphNode("out", "Surface", Offset(860f, 90f), inputs = listOf(pin("base", "Base color", "color"), pin("rough", "Roughness", "number"), pin("any", "Anything"))),
)

private fun link(from: String, to: String): GraphLink {
    val (fromNode, fromPin) = from.split('.')
    val (toNode, toPin) = to.split('.')
    return GraphLink(PinRef(fromNode, fromPin), PinRef(toNode, toPin))
}

internal val StartingLinks = listOf(
    link("uv.uv", "noise.uv"), link("noise.value", "ramp.t"), link("ramp.color", "out.base"),
    link("time.seconds", "mix.a"), link("noise.value", "mix.b"), link("mix.out", "out.rough"),
)

internal val StartingTracks = listOf(
    TimelineTrack(
        "camera", "Camera", Color(0xFF0A84FF),
        items = listOf(TimelineItem.Clip("wide", 0.0, 3.5, "Wide shot"), TimelineItem.Clip("travelling", 4.0, 4.0, "Travelling"), TimelineItem.Clip("close", 8.5, 3.5, "Close up")),
    ),
    TimelineTrack(
        "character", "Character", Color(0xFF30D158),
        items = listOf(
            TimelineItem.Clip("walk", 0.5, 5.0, "Walk"), TimelineItem.Clip("jump", 5.5, 2.0, "Jump"),
            TimelineItem.Key("k1", 8.5), TimelineItem.Key("k2", 9.25), TimelineItem.Key("land", 10.0, "Land"),
        ),
    ),
    TimelineTrack("noise", "Noise scale", Color(0xFFFF9F0A), items = listOf(1.0, 3.0, 3.5, 6.0, 10.5).mapIndexed { i, t -> TimelineItem.Key("n$i", t) }),
    TimelineTrack("audio", "Audio", Color(0xFFBF5AF2), items = listOf(TimelineItem.Clip("music", 0.0, 12.0, "Music"))),
)

internal val StartingMarkers = listOf(TimelineMarker("intro", 4.0, "Intro"), TimelineMarker("act2", 8.5, "Act 2", Color(0xFFFF9F0A)))

internal val Swatches = listOf(0xFFFF375F, 0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF64D2FF, 0xFF0A84FF, 0xFFBF5AF2, 0xFF8E8E93).map { Color(it) }

/** The studio's state: the graph, the timeline, the look and the theme. */
@Stable
internal class Studio {
    var nodes: List<GraphNode> by mutableStateOf(startingNodes(null))
    var links: List<GraphLink> by mutableStateOf(StartingLinks)
    var selection: Set<Any> by mutableStateOf(emptySet())
    var tint: Color by mutableStateOf(Color(0xFF0A84FF))
    var look: Int by mutableStateOf(0)
    var theme: StudioTheme by mutableStateOf(StudioTheme.Dark)
    var tracks: List<TimelineTrack> by mutableStateOf(StartingTracks)
    var markers: List<TimelineMarker> by mutableStateOf(StartingMarkers)
    var timelineSelection: Set<Any> by mutableStateOf(emptySet())

    /** The value of each node's slider (Noise's and the added ones). */
    val knobs = mutableStateMapOf<Any, Float>("noise" to 0.4f)
    var ramp: Int by mutableStateOf(0)
    var clamp: Boolean by mutableStateOf(true)
    private var added = 0

    val graphState = NodeGraphState()
    val timelineState = TimelineState(time = 2.5).apply { loop = true }

    /** What the selection label says. */
    val selectedText: String
        get() = when (selection.size) {
            0 -> "No node selected"
            1 -> nodes.firstOrNull { it.key == selection.first() }?.title ?: "No node selected"
            else -> "${selection.size} nodes selected"
        }

    /** Does a path of links lead from [node] to [target]? Each node is looked at once. */
    fun reaches(node: Any, target: Any): Boolean {
        val pending = ArrayDeque(listOf(node))
        val seen = HashSet<Any>()
        while (pending.isNotEmpty()) {
            val current = pending.removeLast()
            if (current == target) return true
            if (!seen.add(current)) continue
            links.filter { it.from.nodeKey == current }.forEach { pending += it.to.nodeKey }
        }
        return false
    }

    /** A link is allowed unless what it feeds already feeds where it comes from. */
    fun canLink(from: PinRef, to: PinRef): Boolean = !reaches(to.nodeKey, from.nodeKey)

    fun link(from: PinRef, to: PinRef) {
        // (an input takes one link: Raven reports the old one's removal first)
        links = links + GraphLink(from, to)
    }

    fun unlink(link: GraphLink) {
        links = links - link
    }

    fun move(key: Any, position: Offset) {
        nodes = nodes.map { if (it.key == key) it.copy(position = position) else it }
    }

    fun delete(key: Any) {
        nodes = nodes.filter { it.key != key }
        links = links.filter { it.from.nodeKey != key && it.to.nodeKey != key }
        selection = selection - key
        knobs.remove(key)
    }

    /** The colour picker's colour, given to the selected nodes. */
    fun tintSelected(color: Color) {
        tint = color
        nodes = nodes.map { if (it.key in selection) it.copy(color = color) else it }
    }

    /** A node made by the app: pins, and a slider inside it, about the middle of the view. */
    fun addNode() {
        val view = graphState.view
        added++
        val key = "remap$added"
        val shift = (added % 5) * 24f
        nodes = nodes + GraphNode(
            key, "Remap $added", Offset(view.center.x - 70f + shift, view.center.y - 50f + shift),
            inputs = listOf(pin("value", "Value", "number")), outputs = listOf(pin("result", "Result", "number")),
            color = Color(0.39f, 0.82f, 1f),
        )
        knobs[key] = 0.5f
        selection = setOf(key)
    }

    /** Plays from the start when at the end; pauses when playing. */
    fun playOrPause() {
        val state = timelineState
        if (state.isPlaying) {
            state.pause()
        } else {
            if (state.time >= Duration) state.seek(0.0)
            state.play()
        }
    }

    /** An item the user moved: to its track, or a marker along the ruler. */
    fun moveItem(key: Any, trackKey: Any?, start: Double, length: Double) {
        if (trackKey == null) {
            markers = markers.map { if (it.key == key) it.copy(time = start) else it }
            return
        }
        val item = tracks.flatMap { it.items }.firstOrNull { it.key == key } ?: return
        val moved = when (item) {
            is TimelineItem.Clip -> item.copy(start = start, length = length)
            is TimelineItem.Key -> item.copy(time = start)
        }
        tracks = tracks.map { track -> track.copy(items = track.items.filter { it.key != key } + if (track.key == trackKey) listOf(moved) else emptyList()) }
    }

    fun deleteItem(key: Any) {
        tracks = tracks.map { track -> track.copy(items = track.items.filter { it.key != key }) }
        markers = markers.filter { it.key != key }
        timelineSelection = timelineSelection - key
    }

    companion object {
        const val Duration = 12.0
        const val FrameRate = 24.0
        val Looks = listOf("Auto", "Modern", "Blueprint", "Blender", "Neon")
    }
}

/** The playhead as minutes, seconds and frames: "0:02:12". */
internal fun timeText(seconds: Double, frameRate: Double = Studio.FrameRate): String {
    val whole = seconds.toInt()
    val frame = ((seconds - whole) * frameRate + 0.5).toInt()
    return "${whole / 60}:${(whole % 60).toString().padStart(2, '0')}:${frame.toString().padStart(2, '0')}"
}

@Composable
internal fun StudioScreen(studio: Studio) {
    val clock = painterResource(Res.drawable.clock)
    // The icon is a resource: the Time node takes it once there is a painter.
    val nodes = studio.nodes.map { if (it.key == "time" && it.icon == null) it.copy(icon = clock) else it }
    Column(Modifier.fillMaxSize()) {
        Toolbar(studio)
        HorizontalDivider()
        VerticalSplitter(Modifier.fillMaxSize()) {
            Row(Modifier.weight(5f)) {
                NodeGraph(
                    nodes, studio.links, Modifier.weight(1f).padding(start = 10.dp, top = 10.dp, bottom = 6.dp).testTag("graph"),
                    state = studio.graphState,
                    selection = studio.selection, onSelectionChange = { studio.selection = it },
                    onNodeMove = studio::move, canLink = studio::canLink, onLink = studio::link, onUnlink = studio::unlink,
                    // Without it the Delete key would only remove links.
                    onNodeDelete = studio::delete,
                    preset = NodeGraphPreset.entries[studio.look], pinTypes = Types,
                ) { node -> NodeBody(studio, node) }
                SidePanel(studio)
            }
            Timeline(
                studio.tracks, Modifier.weight(3f).padding(start = 10.dp, top = 6.dp, end = 10.dp, bottom = 10.dp).testTag("timeline"),
                state = studio.timelineState, markers = studio.markers,
                selection = studio.timelineSelection, onSelectionChange = { studio.timelineSelection = it },
                onItemChange = studio::moveItem, onItemDelete = studio::deleteItem,
                duration = Studio.Duration, frameRate = Studio.FrameRate, preset = TimelinePreset.entries[studio.look],
            )
        }
    }
}

@Composable
private fun Toolbar(studio: Studio) {
    Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Studio", Modifier.align(Alignment.CenterVertically), fontSize = 17.sp)
        Spacer(Modifier.width(12.dp))
        Button(onClick = studio::playOrPause, modifier = Modifier.testTag("play")) {
            Text(if (studio.timelineState.isPlaying) "Pause" else "Play", Modifier.testTag("play label"))
        }
        Text(
            timeText(studio.timelineState.time), Modifier.align(Alignment.CenterVertically).width(76.dp).testTag("time"),
            fontFamily = FontFamily.Monospace,
        )
        OutlinedButton(onClick = studio::addNode, modifier = Modifier.testTag("add")) { Text("Add a node") }
        TextButton(
            onClick = { studio.graphState.frameAll() },
            modifier = Modifier.tooltip("Every node in view (F, or a double click on the canvas)").testTag("frame"),
        ) { Text("Show all") }
        // The graph's zoom, following the wheel and the pinch.
        Text(
            "${(studio.graphState.view.zoom * 100f).roundToInt()}%",
            Modifier.align(Alignment.CenterVertically).width(52.dp).alpha(0.7f).tooltip("The graph's zoom").testTag("zoom"),
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.weight(1f))
        Text("Look", Modifier.align(Alignment.CenterVertically).alpha(0.7f))
        ComboBox(
            Studio.Looks, studio.look, { studio.look = it },
            Modifier.width(130.dp).tooltip("The look of the graph and of the timeline; Auto follows the theme").testTag("look"),
        )
        Spacer(Modifier.width(8.dp))
        Text("Theme", Modifier.align(Alignment.CenterVertically).alpha(0.7f))
        ComboBox(
            StudioTheme.entries.map { it.label }, studio.theme.ordinal, { studio.theme = StudioTheme.entries[it] },
            Modifier.width(140.dp).testTag("theme"),
        )
    }
}

/** What a node holds under its pins. */
@Composable
private fun NodeBody(studio: Studio, node: GraphNode) {
    when (node.key) {
        "noise" -> Slider(studio.knobs["noise"] ?: 0.4f, { studio.knobs["noise"] = it }, Modifier.width(150.dp).tooltip("Detail").testTag("noise knob"))
        "ramp" -> Column {
            ComboBox(listOf("Linear", "Ease", "Constant"), studio.ramp, { studio.ramp = it }, Modifier.testTag("ramp"))
            Row {
                Checkbox(studio.clamp, { studio.clamp = it }, Modifier.testTag("clamp"))
                Text("Clamp")
            }
        }
        else -> studio.knobs[node.key]?.let { value ->
            Slider(value, { studio.knobs[node.key] = it }, Modifier.width(150.dp).testTag("${node.key} knob"))
        }
    }
}

@Composable
private fun SidePanel(studio: Studio) {
    VerticalScroll(Modifier.width(312.dp)) {
        Column(Modifier.padding(start = 14.dp, top = 12.dp, end = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(studio.selectedText, Modifier.testTag("selected"), fontSize = 16.sp)
            Text("Color of the selected nodes", Modifier.alpha(0.6f))
            ColorPicker(studio.tint, studio::tintSelected, Modifier.testTag("tint"), alpha = false, swatches = Swatches)
            HorizontalDivider()
            MarkdownText(
                """
                - **Drag** a pin to another to link them; drag the end of a link away to remove it.
                - The **wheel** zooms, the **middle button** (or `Alt` + drag) moves the canvas.
                - A link that would make a **loop** is refused by the application.
                - `Delete` removes what is selected.
                """.trimIndent(),
                Modifier.fillMaxWidth().alpha(0.85f),
            )
        }
    }
}
