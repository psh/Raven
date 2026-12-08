package raven.compose.foundation

import kotlinx.cinterop.FloatVar
import raven.compose.ui.geometry.Offset
import raven.cinterop.Rplot_point_to_data
import raven.cinterop.Rplot_data_to_point
import raven.cinterop.Rplot_set_axis_visible
import androidx.compose.runtime.mutableIntStateOf
import raven.compose.ui.PlotSeriesToggled
import raven.cinterop.Rplot_set_series_visible
import raven.cinterop.Rplot_set_series_max_points
import raven.cinterop.Rplot_append_series_data
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import raven.cinterop.RPlotAxis
import raven.cinterop.RPlotLegend
import raven.cinterop.RPlotLine
import raven.cinterop.RPlotMarker
import raven.cinterop.RPlotScale
import raven.cinterop.R_FALSE
import raven.cinterop.R_PLOT_LEGEND_BOTTOM
import raven.cinterop.R_PLOT_LEGEND_BOTTOM_LEFT
import raven.cinterop.R_PLOT_LEGEND_BOTTOM_RIGHT
import raven.cinterop.R_PLOT_LEGEND_HIDDEN
import raven.cinterop.R_PLOT_LEGEND_LEFT
import raven.cinterop.R_PLOT_LEGEND_OUTSIDE
import raven.cinterop.R_PLOT_LEGEND_RIGHT
import raven.cinterop.R_PLOT_LEGEND_TOP
import raven.cinterop.R_PLOT_LEGEND_TOP_LEFT
import raven.cinterop.R_PLOT_LEGEND_TOP_RIGHT
import raven.cinterop.R_PLOT_LINE_DASHED
import raven.cinterop.R_PLOT_LINE_DASH_DOT
import raven.cinterop.R_PLOT_LINE_DOTTED
import raven.cinterop.R_PLOT_LINE_NONE
import raven.cinterop.R_PLOT_LINE_SOLID
import raven.cinterop.R_PLOT_MARKER_ASTERISK
import raven.cinterop.R_PLOT_MARKER_CIRCLE
import raven.cinterop.R_PLOT_MARKER_CROSS
import raven.cinterop.R_PLOT_MARKER_DIAMOND
import raven.cinterop.R_PLOT_MARKER_NONE
import raven.cinterop.R_PLOT_MARKER_PLUS
import raven.cinterop.R_PLOT_MARKER_SQUARE
import raven.cinterop.R_PLOT_MARKER_TRIANGLE_DOWN
import raven.cinterop.R_PLOT_MARKER_TRIANGLE_UP
import raven.cinterop.R_PLOT_SCALE_LINEAR
import raven.cinterop.R_PLOT_SCALE_LOG
import raven.cinterop.R_PLOT_SCALE_SYMLOG
import raven.cinterop.R_PLOT_X
import raven.cinterop.R_PLOT_X2
import raven.cinterop.R_PLOT_Y
import raven.cinterop.R_PLOT_Y2
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_PLOT
import raven.cinterop.Rid
import raven.cinterop.Rplot_add_drag_line
import raven.cinterop.Rplot_add_series
import raven.cinterop.Rplot_clear_series_data
import raven.cinterop.Rplot_fit
import raven.cinterop.Rplot_get_axis_range
import raven.cinterop.Rplot_remove_drag_line
import raven.cinterop.Rplot_remove_series
import raven.cinterop.Rplot_set_axis_auto_fit
import raven.cinterop.Rplot_set_axis_format
import raven.cinterop.Rplot_set_axis_grid
import raven.cinterop.Rplot_set_axis_inverted
import raven.cinterop.Rplot_set_axis_label
import raven.cinterop.Rplot_set_axis_linear_threshold
import raven.cinterop.Rplot_set_axis_locked
import raven.cinterop.Rplot_set_axis_range
import raven.cinterop.Rplot_set_axis_scale
import raven.cinterop.Rplot_set_crosshair
import raven.cinterop.Rplot_set_drag_line_color
import raven.cinterop.Rplot_set_legend
import raven.cinterop.Rplot_set_mouse_text
import raven.cinterop.Rplot_set_series_axes
import raven.cinterop.Rplot_set_series_color
import raven.cinterop.Rplot_set_series_data
import raven.cinterop.Rplot_set_series_fill
import raven.cinterop.Rplot_set_series_line
import raven.cinterop.Rplot_set_series_marker
import raven.cinterop.Rplot_set_series_marker_filled
import raven.cinterop.Rplot_set_series_name
import raven.cinterop.Rplot_set_series_step
import raven.cinterop.Rplot_set_title
import raven.cinterop.Rplot_set_tooltips
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.Modifier
import raven.compose.ui.PlotDragLineMoved
import raven.compose.ui.PlotDragLineValues
import raven.compose.ui.PlotViewChanged
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.WidgetFollower
import raven.compose.ui.bind
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified

