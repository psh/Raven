package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_PLOT_SCALE_LOG
import raven.cinterop.R_PLOT_X
import raven.cinterop.R_PLOT_Y
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rplot_get_axis_label
import raven.cinterop.Rplot_get_axis_range
import raven.cinterop.Rplot_get_axis_scale
import raven.cinterop.Rplot_get_drag_line_count
import raven.cinterop.Rplot_get_drag_line_value
import raven.cinterop.Rplot_get_point
import raven.cinterop.Rplot_get_point_count
import raven.cinterop.Rplot_get_series_count
import raven.cinterop.Rplot_get_series_name
import raven.cinterop.Rplot_get_title
import raven.cinterop.Rplot_data_to_point
import raven.cinterop.Rplot_is_axis_auto_fit
import raven.cinterop.Rplot_set_axis_range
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
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Plot over Raven's Plot, and PlotState. */
class PlotTest {
    @AfterTest
    fun restore() {
        plotCalls = PlotCalls()
    }

    private fun RavenTestScope.plot(): Rid = onNodeWithTag("plot").fetchWidget()

    private fun names(plot: Rid) = List(Rplot_get_series_count(plot)) { Rplot_get_series_name(plot, it).toRavenString() }

    private fun point(plot: Rid, series: Int, index: Int): Pair<Double, Double> = memScoped {
        val x = alloc<DoubleVar>()
        val y = alloc<DoubleVar>()
        Rplot_get_point(plot, series, index, x.ptr, y.ptr)
        x.value to y.value
    }

    private fun range(plot: Rid, axis: UInt) = memScoped {
        val min = alloc<DoubleVar>()
        val max = alloc<DoubleVar>()
        Rplot_get_axis_range(plot, axis, min.ptr, max.ptr)
        min.value..max.value
    }

    @Test
    fun theDataIsSetOnlyOnANewArray() = runRavenTest {
        val sets = mutableListOf<Int>()
        plotCalls = object : PlotCalls() {
            override fun setData(plot: Rid, series: Int, x: DoubleArray?, y: DoubleArray) {
                sets += series
                super.setData(plot, series, x, y)
            }
        }
        var data by mutableStateOf(doubleArrayOf(1.0, 4.0, 9.0))
        var title by mutableStateOf("Squares")
        setContent {
            Plot(Modifier.size(400.dp, 300.dp).testTag("plot"), title = title) {
                series("squares", data, name = "Squares")
                series("xy", Values, x = Points, name = "XY")
            }
        }
        val plot = plot()
        assertEquals("Squares", Rplot_get_title(plot).toRavenString())
        assertEquals(3, Rplot_get_point_count(plot, 0))
        assertEquals(1.0 to 4.0, point(plot, 0, 1), "x numbered from 0")
        assertEquals(20.0 to 3.0, point(plot, 1, 1))
        assertEquals(listOf(0, 1), sets)

        title = "Squared"
        waitForIdle()
        assertEquals("Squared", Rplot_get_title(plot).toRavenString())
        assertEquals(listOf(0, 1), sets, "the same arrays: not set again")
        data = doubleArrayOf(1.0, 4.0, 9.0, 16.0)
        waitForIdle()
        assertEquals(listOf(0, 1, 0), sets)
        assertEquals(4, Rplot_get_point_count(plot, 0))
    }

    @Test
    fun seriesAreAddedRemovedAndReorderedByKey() = runRavenTest {
        var keys by mutableStateOf(listOf("a", "b", "c"))
        setContent {
            Plot(Modifier.size(400.dp, 300.dp).testTag("plot")) {
                keys.forEach { series(it, doubleArrayOf(1.0, 2.0), name = it.uppercase()) }
            }
        }
        val plot = plot()
        assertEquals(listOf("A", "B", "C"), names(plot))
        keys = listOf("a", "c")
        waitForIdle()
        assertEquals(listOf("A", "C"), names(plot))
        keys = listOf("c", "d", "a")
        waitForIdle()
        assertEquals(listOf("C", "D", "A"), names(plot))
        assertEquals(2, Rplot_get_point_count(plot, 2), "a series made again keeps its data")
    }

