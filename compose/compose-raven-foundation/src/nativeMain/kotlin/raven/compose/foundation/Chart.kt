package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import raven.cinterop.RChartKind
import raven.cinterop.R_CHART_DONUT
import raven.cinterop.R_CHART_GAUGE
import raven.cinterop.R_CHART_HEATMAP
import raven.cinterop.R_CHART_PIE
import raven.cinterop.R_CHART_SPARKLINE
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_CHART
import raven.cinterop.Rchart_add_band
import raven.cinterop.Rchart_add_slice
import raven.cinterop.Rchart_clear_bands
import raven.cinterop.Rchart_remove_slice
import raven.cinterop.Rchart_set_cell
import raven.cinterop.Rchart_set_center_text
import raven.cinterop.Rchart_set_color
import raven.cinterop.Rchart_set_color_scale
import raven.cinterop.Rchart_set_column_labels
import raven.cinterop.Rchart_set_fill
import raven.cinterop.Rchart_set_format
import raven.cinterop.Rchart_set_grid
import raven.cinterop.Rchart_set_hole
import raven.cinterop.Rchart_set_kind
import raven.cinterop.Rchart_set_legend
import raven.cinterop.Rchart_set_marker
import raven.cinterop.Rchart_set_range
import raven.cinterop.Rchart_set_row_labels
import raven.cinterop.Rchart_set_slice_color
import raven.cinterop.Rchart_set_slice_label
import raven.cinterop.Rchart_set_slice_value
import raven.cinterop.Rchart_set_title
import raven.cinterop.Rchart_set_value
import raven.cinterop.Rchart_set_values
import raven.cinterop.Rid
import raven.compose.ui.ChartCellClicked
import raven.compose.ui.ChartSelection
import raven.compose.ui.ChartSliceClicked
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified

// The four dashboard charts over Raven's one Chart widget, its kind set by the composable. Their
// lists are compared by value and each item given to Raven by index, so a change glides as Raven
// draws it rather than starting the chart again.

/** A slice of a [PieChart]: its [label], its [value] (0 or more), and its [color] (unspecified: Raven's palette). */
@Immutable
public data class PieSlice(val label: String, val value: Double, val color: Color = Color.Unspecified) {
    init {
        require(value >= 0.0 && value.isFinite()) { "a slice's value is 0 or more, not $value" }
    }
}

/**
 * A coloured part of a [Gauge]'s range, from [from] to [to]; the arc takes the colour of the band
 * its value is in. An unspecified [color] is the theme's success, warning and danger in turn.
 */
@Immutable
public data class GaugeBand(val from: Double, val to: Double, val color: Color = Color.Unspecified) {
    init {
        require(from.isFinite() && to.isFinite()) { "a band runs between two numbers, not $from to $to" }
    }
}

private fun chartWidget(name: String) = WidgetDescriptor(name, R_WIDGET_CHART, events = listOf(ChartSliceClicked, ChartCellClicked))

private val PieWidget = chartWidget("PieChart")
private val GaugeWidget = chartWidget("Gauge")
private val HeatmapWidget = chartWidget("Heatmap")
private val SparklineWidget = chartWidget("Sparkline")

private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE

/** Raven's colour for [color]; unspecified gives back Raven's own (an alpha of 0). */
private inline fun Color.toRaven(set: (Float, Float, Float, Float) -> Unit) =
    if (isSpecified) set(red, green, blue, alpha) else set(0f, 0f, 0f, 0f)

private val Kind = Property<RChartKind> { widget, kind -> Rchart_set_kind(widget, kind) }
private val Title = Property<String> { widget, title -> Rchart_set_title(widget, title) }
private val Format = Property<String> { widget, format -> Rchart_set_format(widget, format) }
private val Legend = Property<Boolean> { widget, shown -> Rchart_set_legend(widget, shown.toRaven()) }
private val Hole = Property<Float> { widget, hole -> if (hole > 0f) Rchart_set_hole(widget, hole) }
private val CenterText = Property<Pair<String?, String?>> { widget, (text, caption) -> Rchart_set_center_text(widget, text, caption) }
private val ChartColor = Property<Color> { widget, color -> color.toRaven { r, g, b, a -> Rchart_set_color(widget, r, g, b, a) } }
private val Value = Property<Double> { widget, value -> Rchart_set_value(widget, value) }
private val Fill = Property<Boolean> { widget, fill -> Rchart_set_fill(widget, fill.toRaven()) }
private val Marker = Property<Boolean> { widget, shown -> Rchart_set_marker(widget, shown.toRaven()) }
private val RowLabels = Property<List<String>> { widget, labels -> Rchart_set_row_labels(widget, labels.joinToString("|")) }
private val ColumnLabels = Property<List<String>> { widget, labels -> Rchart_set_column_labels(widget, labels.joinToString("|")) }