private val PlotWidget = WidgetDescriptor("Plot", R_WIDGET_PLOT, events = listOf(PlotDragLineMoved, PlotViewChanged, PlotSeriesToggled))

/**
 * The points of a streaming series, appended to as they come: only what was appended since the last
 * frame reaches Raven (`Rplot_append_series_data`). With [maxPoints] above 0 it keeps only the last
 * ones, as Raven does (`Rplot_set_series_max_points`), for a rolling window. Give it to
 * `PlotScope.series(key, data)`; remember it ([rememberPlotSeriesData]) so it outlives a composition.
 */
@Stable
public class PlotSeriesData(public val maxPoints: Int = 0) {
    init {
        require(maxPoints >= 0) { "maxPoints is 0 (all) or more, not $maxPoints" }
    }

    internal val ys = ArrayList<Double>()
    internal val xs = ArrayList<Double>()

    // Whether the points have x: fixed by the first append after a clear.
    internal var withX: Boolean? = null

    /** How many points were ever appended since the last [clear]: what a plot has sent is counted against it. */
    internal var appended = 0L
        private set

    /** Bumped by [clear]: a plot then sends the points again whole. */
    internal var generation = 0
        private set

    // Read by the plot as it composes: a change recomposes it, which sends what is new.
    internal var version by mutableIntStateOf(0)
        private set

    /** The points kept now. */
    public val size: Int get() = ys.size

    /** Adds a point: [y], at [x] (null: numbered after the last one, as every point of the series must be). */
    public fun append(y: Double, x: Double? = null) {
        checkX(x != null)
        ys += y
        if (x != null) xs += x
        appended++
        trim()
        version++
    }

    /** Adds the points [ys], at [xs] (null: numbered after the last one). */
    public fun appendAll(ys: DoubleArray, xs: DoubleArray? = null) {
        if (ys.isEmpty()) return
        checkX(xs != null)
        require(xs == null || xs.size == ys.size) { "${xs!!.size} x for ${ys.size} y" }
        ys.forEach { this.ys += it }
        xs?.forEach { this.xs += it }
        appended += ys.size
        trim()
        version++
    }

    /** Removes every point. */
    public fun clear() {
        ys.clear()
        xs.clear()
        withX = null
        appended = 0
        generation++
        version++
    }

    private fun checkX(given: Boolean) {
        val with = withX
        if (with == null) withX = given else require(with == given) { "a series' points all have x, or none does" }
    }

    private fun trim() {
        if (maxPoints == 0 || ys.size <= maxPoints) return
        val extra = ys.size - maxPoints
        ys.subList(0, extra).clear()
        if (xs.isNotEmpty()) xs.subList(0, extra).clear()
    }
}

/** A [PlotSeriesData] remembered across recompositions. */
@Composable
public fun rememberPlotSeriesData(maxPoints: Int = 0): PlotSeriesData = remember(maxPoints) { PlotSeriesData(maxPoints) }

/** One of a plot's four axes: [X] under the data, [X2] over it, [Y] on the left, [Y2] on the right. */
public enum class PlotAxisId(internal val raven: RPlotAxis) {
    X(R_PLOT_X),
    Y(R_PLOT_Y),
    X2(R_PLOT_X2),
    Y2(R_PLOT_Y2),
}

/** The axes a series is drawn against. */
public enum class PlotAxes(internal val x: PlotAxisId, internal val y: PlotAxisId) {
    XY(PlotAxisId.X, PlotAxisId.Y),
    X2Y(PlotAxisId.X2, PlotAxisId.Y),
    XY2(PlotAxisId.X, PlotAxisId.Y2),
    X2Y2(PlotAxisId.X2, PlotAxisId.Y2),
}

