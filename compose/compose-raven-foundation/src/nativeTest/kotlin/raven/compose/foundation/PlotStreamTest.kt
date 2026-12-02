@file:OptIn(InternalComposeRavenApi::class)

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
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rplot_data_to_point
import raven.cinterop.Rplot_get_point
import raven.cinterop.Rplot_get_point_count
import raven.cinterop.Rplot_is_series_visible
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** PlotSeriesData's appends and rolling window, and series visibility controlled from the legend. */
class PlotStreamTest {
    @AfterTest
    fun restore() {
        plotCalls = PlotCalls()
    }

    private fun RavenTestScope.plot(): Rid = onNodeWithTag("plot").fetchWidget()

    private fun lastY(plot: Rid): Double = memScoped {
        val x = alloc<DoubleVar>()
        val y = alloc<DoubleVar>()
        Rplot_get_point(plot, 0, Rplot_get_point_count(plot, 0) - 1, x.ptr, y.ptr)
        y.value
    }

    /** Clicks the first name of a top-left legend, as Raven's own test does: inside the data area's corner. */
    private fun RavenTestScope.clickFirstLegendEntry() {
        val plot = plot()
        val rect = widgetRect(plot)
        val (px, py) = memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            Rplot_data_to_point(plot, 0.0, 4.0, x.ptr, y.ptr)
            x.value to y.value
        }
        val window = Rwidget_get_window(plot)
        Rwindow_inject_mouse_move(window, rect.x + px + 22f, rect.y + py + 8f + 5f + 6f)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
    }

    @Test
    fun appendsReachRavenWithoutTheSeriesSentAgain() = runRavenTest {
        var sets = 0
        var appends = 0
        plotCalls = object : PlotCalls() {
            override fun setData(plot: Rid, series: Int, x: DoubleArray?, y: DoubleArray) {
                sets++
                super.setData(plot, series, x, y)
            }

            override fun appendData(plot: Rid, series: Int, x: DoubleArray?, y: DoubleArray) {
                appends++
                super.appendData(plot, series, x, y)
            }
        }
        val data = PlotSeriesData()
        setContent { Plot(Modifier.size(400.dp, 300.dp).testTag("plot")) { series("live", data, name = "Live") } }
        assertEquals(1, sets, "the empty series, once")
        data.appendAll(doubleArrayOf(1.0, 2.0, 3.0))
        waitForIdle()
        assertEquals(3, Rplot_get_point_count(plot(), 0))
        data.append(4.0)
        data.append(5.0)
        waitForIdle()
        assertEquals(5, Rplot_get_point_count(plot(), 0))
        assertEquals(5.0, lastY(plot()))
        assertEquals(1, sets, "never sent whole again")
        assertEquals(2, appends, "what was new, once a frame")
        data.clear()
        data.append(9.0)
        waitForIdle()
        assertEquals(1, Rplot_get_point_count(plot(), 0))
        assertEquals(2, sets, "a clear sends it whole")
    }

    @Test
    fun maxPointsKeepsARollingWindow() = runRavenTest {
        val data = PlotSeriesData(maxPoints = 4)
        setContent { Plot(Modifier.size(400.dp, 300.dp).testTag("plot")) { series("live", data) } }
        repeat(10) { data.append(it.toDouble()) }
        waitForIdle()
        assertEquals(4, data.size)
        assertEquals(4, Rplot_get_point_count(plot(), 0))
        assertEquals(9.0, lastY(plot()))
    }

    @Test
    fun aControlledSeriesFollowsTheAppAndAnUncontrolledOneItself() = runRavenTest {
        var shown by mutableStateOf(true)
        var accept = true
        val asked = mutableListOf<Pair<Any, Boolean>>()
        var controlled by mutableStateOf(true)
        setContent {
            Plot(
                Modifier.size(400.dp, 300.dp).testTag("plot"),
                xAxis = PlotAxis(range = 0.0..4.0), yAxis = PlotAxis(range = 0.0..4.0), legend = PlotLegend.TopLeft,
                onSeriesVisibleChange = { key, visible ->
                    asked += key to visible
                    if (accept) shown = visible
                },
            ) {
                series("a", doubleArrayOf(1.0, 2.0), name = "Alpha", visible = if (controlled) shown else null)
            }
        }
        clickFirstLegendEntry()
        assertEquals(listOf<Pair<Any, Boolean>>("a" to false), asked)
        assertEquals(false, shown)
        assertEquals(R_FALSE, Rplot_is_series_visible(plot(), 0))
        // Refused: the legend's toggle reverts.
        accept = false
        clickFirstLegendEntry()
        assertEquals("a" to true, asked.last())
        assertEquals(R_FALSE, Rplot_is_series_visible(plot(), 0), "the app kept it hidden")
        // The app's own change.
        shown = true
        waitForIdle()
        assertEquals(R_TRUE, Rplot_is_series_visible(plot(), 0))
        // Uncontrolled: Raven toggles it, and the app is told.
        controlled = false
        waitForIdle()
        clickFirstLegendEntry()
        assertEquals(R_FALSE, Rplot_is_series_visible(plot(), 0))
        assertEquals("a" to false, asked.last())
    }
}