    @Test
    fun aDragLineIsControlled() = runRavenTest {
        var cutoff by mutableStateOf(5.0)
        var take by mutableStateOf(true)
        val reported = mutableListOf<Double>()
        setContent {
            Plot(Modifier.size(400.dp, 300.dp).testTag("plot"), xAxis = PlotAxis(range = 0.0..10.0), yAxis = PlotAxis(range = 0.0..10.0)) {
                series("s", doubleArrayOf(0.0, 10.0), x = doubleArrayOf(0.0, 10.0))
                dragLine("cutoff", PlotAxisId.X, cutoff, { reported += it; if (take) cutoff = it }, label = "Cutoff")
            }
        }
        val plot = plot()
        assertEquals(1, Rplot_get_drag_line_count(plot))
        assertEquals(5.0, Rplot_get_drag_line_value(plot, 0))

        fun drag(from: Double, to: Double) {
            val rect = widgetRect(plot)
            val window = Rwidget_get_window(plot)
            val (x0, y0) = toPoint(plot, from, 5.0)
            val (x1, _) = toPoint(plot, to, 5.0)
            Rwindow_inject_mouse_move(window, rect.x + x0, rect.y + y0)
            Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
            Rwindow_inject_mouse_move(window, rect.x + x1, rect.y + y0)
            Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
            waitForIdle()
        }
        drag(5.0, 7.0)
        assertTrue(reported.isNotEmpty() && kotlin.math.abs(reported.last() - 7.0) < 0.2, "moved to about 7: $reported")
        assertEquals(cutoff, Rplot_get_drag_line_value(plot, 0))

        take = false
        val kept = cutoff
        drag(kept, 3.0)
        assertTrue(kotlin.math.abs(reported.last() - 3.0) < 0.2)
        assertEquals(kept, Rplot_get_drag_line_value(plot, 0), "refused, it reverts")

        take = true
        cutoff = 8.5
        waitForIdle()
        assertEquals(8.5, Rplot_get_drag_line_value(plot, 0), "the app's own value")
    }

    @Test
    fun theAxesAreSetWhenTheyChange() = runRavenTest {
        var x by mutableStateOf(PlotAxis(label = "Hz", scale = PlotScale.Log))
        setContent {
            Plot(Modifier.size(400.dp, 300.dp).testTag("plot"), xAxis = x) {
                series("s", doubleArrayOf(1.0, 2.0, 3.0), x = doubleArrayOf(10.0, 100.0, 1000.0))
            }
        }
        val plot = plot()
        assertEquals("Hz", Rplot_get_axis_label(plot, R_PLOT_X).toRavenString())
        assertEquals(R_PLOT_SCALE_LOG, Rplot_get_axis_scale(plot, R_PLOT_X))
        assertEquals(R_TRUE, Rplot_is_axis_auto_fit(plot, R_PLOT_X), "no range: it fits the data")
        x = x.copy(range = 20.0..500.0)
        waitForIdle()
        assertEquals(R_FALSE, Rplot_is_axis_auto_fit(plot, R_PLOT_X))
        assertEquals(20.0..500.0, range(plot, R_PLOT_X))
        x = x.copy(range = null)
        waitForIdle()
        assertEquals(R_TRUE, Rplot_is_axis_auto_fit(plot, R_PLOT_X))
    }

    @Test
    fun thePlotStateReadsTheViewAndMovesIt() = runRavenTest {
        val state = PlotState()
        state.setRange(PlotAxisId.Y, -1.0..1.0)
        setContent {
            Plot(Modifier.size(400.dp, 300.dp).testTag("plot"), state = state) {
                series("s", doubleArrayOf(0.0, 2.0, 4.0), x = doubleArrayOf(0.0, 1.0, 2.0))
            }
        }
        val plot = plot()
        frame()
        assertEquals(-1.0..1.0, state.yRange, "asked for before it was shown, made once it is")
        // The view moved elsewhere: read as the frame settles.
        Rplot_set_axis_range(plot, R_PLOT_X, 5.0, 6.0)
        frame()
        assertEquals(5.0..6.0, state.xRange)
        state.setRange(PlotAxisId.X, 0.5..1.5)
        assertEquals(0.5..1.5, state.xRange)
        state.fit()
        assertTrue(state.yRange.start <= 0.0 && state.yRange.endInclusive >= 4.0, "fitted to the data: ${state.yRange}")
        assertEquals(R_TRUE, Rplot_is_axis_auto_fit(plot, R_PLOT_Y))
        assertEquals(range(plot, R_PLOT_Y), state.range(PlotAxisId.Y))
    }

    private fun toPoint(plot: Rid, x: Double, y: Double): Pair<Float, Float> = memScoped {
        val px = alloc<FloatVar>()
        val py = alloc<FloatVar>()
        Rplot_data_to_point(plot, x, y, px.ptr, py.ptr)
        px.value to py.value
    }

    private companion object {
        val Points = doubleArrayOf(10.0, 20.0)
        val Values = doubleArrayOf(2.0, 3.0)
    }
}