/** How an axis spaces its values: [Symlog] is linear between -threshold and threshold, logarithmic beyond. */
public enum class PlotScale(internal val raven: RPlotScale) {
    Linear(R_PLOT_SCALE_LINEAR),
    Log(R_PLOT_SCALE_LOG),
    Symlog(R_PLOT_SCALE_SYMLOG),
}

/** How a series' points are joined: [None] draws only its markers, a scatter. */
public enum class PlotLine(internal val raven: RPlotLine) {
    Solid(R_PLOT_LINE_SOLID),
    Dashed(R_PLOT_LINE_DASHED),
    Dotted(R_PLOT_LINE_DOTTED),
    DashDot(R_PLOT_LINE_DASH_DOT),
    None(R_PLOT_LINE_NONE),
}

/** The mark drawn at each point of a series. */
public enum class PlotMarker(internal val raven: RPlotMarker) {
    None(R_PLOT_MARKER_NONE),
    Circle(R_PLOT_MARKER_CIRCLE),
    Square(R_PLOT_MARKER_SQUARE),
    Diamond(R_PLOT_MARKER_DIAMOND),
    TriangleUp(R_PLOT_MARKER_TRIANGLE_UP),
    TriangleDown(R_PLOT_MARKER_TRIANGLE_DOWN),
    Cross(R_PLOT_MARKER_CROSS),
    Plus(R_PLOT_MARKER_PLUS),
    Asterisk(R_PLOT_MARKER_ASTERISK),
}

/** Where the legend is: one of Raven's nine places, or [Hidden]. A click on a series in it hides or shows it. */
public enum class PlotLegend(internal val raven: RPlotLegend) {
    Hidden(R_PLOT_LEGEND_HIDDEN),
    TopLeft(R_PLOT_LEGEND_TOP_LEFT),
    Top(R_PLOT_LEGEND_TOP),
    TopRight(R_PLOT_LEGEND_TOP_RIGHT),
    Right(R_PLOT_LEGEND_RIGHT),
    BottomRight(R_PLOT_LEGEND_BOTTOM_RIGHT),
    Bottom(R_PLOT_LEGEND_BOTTOM),
    BottomLeft(R_PLOT_LEGEND_BOTTOM_LEFT),
    Left(R_PLOT_LEGEND_LEFT),
    Outside(R_PLOT_LEGEND_OUTSIDE),
}

/**
 * An axis of a [Plot]: its [label], [scale] ([linearThreshold] for [PlotScale.Symlog]), the printf
 * [format] of its values, its [range] (null: it fits the data and follows it; a range is applied
 * when it changes), its [grid] lines, whether it runs [inverted], and whether it is [locked]
 * against the user's moves and zooms. [visible] shows or hides it; null is Raven's default: X and Y
 * always, X2 and Y2 when a series or a line is on them.
 */
@Immutable
public data class PlotAxis(
    val label: String = "",
    val scale: PlotScale = PlotScale.Linear,
    val linearThreshold: Double = 1.0,
    val format: String = "%g",
    val range: ClosedFloatingPointRange<Double>? = null,
    val grid: Boolean = true,
    val inverted: Boolean = false,
    val locked: Boolean = false,
    val visible: Boolean? = null,
)

/** What a [Plot]'s block declares: its series and drag lines, each known by its key. */
public interface PlotScope {
    /**
     * A series of points: `y`, and `x` (null: 0, 1, 2...); NaN leaves a gap. The arrays are given
     * to Raven only when they change, compared by reference, so live data is a new array each
     * update. An unspecified [color] is Raven's palette; [PlotLine.None] is a scatter; [axes] puts
     * it on X2 or Y2. [visible] as the [PlotSeriesData] form's.
     */
    public fun series(
        key: Any,
        y: DoubleArray,
        x: DoubleArray? = null,
        name: String = "",
        color: Color = Color.Unspecified,
        line: PlotLine = PlotLine.Solid,
        lineWidth: Float = 1.75f,
        marker: PlotMarker = PlotMarker.None,
        markerSize: Float = 4f,
        markerFilled: Boolean = true,
        step: Boolean = false,
        fillOpacity: Float = 0f,
        axes: PlotAxes = PlotAxes.XY,
        visible: Boolean? = null,
    )

