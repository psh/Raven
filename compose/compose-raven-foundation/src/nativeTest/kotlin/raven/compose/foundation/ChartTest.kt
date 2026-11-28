package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_CHART_DONUT
import raven.cinterop.R_CHART_GAUGE
import raven.cinterop.R_CHART_HEATMAP
import raven.cinterop.R_CHART_PIE
import raven.cinterop.R_CHART_SPARKLINE
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rchart_get_band_count
import raven.cinterop.Rchart_get_cell
import raven.cinterop.Rchart_get_column_count
import raven.cinterop.Rchart_get_column_label
import raven.cinterop.Rchart_get_kind
import raven.cinterop.Rchart_get_range
import raven.cinterop.Rchart_get_row_count
import raven.cinterop.Rchart_get_row_label
import raven.cinterop.Rchart_get_selected
import raven.cinterop.Rchart_get_slice_count
import raven.cinterop.Rchart_get_slice_label
import raven.cinterop.Rchart_get_slice_value
import raven.cinterop.Rchart_get_title
import raven.cinterop.Rchart_get_total
import raven.cinterop.Rchart_get_value
import raven.cinterop.Rchart_get_value_at
import raven.cinterop.Rchart_get_value_count
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** PieChart, Gauge, Heatmap and Sparkline over Raven's Chart. */
class ChartTest {
    private fun RavenTestScope.chart(): Rid = onNodeWithTag("chart").fetchWidget()

    private fun labels(chart: Rid) = List(Rchart_get_slice_count(chart)) { Rchart_get_slice_label(chart, it).toRavenString() }

    private fun values(chart: Rid) = List(Rchart_get_slice_count(chart)) { Rchart_get_slice_value(chart, it) }

    private fun range(chart: Rid) = memScoped {
        val min = alloc<DoubleVar>()
        val max = alloc<DoubleVar>()
        Rchart_get_range(chart, min.ptr, max.ptr)
        min.value..max.value
    }

    /** A click at ([fx], [fy]), as parts of the chart's width and height, as the user would. */
    private fun RavenTestScope.click(chart: Rid, fx: Float, fy: Float) {
        val rect = widgetRect(chart)
        val window = Rwidget_get_window(chart)
        Rwindow_inject_mouse_move(window, rect.x + rect.width * fx, rect.y + rect.height * fy)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
    }

    @Test
    fun slicesAreChangedInPlaceAddedAndRemoved() = runRavenTest {
        var slices by mutableStateOf(listOf(PieSlice("A", 1.0), PieSlice("B", 2.0), PieSlice("C", 3.0)))
        setContent { PieChart(slices, Modifier.size(300.dp, 300.dp).testTag("chart"), title = "Shares") }
        val chart = chart()
        assertEquals(R_CHART_PIE, Rchart_get_kind(chart))
        assertEquals("Shares", Rchart_get_title(chart).toRavenString())
        assertEquals(listOf("A", "B", "C"), labels(chart))
        assertEquals(6.0, Rchart_get_total(chart))

        slices = listOf(PieSlice("A", 4.0), PieSlice("Bee", 2.0), PieSlice("C", 3.0))
        waitForIdle()
        assertEquals(listOf("A", "Bee", "C"), labels(chart))
        assertEquals(listOf(4.0, 2.0, 3.0), values(chart))

        slices = slices.take(2) + PieSlice("D", 5.0) + PieSlice("E", 1.0)
        waitForIdle()
        assertEquals(listOf("A", "Bee", "D", "E"), labels(chart))
        assertEquals(listOf(4.0, 2.0, 5.0, 1.0), values(chart))
        slices = slices.take(1)
        waitForIdle()
        assertEquals(listOf("A"), labels(chart))
    }

    @Test
    fun theSelectionIsReportedAndARefusedOneReverts() = runRavenTest {
        var selected by mutableStateOf<Int?>(null)
        var take by mutableStateOf(true)
        val reported = mutableListOf<Int?>()
        setContent {
            // Two halves: the first on the right (Raven turns clockwise from the top), the second on the left.
            PieChart(
                listOf(PieSlice("Right", 1.0), PieSlice("Left", 1.0)), Modifier.size(300.dp, 300.dp).testTag("chart"),
                selectedSlice = selected, onSelectedSliceChange = { reported += it; if (take) selected = it }, legend = false,
            )
        }
        val chart = chart()
        assertEquals(-1, Rchart_get_selected(chart))
        click(chart, 0.7f, 0.5f)
        assertEquals(listOf<Int?>(0), reported)
        assertEquals(0, Rchart_get_selected(chart))

        take = false
        waitForIdle()
        click(chart, 0.3f, 0.5f)
        assertEquals(listOf<Int?>(0, 1), reported)
        assertEquals(0, Rchart_get_selected(chart), "refused: back to the app's selection")

        take = true
        waitForIdle()
        click(chart, 0.7f, 0.5f)
        assertEquals(listOf<Int?>(0, 1, null), reported, "a second click on the selected slice unselects it")
        assertEquals(-1, Rchart_get_selected(chart))

        selected = 1
        waitForIdle()
        assertEquals(1, Rchart_get_selected(chart), "the app's own selection")
    }