/** A fixed range, or null to follow the values (Raven's range of equal ends). */
private val Range = Property<ClosedFloatingPointRange<Double>?> { widget, range ->
    if (range == null) Rchart_set_range(widget, 0.0, 0.0) else Rchart_set_range(widget, range.start, range.endInclusive)
}

/** The heatmap's colours of its lowest and highest values; Raven can't go back to its own, so null keeps the last. */
private val ColorScale = Property<Pair<Color, Color>?> { widget, scale ->
    if (scale != null) {
        val (low, high) = scale
        Rchart_set_color_scale(widget, low.red, low.green, low.blue, low.alpha, high.red, high.green, high.blue, high.alpha)
    }
}

/** The slices as Raven has them: each one changed in place, those past the end removed or added. */
private class SliceMirror {
    private var slices: List<PieSlice> = emptyList()

    fun sync(chart: Rid, wanted: List<PieSlice>) {
        for (i in slices.indices.reversed()) if (i >= wanted.size) Rchart_remove_slice(chart, i)
        for ((i, slice) in wanted.withIndex()) {
            val before = slices.getOrNull(i)
            if (before == null) Rchart_add_slice(chart, slice.label, slice.value)
            if (before != null && slice.label != before.label) Rchart_set_slice_label(chart, i, slice.label)
            if (before != null && slice.value != before.value) Rchart_set_slice_value(chart, i, slice.value)
            if (slice.color != (before?.color ?: Color.Unspecified)) {
                slice.color.toRaven { r, g, b, a -> Rchart_set_slice_color(chart, i, r, g, b, a) }
            }
        }
        slices = wanted
    }
}

/** The heatmap's cells as Raven has them: set one by one while the size stays, the whole grid when it changes. */
private class GridMirror {
    private var rows = 0
    private var columns = 0
    private var cells = FloatArray(0)

    fun sync(chart: Rid, values: List<DoubleArray>) {
        val rows = values.size
        val columns = values.maxOfOrNull { it.size } ?: 0
        // A short row ends in empty cells, as Raven's XML has them.
        val cells = FloatArray(rows * columns) { values[it / columns].getOrElse(it % columns) { Double.NaN }.toFloat() }
        if (rows == this.rows && columns == this.columns) {
            for (i in cells.indices) {
                if (cells[i].toBits() != this.cells[i].toBits()) Rchart_set_cell(chart, i / columns, i % columns, cells[i])
            }
        } else if (cells.isEmpty()) {
            Rchart_set_grid(chart, rows, columns, null)
        } else {
            cells.usePinned { Rchart_set_grid(chart, rows, columns, it.addressOf(0)) }
        }
        this.rows = rows
        this.columns = columns
        this.cells = cells
    }
}

/** The sparkline's values as Raven has them, set again only when they differ. */
private class ValuesMirror {
    private var values: FloatArray? = null

    fun sync(chart: Rid, wanted: DoubleArray) {
        val floats = FloatArray(wanted.size) { wanted[it].toFloat() }
        if (values?.contentEquals(floats) == true) return
        if (floats.isEmpty()) Rchart_set_values(chart, null, 0) else floats.usePinned { Rchart_set_values(chart, it.addressOf(0), floats.size) }
        values = floats
    }
}

/**
 * Raven's pie of [slices], a donut when [hole] is from 0.2 to 0.9 (a part of the radius), with
 * [centerText] over [centerCaption] in its middle (a null [centerText] shows the total). The
 * [selectedSlice] is controlled: a click on a slice selects it, a second one unselects it, and
 * [onSelectedSliceChange] is told either way. [format] is a printf format for the values; the
 * [legend] lists the slices beside it.
 */
