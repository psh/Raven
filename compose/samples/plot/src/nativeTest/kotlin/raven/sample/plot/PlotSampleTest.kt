@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.plot

import raven.cinterop.Rplot_is_series_visible
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_FALSE
import raven.cinterop.R_PLOT_SCALE_LINEAR
import raven.cinterop.R_PLOT_SCALE_LOG
import raven.cinterop.R_PLOT_SCALE_SYMLOG
import raven.cinterop.R_PLOT_X
import raven.cinterop.R_PLOT_Y
import raven.cinterop.R_PLOT_Y2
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
import raven.cinterop.Rplot_is_axis_auto_fit
import raven.cinterop.Rplot_set_axis_range
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.native.toRavenString
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The plot sample, headless: each of its four plots, and the bar above them. */
class PlotSampleTest {
    private fun RavenTestScope.plot(tag: String): Rid = onNodeWithTag(tag).fetchWidget()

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
    fun theReadingsHaveTwoSeriesAScatterAndALimit() = runRavenTest {
        setContent { PlotSample(paused = true) }
        val plot = plot("readings")
        assertEquals("Readings", Rplot_get_title(plot).toRavenString())
        assertEquals(listOf("Sensor A", "Sensor B", "Spot checks"), names(plot))
        assertEquals(12, Rplot_get_point_count(plot, 0))
        assertEquals(12.0 to 12.8, point(plot, 0, 11))
        assertEquals(6, Rplot_get_point_count(plot, 2))
        assertEquals(1, Rplot_get_drag_line_count(plot))
        assertEquals(25.0, Rplot_get_drag_line_value(plot, 0))
        assertEquals("week", Rplot_get_axis_label(plot, R_PLOT_X).toRavenString())
    }

    @Test
    fun theStreamKeepsTheLast600PointsAndPauses() = runRavenTest {
        setContent { PlotSample(paused = true) }
        val plot = plot("stream")
        assertEquals(listOf("wave", "slow", "temperature"), names(plot))
        assertEquals(0, Rplot_get_point_count(plot, 0), "paused from the start: nothing yet")
        assertEquals("temperature", Rplot_get_axis_label(plot, R_PLOT_Y2).toRavenString())

        // The stream asks for every frame: with the clock held, waiting for idle doesn't run it,
        // and only advanceTimeBy moves it on.
        mainClock.autoAdvance = false
        onNodeWithText("Pause").assertDoesNotExist()
        onNodeWithTag("pause").performClick()
        onNodeWithText("Pause").assertExists()
        mainClock.advanceTimeBy(1000)
        val second = Rplot_get_point_count(plot, 0)
        assertTrue(second in 55..61, "about 60 points a second: $second")
        mainClock.advanceTimeBy(11_000)
        repeat(3) { assertEquals(StreamPoints, Rplot_get_point_count(plot, it), "the last 600 kept") }
        val (first, _) = point(plot, 0, 0)
        val (last, _) = point(plot, 0, StreamPoints - 1)
        assertTrue(abs(last - first - (StreamPoints - 1) / 60.0) < 1e-6, "ten seconds, oldest first: $first to $last")
        val (_, temperature) = point(plot, 2, 0)
        assertTrue(temperature in 18.0..24.0, "around 21 degrees, on the axis on the right: $temperature")
        assertTrue(range(plot, R_PLOT_Y2).start > 15.0, "Y2 fits the temperature alone: ${range(plot, R_PLOT_Y2)}")

        onNodeWithTag("pause").performClick()
        onNodeWithText("Resume").assertExists()
        val held = point(plot, 0, StreamPoints - 1)
        mainClock.advanceTimeBy(500)
        assertEquals(held, point(plot, 0, StreamPoints - 1), "paused: no new points")
    }