    /**
     * A series whose points stream in through [data] (appended to, cleared), as the array form's
     * otherwise. [visible] null leaves showing it to the user (a click on its name in the legend);
     * a value is controlled, the legend's click calling the plot's `onSeriesVisibleChange`, and a
     * toggle the app doesn't take reverting.
     */
    public fun series(
        key: Any,
        data: PlotSeriesData,
        name: String = "",
        color: Color = Color.Unspecified,
        line: PlotLine = PlotLine.Solid,
        lineWidth: Float = 1.75f,
        marker: PlotMarker = PlotMarker.None,
        markerSize: Float = 4f,
        markerFilled: Boolean = true,
        step: Boolean = false,
        fillOpacity: Float = 0f,
        axes: PlotAxes = PlotAxes.XY,
        visible: Boolean? = null,
    )

    /**
     * A line the user drags along [axis] (across an X, or a Y), at [value], controlled as
     * `Slider` is: the user's move calls [onValueChange], and one the app doesn't take reverts.
     * Its value is written on it, after [label].
     */
    public fun dragLine(
        key: Any,
        axis: PlotAxisId,
        value: Double,
        onValueChange: (Double) -> Unit,
        label: String = "",
        color: Color = Color.Unspecified,
    )
}

/** A series as declared: what Raven is told of it, its data by reference. */
private class SeriesDecl(
    val key: Any,
    val y: DoubleArray?,
    val x: DoubleArray?,
    val data: PlotSeriesData?,
    val style: SeriesStyle,
    val visible: Boolean?,
)

private data class SeriesStyle(
    val name: String,
    val color: Color,
    val line: PlotLine,
    val lineWidth: Float,
    val marker: PlotMarker,
    val markerSize: Float,
    val markerFilled: Boolean,
    val step: Boolean,
    val fillOpacity: Float,
    val axes: PlotAxes,
)

/** A drag line as declared. Its axis and label make it; a change of either makes it again. */
private class LineDecl(val key: Any, val axis: PlotAxisId, val value: Double, val onValueChange: (Double) -> Unit, val label: String, val color: Color)

private class PlotDecls : PlotScope {
    val series = ArrayList<SeriesDecl>()
    val lines = ArrayList<LineDecl>()

    override fun series(
        key: Any, y: DoubleArray, x: DoubleArray?, name: String, color: Color, line: PlotLine, lineWidth: Float,
        marker: PlotMarker, markerSize: Float, markerFilled: Boolean, step: Boolean, fillOpacity: Float, axes: PlotAxes, visible: Boolean?,
    ) {
        require(series.none { it.key == key }) { "the key $key is used by two series: keys must be unique" }
        series += SeriesDecl(key, y, x, null, SeriesStyle(name, color, line, lineWidth, marker, markerSize, markerFilled, step, fillOpacity, axes), visible)
    }

    override fun series(
        key: Any, data: PlotSeriesData, name: String, color: Color, line: PlotLine, lineWidth: Float,
        marker: PlotMarker, markerSize: Float, markerFilled: Boolean, step: Boolean, fillOpacity: Float, axes: PlotAxes, visible: Boolean?,
    ) {
        require(series.none { it.key == key }) { "the key $key is used by two series: keys must be unique" }
        // Read as the plot composes: an append recomposes it.
        data.version
        series += SeriesDecl(key, null, null, data, SeriesStyle(name, color, line, lineWidth, marker, markerSize, markerFilled, step, fillOpacity, axes), visible)
    }

    override fun dragLine(key: Any, axis: PlotAxisId, value: Double, onValueChange: (Double) -> Unit, label: String, color: Color) {
        require(lines.none { it.key == key }) { "the key $key is used by two drag lines: keys must be unique" }
        lines += LineDecl(key, axis, value, onValueChange, label, color)
    }
}

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

/** What one composition gives the plot: its axes and declarations. */
private class PlotData(val axes: List<PlotAxis>, val decls: PlotDecls)