    @Test
    fun aHoleMakesADonut() = runRavenTest {
        var hole by mutableStateOf(0.6f)
        setContent { PieChart(listOf(PieSlice("A", 1.0)), Modifier.size(300.dp, 300.dp).testTag("chart"), hole = hole, centerText = "1k") }
        val chart = chart()
        assertEquals(R_CHART_DONUT, Rchart_get_kind(chart))
        hole = 0f
        waitForIdle()
        assertEquals(R_CHART_PIE, Rchart_get_kind(chart))
        assertEquals(listOf("A"), labels(chart), "the slices kept")
    }

    @Test
    fun aGaugeHasItsValueRangeAndBands() = runRavenTest {
        var value by mutableStateOf(64.0)
        var bands by mutableStateOf(listOf(GaugeBand(0.0, 60.0), GaugeBand(60.0, 85.0), GaugeBand(85.0, 100.0)))
        setContent { Gauge(value, Modifier.size(200.dp, 160.dp).testTag("chart"), range = 0.0..120.0, bands = bands, title = "CPU", format = "%.0f%%") }
        val chart = chart()
        assertEquals(R_CHART_GAUGE, Rchart_get_kind(chart))
        assertEquals(64.0, Rchart_get_value(chart))
        assertEquals(0.0..120.0, range(chart))
        assertEquals(3, Rchart_get_band_count(chart))
        value = 91.0
        bands = bands.take(2)
        waitForIdle()
        assertEquals(91.0, Rchart_get_value(chart))
        assertEquals(2, Rchart_get_band_count(chart))
    }

    @Test
    fun heatmapCellsAreSetInPlaceAndAClickIsReported() = runRavenTest {
        var values by mutableStateOf(listOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(3.0, 4.0)))
        val clicks = mutableListOf<Triple<Int, Int, Double>>()
        setContent {
            Heatmap(
                values, Modifier.size(300.dp, 200.dp).testTag("chart"), rowLabels = listOf("Mon", "Tue"), columnLabels = listOf("am", "pm"),
                onCellClick = { row, column, value -> clicks += Triple(row, column, value) },
            )
        }
        val chart = chart()
        assertEquals(R_CHART_HEATMAP, Rchart_get_kind(chart))
        assertEquals(2, Rchart_get_row_count(chart))
        assertEquals(2, Rchart_get_column_count(chart))
        assertEquals(4f, Rchart_get_cell(chart, 1, 1))
        assertEquals("Tue", Rchart_get_row_label(chart, 1).toRavenString())
        assertEquals("pm", Rchart_get_column_label(chart, 1).toRavenString())

        values = listOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(3.0, 40.0))
        waitForIdle()
        assertEquals(40f, Rchart_get_cell(chart, 1, 1))
        // A short row ends in an empty cell.
        values = listOf(doubleArrayOf(1.0, 2.0, 5.0), doubleArrayOf(3.0))
        waitForIdle()
        assertEquals(3, Rchart_get_column_count(chart))
        assertTrue(Rchart_get_cell(chart, 1, 2).isNaN())

        values = listOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(3.0, 4.0))
        waitForIdle()
        // Past the row labels at the left: the cells fill the rest, the scale under them.
        click(chart, 0.85f, 0.2f)
        assertEquals(listOf(Triple(0, 1, 2.0)), clicks)
    }

    @Test
    fun aSparklineHasItsValues() = runRavenTest {
        var values by mutableStateOf(doubleArrayOf(3.0, 5.0, 4.0))
        setContent { Sparkline(values, Modifier.size(160.dp, 40.dp).testTag("chart"), range = 0.0..10.0) }
        val chart = chart()
        assertEquals(R_CHART_SPARKLINE, Rchart_get_kind(chart))
        assertEquals(3, Rchart_get_value_count(chart))
        assertEquals(5f, Rchart_get_value_at(chart, 1))
        assertEquals(0.0..10.0, range(chart))
        values = values + 8.0
        waitForIdle()
        assertEquals(4, Rchart_get_value_count(chart))
        assertEquals(8f, Rchart_get_value_at(chart, 3))
    }
}