    @Test
    fun theBodePlotIsLogarithmicWithFixedRangesAndACutoff() = runRavenTest {
        setContent { PlotSample(paused = true) }
        val plot = plot("bode")
        assertEquals(listOf("RC gain", "2nd order gain", "RC phase", "2nd order phase"), names(plot))
        assertEquals(R_PLOT_SCALE_LOG, Rplot_get_axis_scale(plot, R_PLOT_X))
        assertEquals(GainRange, range(plot, R_PLOT_Y))
        assertEquals(PhaseRange, range(plot, R_PLOT_Y2))
        assertEquals(BodePoints, Rplot_get_point_count(plot, 0))
        assertEquals(2, Rplot_get_drag_line_count(plot))
        assertEquals(1000.0, Rplot_get_drag_line_value(plot, 0))
        assertEquals(-3.0, Rplot_get_drag_line_value(plot, 1))
        // About the cutoff, a first order filter is 3 dB down.
        val response = firstOrder(1000.0)
        val atCutoff = Frequencies.indexOfFirst { it >= 1000.0 }
        assertEquals(Frequencies[atCutoff] to response.gain[atCutoff], point(plot, 0, atCutoff))
        assertTrue(abs(response.gain[atCutoff] + 3.0) < 0.2, "${response.gain[atCutoff]} dB")

        // Fit all: the locked dB and phase ranges stay as they are.
        Rplot_set_axis_range(plot, R_PLOT_X, 10.0, 20.0)
        onNodeWithTag("fit").performClick()
        waitForIdle()
        assertEquals(R_TRUE, Rplot_is_axis_auto_fit(plot, R_PLOT_X))
        assertEquals(GainRange, range(plot, R_PLOT_Y))
        assertEquals(PhaseRange, range(plot, R_PLOT_Y2))
        assertEquals(R_FALSE, Rplot_is_axis_auto_fit(plot, R_PLOT_Y))
    }

    @Test
    fun aMillionPointsOnASymmetricLogarithmTheirViewReadBack() = runRavenTest {
        setContent { PlotSample(paused = true) }
        val plot = plot("large")
        assertEquals(listOf("random walk", "mean of 10000"), names(plot))
        assertEquals(LargePoints, Rplot_get_point_count(plot, 0))
        assertEquals(LargePoints / 10_000, Rplot_get_point_count(plot, 1))
        assertEquals(R_PLOT_SCALE_SYMLOG, Rplot_get_axis_scale(plot, R_PLOT_Y))

        fun label(x0: Double, x1: Double, y0: Double, y1: Double) =
            "$LargePoints points  -  X from ${x0.fixed(0)} to ${x1.fixed(0)}, Y from ${y0.fixed(1)} to ${y1.fixed(1)}"
        Rplot_set_axis_range(plot, R_PLOT_X, 1000.0, 2000.0)
        Rplot_set_axis_range(plot, R_PLOT_Y, -12.5, 40.25)
        // Moved from outside, as the user would: read back as the next frame settles.
        frame()
        waitForIdle()
        onNodeWithText(label(1000.0, 2000.0, -12.5, 40.25)).assertExists()

        onNodeWithTag("symlog").performClick()
        // A click waits for idle before it, not after: wait again before reading Raven directly.
        waitForIdle()
        assertEquals(R_PLOT_SCALE_LINEAR, Rplot_get_axis_scale(plot, R_PLOT_Y))
        onNodeWithTag("fit").performClick()
        waitForIdle()
        val x = range(plot, R_PLOT_X)
        val y = range(plot, R_PLOT_Y)
        assertTrue(x.start <= 0.0 && x.endInclusive >= LargePoints - 1.0, "fitted to the walk: $x")
        onNodeWithText(label(x.start, x.endInclusive, y.start, y.endInclusive)).assertExists()
    }

    @Test
    fun theCrosshairSwitchKeepsThePlotsAndNumbersArePrintedAsPrintfWould() = runRavenTest {
        setContent { PlotSample(paused = true) }
        onNodeWithTag("crosshair").performClick()
        // Raven has no getter for the crosshair: the four plots are still there, drawn with it.
        listOf("readings", "stream", "bode", "large").forEach { plot(it) }
        assertEquals("-12.5", (-12.46).fixed(1))
        assertEquals("0", (-0.4).fixed(0))
        assertEquals("1000", 999.5.fixed(0))
        assertEquals("3.05", 3.049.fixed(2))
    }

    @Test
    fun aBoxPerSeriesShowsAndHidesItWithTheLegend() = runRavenTest {
        setContent { PlotSample(paused = true) }
        val plot = plot("stream")
        assertEquals(R_TRUE, Rplot_is_series_visible(plot, 1))
        onNodeWithTag("show.slow").performClick()
        waitForIdle()
        assertEquals(R_FALSE, Rplot_is_series_visible(plot, 1))
        onNodeWithTag("show.slow").performClick()
        waitForIdle()
        assertEquals(R_TRUE, Rplot_is_series_visible(plot, 1))
    }
}
