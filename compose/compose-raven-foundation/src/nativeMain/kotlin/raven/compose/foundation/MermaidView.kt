package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import raven.cinterop.RMermaidFit
import raven.cinterop.RMermaidKind
import raven.cinterop.R_MERMAID_FIT_CONTAIN
import raven.cinterop.R_MERMAID_FIT_NONE
import raven.cinterop.R_MERMAID_FIT_WIDTH
import raven.cinterop.R_MERMAID_FLOWCHART
import raven.cinterop.R_MERMAID_NONE
import raven.cinterop.R_MERMAID_PIE
import raven.cinterop.R_MERMAID_SEQUENCE
import raven.cinterop.R_MERMAID_STATE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_MERMAID_VIEW
import raven.cinterop.Rid
import raven.cinterop.Rmemory_free
import raven.cinterop.Rmermaid_check
import raven.cinterop.Rmermaid_check_message
import raven.cinterop.Rmermaid_view_get_diagram_size
import raven.cinterop.Rmermaid_view_get_edge
import raven.cinterop.Rmermaid_view_get_edge_count
import raven.cinterop.Rmermaid_view_get_error
import raven.cinterop.Rmermaid_view_get_error_line
import raven.cinterop.Rmermaid_view_get_kind
import raven.cinterop.Rmermaid_view_get_node
import raven.cinterop.Rmermaid_view_get_node_count
import raven.cinterop.Rmermaid_view_get_scale
import raven.cinterop.Rmermaid_view_get_summary
import raven.cinterop.Rmermaid_view_save_png
import raven.cinterop.Rmermaid_view_save_svg
import raven.cinterop.Rmermaid_view_set_fit
import raven.cinterop.Rmermaid_view_set_source
import raven.cinterop.Rmermaid_view_set_zoom
import raven.cinterop.Rmermaid_view_to_svg
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.geometry.Rect
import raven.compose.ui.geometry.Size
import raven.native.toRavenString

private val MermaidViewWidget = WidgetDescriptor("MermaidView", R_WIDGET_MERMAID_VIEW)

/**
 * A diagram written in Mermaid, drawn by Raven: a flowchart (`graph` or `flowchart`), a sequence
 * diagram, a state diagram or a pie, in the theme's colours unless the text picks a Mermaid theme
 * (`%%{init: {"theme": "forest"}}%%`). The same text always gives the same picture. A text that
 * can't be read is drawn as a box telling the error and its line, which [state] reports too.
 *
 * [fit] scales it to the view: down to its width (the default), not at all (put it in a scrolling
 * box), or up and down to fill it. [zoom] multiplies its size, from 0.25 to 8. [state] tells what was
 * read (the kind, the nodes and links, the error) and exports the diagram.
 *
 * In Markdown, [MarkdownText] draws a block of code whose language is `mermaid` the same way.
 */
@Composable
public fun MermaidView(
    source: String,
    modifier: Modifier = Modifier,
    fit: MermaidFit = MermaidFit.Width,
    zoom: Float = 1f,
    state: MermaidViewState = rememberMermaidViewState(),
) {
    val follower = remember { MermaidFollower() }
    RavenWidget(MermaidViewWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(fit, Fit)
        bind(zoom.coerceIn(0.25f, 8f), Zoom)
        bind(source, Source)
        // What was read, once the text is the view's.
        set(source to state) { (_, it) -> it.read(widget) }
        // The scale, at once (and each frame after, as the layout gives the view its size).
        set(Triple(fit, zoom, state)) { (_, _, it) -> it.follow(widget) }
    })
}

private val Source = Property<String> { widget, source -> Rmermaid_view_set_source(widget, source) }
private val Fit = Property<MermaidFit> { widget, fit -> Rmermaid_view_set_fit(widget, fit.raven) }
private val Zoom = Property<Float> { widget, zoom -> Rmermaid_view_set_zoom(widget, zoom) }

/** How a [MermaidView] scales its diagram to its size. */
public enum class MermaidFit(internal val raven: RMermaidFit) {
    /** Scaled down to the view's width, never up. */
    Width(R_MERMAID_FIT_WIDTH),

    /** Its own size, times the zoom: put it in a scrolling box. */
    None(R_MERMAID_FIT_NONE),

    /** Scaled up or down to fill the view, its proportions kept. */
    Contain(R_MERMAID_FIT_CONTAIN),
}

/** The kind of a Mermaid diagram; [None] for an empty text or one with an error. */
public enum class MermaidKind(internal val raven: RMermaidKind) {
    None(R_MERMAID_NONE),
    Flowchart(R_MERMAID_FLOWCHART),
    Sequence(R_MERMAID_SEQUENCE),
    State(R_MERMAID_STATE),
    Pie(R_MERMAID_PIE),
    ;

    internal companion object {
        fun of(raven: RMermaidKind): MermaidKind = entries.firstOrNull { it.raven == raven } ?: None
    }
}

/** The first error of a Mermaid text: what it is, and its [line], from 1. */
@Immutable
public data class MermaidError(val line: Int, val message: String)

/**
 * A node of a diagram: a flowchart's or a state diagram's node, a sequence diagram's participant, a
 * pie's slice. [id] is its name in the text; [bounds] is in the diagram's units (times
 * [MermaidViewState.scale] on screen).
 */
@Immutable
public data class MermaidNode(val id: String, val label: String, val bounds: Rect)