@Composable
public fun PieChart(
    slices: List<PieSlice>,
    modifier: Modifier = Modifier,
    selectedSlice: Int? = null,
    onSelectedSliceChange: (Int?) -> Unit = {},
    hole: Float = 0f,
    centerText: String? = null,
    centerCaption: String? = null,
    title: String = "",
    format: String = "%g",
    legend: Boolean = true,
) {
    require(hole == 0f || hole in 0.2f..0.9f) { "a donut's hole is from 0.2 to 0.9 of its radius, or 0 for a pie, not $hole" }
    require(selectedSlice == null || selectedSlice in slices.indices) { "the selected slice $selectedSlice isn't one of the ${slices.size}" }
    val mirror = remember { SliceMirror() }
    RavenWidget(PieWidget, modifier, {
        bind(if (hole > 0f) R_CHART_DONUT else R_CHART_PIE, Kind)
        bind(hole, Hole)
        set(slices) { mirror.sync(widget, it) }
        // Once the slices are in: the selection is of Raven's slices.
        bind(slices to selectedSlice, ChartSelection) { selectedSlice }
        bind({ slice: Int, selected: Boolean -> onSelectedSliceChange(if (selected) slice else null) }, ChartSliceClicked)
        bind(centerText to centerCaption, CenterText)
        bind(title, Title)
        bind(format, Format)
        bind(legend, Legend)
    })
}

/**
 * Raven's gauge: [value] on an arc over [range], [bands] colouring parts of it, [title] under the
 * value, written with [format] (printf). The arc outside any band is [color] (unspecified: the accent).
 */
@Composable
public fun Gauge(
    value: Double,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Double> = 0.0..100.0,
    bands: List<GaugeBand> = emptyList(),
    title: String = "",
    format: String = "%g",
    color: Color = Color.Unspecified,
) {
    require(range.start < range.endInclusive) { "a gauge's range runs upwards, not $range" }
    RavenWidget(GaugeWidget, modifier, {
        bind(R_CHART_GAUGE, Kind)
        bind(range, Range)
        bind(value, Value)
        set(bands) { bands ->
            Rchart_clear_bands(widget)
            bands.forEach { band -> band.color.toRaven { r, g, b, a -> Rchart_add_band(widget, band.from, band.to, r, g, b, a) } }
        }
        bind(title, Title)
        bind(format, Format)
        bind(color, ChartColor)
    })
}

/**
 * Raven's heatmap: [values] row after row, NaN an empty cell (a short row ends in empty cells),
 * with [rowLabels] at the left and [columnLabels] over the columns. The colours go from the first
 * of [colorScale] to the second (null: a tint of the accent to the accent; back to null keeps the
 * last), over [range] (null: the values'). [onCellClick] is told of a click on a cell.
 */
@Composable
public fun Heatmap(
    values: List<DoubleArray>,
    modifier: Modifier = Modifier,
    rowLabels: List<String> = emptyList(),
    columnLabels: List<String> = emptyList(),
    colorScale: Pair<Color, Color>? = null,
    range: ClosedFloatingPointRange<Double>? = null,
    onCellClick: (row: Int, column: Int, value: Double) -> Unit = { _, _, _ -> },
    title: String = "",
    format: String = "%g",
) {
    val mirror = remember { GridMirror() }
    RavenWidget(HeatmapWidget, modifier, {
        bind(R_CHART_HEATMAP, Kind)
        set(values) { mirror.sync(widget, it) }
        bind(rowLabels, RowLabels)
        bind(columnLabels, ColumnLabels)
        bind(colorScale, ColorScale)
        bind(range, Range)
        bind({ row: Int, column: Int, value: Float -> onCellClick(row, column, value.toDouble()) }, ChartCellClicked)
        bind(title, Title)
        bind(format, Format)
    })
}

/**
 * Raven's sparkline of [values], NaN a gap, its height over [range] (null: the values'), the area
 * under it shaded when [fill], a dot on the last value when [lastPointMarker], in [color]
 * (unspecified: the accent). The pointer shows a value, written with [format] (printf).
 */
@Composable
public fun Sparkline(
    values: DoubleArray,
    modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Double>? = null,
    fill: Boolean = false,
    lastPointMarker: Boolean = false,
    color: Color = Color.Unspecified,
    format: String = "%g",
) {
    val mirror = remember { ValuesMirror() }
    RavenWidget(SparklineWidget, modifier, {
        bind(R_CHART_SPARKLINE, Kind)
        set(values) { mirror.sync(widget, it) }
        bind(range, Range)
        bind(fill, Fill)
        bind(lastPointMarker, Marker)
        bind(color, ChartColor)
        bind(format, Format)
    })
}