/**
 * Raven's series and drag lines, by key, as the last composition left them, in Raven's order.
 * Raven only appends and its indices shift as items go: from the first item out of place, the rest
 * are removed and added again. An item's style, and a series' arrays, are set only when they change.
 */
private class PlotMirror {
    private class Series(val key: Any, var y: DoubleArray?, var x: DoubleArray?, var style: SeriesStyle?) {
        // A streaming series: its holder, the generation and how many of its appends were sent, and its max points.
        var data: PlotSeriesData? = null
        var generation = -1
        var sent = 0L
        var maxPoints = 0
        // The visibility last set on Raven by the app (null: never), for a controlled series.
        var visible: Boolean? = null
    }

    /** The series of Raven's index [index], for the legend's toggles. */
    fun keyAt(index: Int): Any? = series.getOrNull(index)?.key

    /** Puts back the visibility the app gave the series at [index]: the user's toggle it doesn't take reverts. */
    fun revertVisible(plot: Rid, index: Int, declared: Boolean?) {
        if (declared == null) return
        Rplot_set_series_visible(plot, index, declared.toRaven())
        series.getOrNull(index)?.visible = declared
    }

    private class Line(val key: Any, val axis: PlotAxisId, val label: String, var color: Color?)

    private val series = ArrayList<Series>()
    private val lines = ArrayList<Line>()
    private val axes = arrayOfNulls<PlotAxis>(4)

    /** Raven's defaults: grids on X and Y only. */
    private fun ravenAxis(index: Int) = PlotAxis(grid = index < 2)

    fun sync(plot: Rid, data: PlotData) {
        data.axes.forEachIndexed { index, axis -> syncAxis(plot, PlotAxisId.entries[index], axes[index] ?: ravenAxis(index), axis).also { axes[index] = axis } }
        syncSeries(plot, data.decls.series)
        syncLines(plot, data.decls.lines)
    }

    private fun syncAxis(plot: Rid, id: PlotAxisId, before: PlotAxis, axis: PlotAxis) {
        val a = id.raven
        if (axis.label != before.label) Rplot_set_axis_label(plot, a, axis.label)
        if (axis.scale != before.scale) Rplot_set_axis_scale(plot, a, axis.scale.raven)
        if (axis.linearThreshold != before.linearThreshold) Rplot_set_axis_linear_threshold(plot, a, axis.linearThreshold)
        if (axis.format != before.format) Rplot_set_axis_format(plot, a, axis.format)
        if (axis.grid != before.grid) Rplot_set_axis_grid(plot, a, axis.grid.toRaven())
        if (axis.inverted != before.inverted) Rplot_set_axis_inverted(plot, a, axis.inverted.toRaven())
        if (axis.locked != before.locked) Rplot_set_axis_locked(plot, a, axis.locked.toRaven())
        if (axis.visible != before.visible) Rplot_set_axis_visible(plot, a, when (axis.visible) { null -> -1; true -> 1; false -> 0 })
        if (axis.range != before.range) {
            val range = axis.range
            if (range == null) Rplot_set_axis_auto_fit(plot, a, R_TRUE) else Rplot_set_axis_range(plot, a, range.start, range.endInclusive)
        }
    }