/** A link of a graph, a transition, or a message: the indices of the [nodes][MermaidViewState.nodes] it joins, and its label. */
@Immutable
public data class MermaidEdge(val from: Int, val to: Int, val label: String)

/** What [Mermaid.check] read of a text: its [kind], and its [error], null when it was read. */
@Immutable
public data class MermaidCheck(val kind: MermaidKind, val error: MermaidError?)

/** Mermaid texts read without a view. */
public object Mermaid {
    /** Reads [source] without drawing it, as an editor checks what the user types. Callable from any thread. */
    public fun check(source: String): MermaidCheck = memScoped {
        val line = alloc<IntVar>()
        val kind = MermaidKind.of(Rmermaid_check(source, line.ptr))
        val message = Rmermaid_check_message(source, null)?.let {
            try {
                it.toKString()
            } finally {
                Rmemory_free(it)
            }
        }
        MermaidCheck(kind, message?.let { MermaidError(line.value, it) })
    }
}

/**
 * What a [MermaidView] read of its text, set once the text is the view's: [kind], [error],
 * [summary] (its accessible name, "flowchart with 12 nodes and 11 links"), [nodes], [edges] and
 * [diagramSize]; and the [scale] it is drawn at, read once a frame. It exports the diagram as SVG or
 * PNG. On a state no view shows, the lists are empty and the exports fail.
 */
@Stable
public class MermaidViewState internal constructor() {
    private var view: Rid? = null

    public var kind: MermaidKind by mutableStateOf(MermaidKind.None)
        private set

    public var error: MermaidError? by mutableStateOf(null)
        private set

    public var summary: String by mutableStateOf("")
        private set

    public var nodes: List<MermaidNode> by mutableStateOf(emptyList())
        private set

    public var edges: List<MermaidEdge> by mutableStateOf(emptyList())
        private set

    /** The diagram's size in its own units, at the view's font size. */
    public var diagramSize: Size by mutableStateOf(Size(0f, 0f))
        private set

    private var scaleState by mutableFloatStateOf(1f)

    /** The scale the diagram is drawn at: the zoom, and what the fit made of it. */
    public val scale: Float get() = scaleState

    /** The diagram as an SVG document, in the theme's colours; "" without a view. */
    public fun toSvg(): String {
        val widget = view ?: return ""
        val svg = Rmermaid_view_to_svg(widget, null) ?: return ""
        return try {
            svg.toKString()
        } finally {
            Rmemory_free(svg)
        }
    }

    /** Writes the diagram as an SVG file; false when it couldn't. */
    public fun saveSvg(path: String): Boolean = view?.let { Rmermaid_view_save_svg(it, path) == R_TRUE } ?: false

    /** Writes the view as it is shown as a PNG file (the window captured); false when it isn't shown, or couldn't. */
    public fun savePng(path: String): Boolean = view?.let { Rmermaid_view_save_png(it, path) == R_TRUE } ?: false

    internal fun attach(widget: Rid) {
        view = widget
        read(widget)
    }

    internal fun detach(widget: Rid) {
        if (view == widget) view = null
    }

    /** Reads what the view made of its text. */
    internal fun read(widget: Rid) {
        kind = MermaidKind.of(Rmermaid_view_get_kind(widget))
        val line = Rmermaid_view_get_error_line(widget)
        error = if (line > 0) MermaidError(line, Rmermaid_view_get_error(widget).toRavenString()) else null
        summary = Rmermaid_view_get_summary(widget).toRavenString()
        memScoped {
            val id = alloc<CPointerVar<ByteVar>>()
            val label = alloc<CPointerVar<ByteVar>>()
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            nodes = List(Rmermaid_view_get_node_count(widget)) {
                Rmermaid_view_get_node(widget, it, id.ptr, label.ptr, x.ptr, y.ptr, w.ptr, h.ptr)
                MermaidNode(id.value.toRavenString(), label.value.toRavenString(), Rect(x.value, y.value, x.value + w.value, y.value + h.value))
            }
            val from = alloc<IntVar>()
            val to = alloc<IntVar>()
            edges = List(Rmermaid_view_get_edge_count(widget)) {
                Rmermaid_view_get_edge(widget, it, from.ptr, to.ptr, label.ptr)
                MermaidEdge(from.value, to.value, label.value.toRavenString())
            }
            Rmermaid_view_get_diagram_size(widget, w.ptr, h.ptr)
            diagramSize = Size(w.value, h.value)
        }
        follow(widget)
    }

    internal fun follow(widget: Rid) {
        val now = Rmermaid_view_get_scale(widget)
        if (now != scaleState) scaleState = now
    }
}

/** A [MermaidViewState]. */
@Composable
public fun rememberMermaidViewState(): MermaidViewState = remember { MermaidViewState() }

/** Points a [MermaidViewState] at its view, and reads the scale each frame. */
private class MermaidFollower : WidgetFollower {
    private var view: Rid? = null

    var state: MermaidViewState? = null
        set(value) {
            if (value === field) return
            view?.let { widget ->
                field?.detach(widget)
                value?.attach(widget)
            }
            field = value
        }

    override fun attach(widget: Rid) {
        view = widget
        state?.attach(widget)
    }

    override fun follow(widget: Rid) {
        state?.follow(widget)
    }

    override fun detach(widget: Rid) {
        state?.detach(widget)
        view = null
    }
}