    private fun syncSeries(plot: Rid, decls: List<SeriesDecl>) {
        val wanted = decls.map { it.key }
        // The series gone, from the last, as Raven's indices shift.
        for (i in series.indices.reversed()) {
            if (series[i].key !in wanted) {
                Rplot_remove_series(plot, i)
                series.removeAt(i)
            }
        }
        var kept = 0
        while (kept < series.size && series[kept].key == wanted[kept]) kept++
        for (i in series.indices.reversed()) if (i >= kept) Rplot_remove_series(plot, i)
        while (series.size > kept) series.removeAt(series.size - 1)
        for ((i, decl) in decls.withIndex()) {
            val mirrored = if (i < kept) {
                series[i]
            } else {
                Rplot_add_series(plot, decl.style.name)
                Series(decl.key, null, null, null).also { series += it }
            }
            val before = mirrored.style
            val style = decl.style
            if (before == null || style.name != before.name) Rplot_set_series_name(plot, i, style.name)
            if (style.color.isSpecified && style.color != before?.color) {
                Rplot_set_series_color(plot, i, style.color.red, style.color.green, style.color.blue, style.color.alpha)
            }
            if (before == null || style.line != before.line || style.lineWidth != before.lineWidth) Rplot_set_series_line(plot, i, style.line.raven, style.lineWidth)
            if (before == null || style.marker != before.marker || style.markerSize != before.markerSize) {
                Rplot_set_series_marker(plot, i, style.marker.raven, style.markerSize)
            }
            if (before == null || style.markerFilled != before.markerFilled) Rplot_set_series_marker_filled(plot, i, style.markerFilled.toRaven())
            if (before == null || style.step != before.step) Rplot_set_series_step(plot, i, style.step.toRaven())
            if (before == null || style.fillOpacity != before.fillOpacity) Rplot_set_series_fill(plot, i, style.fillOpacity)
            if (before == null || style.axes != before.axes) Rplot_set_series_axes(plot, i, style.axes.x.raven, style.axes.y.raven)
            mirrored.style = style
            val data = decl.data
            if (data == null) {
                if (decl.y !== mirrored.y || decl.x !== mirrored.x || mirrored.data != null) {
                    plotCalls.setData(plot, i, decl.x, decl.y!!)
                    mirrored.y = decl.y
                    mirrored.x = decl.x
                    mirrored.data = null
                }
                if (mirrored.maxPoints != 0) {
                    Rplot_set_series_max_points(plot, i, 0)
                    mirrored.maxPoints = 0
                }
            } else {
                if (data.maxPoints != mirrored.maxPoints) {
                    Rplot_set_series_max_points(plot, i, data.maxPoints)
                    mirrored.maxPoints = data.maxPoints
                }
                syncStream(plot, i, mirrored, data)
            }
            if (decl.visible != null && decl.visible != mirrored.visible) {
                Rplot_set_series_visible(plot, i, decl.visible.toRaven())
                mirrored.visible = decl.visible
            }
        }
    }

    /** Sends what was appended to [data] since the last sync: only the new points, or all of them after a clear or a trim past them. */
    private fun syncStream(plot: Rid, index: Int, mirrored: Series, data: PlotSeriesData) {
        val fresh = mirrored.data !== data || mirrored.generation != data.generation
        val pending = data.appended - mirrored.sent
        if (fresh || pending > data.size) {
            plotCalls.setData(plot, index, if (data.withX == true) data.xs.toDoubleArray() else null, data.ys.toDoubleArray())
        } else if (pending > 0) {
            val from = data.size - pending.toInt()
            plotCalls.appendData(
                plot, index,
                if (data.withX == true) data.xs.subList(from, data.size).toDoubleArray() else null,
                data.ys.subList(from, data.size).toDoubleArray(),
            )
        }
        mirrored.data = data
        mirrored.generation = data.generation
        mirrored.sent = data.appended
        mirrored.y = null
        mirrored.x = null
    }

    private fun syncLines(plot: Rid, decls: List<LineDecl>) {
        var kept = 0
        while (kept < lines.size && kept < decls.size && lines[kept].key == decls[kept].key &&
            lines[kept].axis == decls[kept].axis && lines[kept].label == decls[kept].label
        ) kept++
        for (i in lines.indices.reversed()) if (i >= kept) Rplot_remove_drag_line(plot, i)
        while (lines.size > kept) lines.removeAt(lines.size - 1)
        for ((i, decl) in decls.withIndex()) {
            val mirrored = if (i < kept) {
                lines[i]
            } else {
                Rplot_add_drag_line(plot, decl.axis.raven, decl.value, decl.label)
                Line(decl.key, decl.axis, decl.label, null).also { lines += it }
            }
            if (decl.color.isSpecified && decl.color != mirrored.color) {
                Rplot_set_drag_line_color(plot, i, decl.color.red, decl.color.green, decl.color.blue, decl.color.alpha)
                mirrored.color = decl.color
            }
        }
    }
}

/** How a series' points reach Raven; the tests replace [plotCalls] to count them. */
internal open class PlotCalls {
    open fun appendData(plot: Rid, series: Int, x: DoubleArray?, y: DoubleArray) {
        if (y.isEmpty()) return
        y.usePinned { ys ->
            if (x == null) {
                Rplot_append_series_data(plot, series, null, ys.addressOf(0), y.size)
            } else {
                x.usePinned { xs -> Rplot_append_series_data(plot, series, xs.addressOf(0), ys.addressOf(0), y.size) }
            }
        }
    }

    open fun setData(plot: Rid, series: Int, x: DoubleArray?, y: DoubleArray) {
        val count = if (x == null) y.size else minOf(x.size, y.size)
        if (count == 0) {
            Rplot_clear_series_data(plot, series)
            return
        }
        y.usePinned { ys ->
            if (x == null) {
                Rplot_set_series_data(plot, series, null, ys.addressOf(0), count)
            } else {
                x.usePinned { xs -> Rplot_set_series_data(plot, series, xs.addressOf(0), ys.addressOf(0), count) }
            }
        }
    }
}

internal var plotCalls: PlotCalls = PlotCalls()

/**
 * A [Plot]'s view, which stays Raven's (drag, wheel, pinch, a double click to fit): each axis's
 * visible range, read once a frame and on Raven's view callback, and the moves [fit] and
 * [setRange]. A move asked for before the plot is shown is made once it is.
 */
@Stable
public class PlotState {
    private val ranges = Array(4) { mutableStateOf(0.0..0.0) }

    /** The visible range of [axis]. */
    public fun range(axis: PlotAxisId): ClosedFloatingPointRange<Double> = ranges[axis.ordinal].value

    public val xRange: ClosedFloatingPointRange<Double> get() = range(PlotAxisId.X)
    public val yRange: ClosedFloatingPointRange<Double> get() = range(PlotAxisId.Y)
    public val x2Range: ClosedFloatingPointRange<Double> get() = range(PlotAxisId.X2)
    public val y2Range: ClosedFloatingPointRange<Double> get() = range(PlotAxisId.Y2)

    internal var plot: Rid? = null
    private val pending = ArrayList<(Rid) -> Unit>()

    /** Fits every axis that isn't locked to the data, and has them follow it again (`Rplot_fit`). */
    public fun fit(): Unit = run { Rplot_fit(it) }

    /** Shows [range] on [axis], which stops following the data (`Rplot_set_axis_range`). */
    public fun setRange(axis: PlotAxisId, range: ClosedFloatingPointRange<Double>): Unit =
        run { Rplot_set_axis_range(it, axis.raven, range.start, range.endInclusive) }

    /**
     * Where the data point ([x], [y]) on the X and Y axes is in the plot, from its top left corner,
     * as the view is now; null before the plot is shown.
     */
    public fun dataToPoint(x: Double, y: Double): Offset? {
        val plot = plot?.takeIf { Rwidget_is_valid(it) == R_TRUE } ?: return null
        return memScoped {
            val px = alloc<FloatVar>()
            val py = alloc<FloatVar>()
            Rplot_data_to_point(plot, x, y, px.ptr, py.ptr)
            Offset(px.value, py.value)
        }
    }

    /** The data (x, y) on the X and Y axes at [point] in the plot, as the view is now; null before the plot is shown. */
    public fun pointToData(point: Offset): Pair<Double, Double>? {
        val plot = plot?.takeIf { Rwidget_is_valid(it) == R_TRUE } ?: return null
        return memScoped {
            val x = alloc<DoubleVar>()
            val y = alloc<DoubleVar>()
            Rplot_point_to_data(plot, point.x, point.y, x.ptr, y.ptr)
            x.value to y.value
        }
    }

    private fun run(move: (Rid) -> Unit) {
        val plot = plot?.takeIf { Rwidget_is_valid(it) == R_TRUE }
        if (plot == null) {
            pending += move
            return
        }
        move(plot)
        read(plot)
    }

    internal fun attached(plot: Rid) {
        this.plot = plot
        pending.forEach { it(plot) }
        pending.clear()
    }

    internal fun read(plot: Rid) = memScoped {
        val min = alloc<DoubleVar>()
        val max = alloc<DoubleVar>()
        for (axis in PlotAxisId.entries) {
            Rplot_get_axis_range(plot, axis.raven, min.ptr, max.ptr)
            val range = min.value..max.value
            if (ranges[axis.ordinal].value != range) ranges[axis.ordinal].value = range
        }
    }
}

/** A [PlotState]. */
@Composable
public fun rememberPlotState(): PlotState = remember { PlotState() }

/** Points a [PlotState] at its plot while the plot's node holds it; reads the view once a frame. */
private class PlotFollower : WidgetFollower {
    private var widget: Rid? = null

    var state: PlotState? = null
        set(value) {
            if (value === field) return
            widget?.let { plot ->
                if (field?.plot == plot) field?.plot = null
                value?.attachTo(plot)
            }
            field = value
        }

    private fun PlotState.attachTo(plot: Rid) {
        if (this.plot != null && this.plot != plot) warnSecondScrollable("PlotState") else attached(plot)
    }

    override fun attach(widget: Rid) {
        this.widget = widget
        state?.attachTo(widget)
    }

    override fun follow(widget: Rid) = Unit

    // Once the frame's data is in: the axes that follow the data have moved with it.
    override fun settle(widget: Rid) {
        state?.takeIf { it.plot == widget }?.read(widget)
    }

    override fun detach(widget: Rid) {
        if (state?.plot == widget) state?.plot = null
        this.widget = null
    }
}

private val Title = Property<String> { widget, title -> Rplot_set_title(widget, title) }
private val Legend = Property<PlotLegend> { widget, legend -> Rplot_set_legend(widget, legend.raven) }
private val Crosshair = Property<Boolean> { widget, shown -> Rplot_set_crosshair(widget, shown.toRaven()) }
private val MouseText = Property<Boolean> { widget, shown -> Rplot_set_mouse_text(widget, shown.toRaven()) }
private val Tooltips = Property<Boolean> { widget, shown -> Rplot_set_tooltips(widget, shown.toRaven()) }

/**
 * Raven's plot of series of X / Y points over four axes, each linear, logarithmic or symmetric
 * logarithmic: [content] declares the series and the drag lines, by key. Raven keeps drawing, the
 * view (the user moves it, zooms it and fits it again), the legend and series hidden from it;
 * [state] reads the view and moves it. The [crosshair] follows the pointer; [mouseText] writes its
 * coordinates in a corner, [tooltips] the point under it.
 */
@Composable
public fun Plot(
    modifier: Modifier = Modifier,
    state: PlotState = rememberPlotState(),
    title: String = "",
    xAxis: PlotAxis = PlotAxis(),
    yAxis: PlotAxis = PlotAxis(),
    x2Axis: PlotAxis = PlotAxis(grid = false),
    y2Axis: PlotAxis = PlotAxis(grid = false),
    legend: PlotLegend = PlotLegend.TopRight,
    crosshair: Boolean = false,
    mouseText: Boolean = true,
    tooltips: Boolean = true,
    onSeriesVisibleChange: (key: Any, visible: Boolean) -> Unit = { _, _ -> },
    content: PlotScope.() -> Unit,
) {
    val decls = PlotDecls().apply(content)
    val data = PlotData(listOf(xAxis, yAxis, x2Axis, y2Axis), decls)
    val mirror = remember { PlotMirror() }
    val follower = remember { PlotFollower() }
    val lines = decls.lines
    RavenWidget(PlotWidget, modifier, {
        bind(follower)
        set(state) { follower.state = it }
        bind(title, Title)
        // The series and lines before the lines' values, which are of Raven's lines in order.
        set(data) { mirror.sync(widget, it) }
        bind(data, PlotDragLineValues) { lines.map { it.value } }
        bind({ line: Int, value: Double -> lines.getOrNull(line)?.onValueChange?.invoke(value) ?: Unit }, PlotDragLineMoved)
        bind({ state.plot?.let(state::read) ?: Unit }, PlotViewChanged)
        bind({ index: Int, visible: Boolean ->
            val key = mirror.keyAt(index)
            val declared = decls.series.firstOrNull { it.key == key }
            if (key != null) onSeriesVisibleChange(key, visible)
            // Controlled: the app's value until it composes the user's; one it doesn't take reverts.
            state.plot?.let { mirror.revertVisible(it, index, declared?.visible) }
        }, PlotSeriesToggled)
        bind(legend, Legend)
        bind(crosshair, Crosshair)
        bind(mouseText, MouseText)
        bind(tooltips, Tooltips)
    })
}
