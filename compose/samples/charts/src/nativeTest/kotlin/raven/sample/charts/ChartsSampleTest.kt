@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.charts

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
import raven.cinterop.Rchart_get_hovered
import raven.cinterop.Rchart_get_kind
import raven.cinterop.Rchart_get_row_count
import raven.cinterop.Rchart_get_row_label
import raven.cinterop.Rchart_get_selected
import raven.cinterop.Rchart_get_slice_count
import raven.cinterop.Rchart_get_slice_label
import raven.cinterop.Rchart_get_slice_value
import raven.cinterop.Rchart_get_title
import raven.cinterop.Rchart_get_value
import raven.cinterop.Rchart_get_value_at
import raven.cinterop.Rchart_get_value_count
import raven.cinterop.Rid
import raven.cinterop.Rtheme_is_dark
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The charts sample, headless: each chart of the dashboard, and the bar above them. */
class ChartsSampleTest {
    private fun RavenTestScope.chart(tag: String): Rid = onNodeWithTag(tag).fetchWidget()

    private fun values(spark: Rid) = List(Rchart_get_value_count(spark)) { Rchart_get_value_at(spark, it) }

    private fun slices(pie: Rid) = List(Rchart_get_slice_count(pie)) { Rchart_get_slice_label(pie, it).toRavenString() to Rchart_get_slice_value(pie, it) }

    /** The window as the app opens it, 1280 by 880, the timer off. */
    private fun RavenTestScope.show() = setApplicationContent { ChartsApp({}, live = false) }

    private val sparks = listOf("spark.revenue", "spark.users", "spark.orders", "spark.latency")

    @Test
    fun theTilesHaveThirtyDaysOfSparkline() = runRavenTest {
        show()
        for (tag in sparks) {
            val spark = chart(tag)
            assertEquals(R_CHART_SPARKLINE, Rchart_get_kind(spark))
            assertEquals(SparkDays, Rchart_get_value_count(spark), tag)
        }
        assertEquals(48.2f, Rchart_get_value_at(chart("spark.revenue"), SparkDays - 1))
        assertEquals(182f, Rchart_get_value_at(chart("spark.latency"), SparkDays - 1))
        onNodeWithText("\$48.2k").assertExists()
        onNodeWithText("-2.3%").assertExists()
    }

    @Test
    fun liveDataPushesAValueAndNudgesTheGaugesEverySecond() = runRavenTest {
        show()
        val cpu = chart("cpu")
        val memory = chart("memory")
        assertEquals(R_CHART_GAUGE, Rchart_get_kind(cpu))
        assertEquals(3, Rchart_get_band_count(cpu))
        assertEquals(3, Rchart_get_band_count(memory))
        assertEquals(64.0, Rchart_get_value(cpu))
        assertEquals(27.5, Rchart_get_value(memory))
        val before = sparks.map { values(chart(it)) }

        // The timer asks for every frame: with the clock held, only advanceTimeBy moves it on.
        mainClock.autoAdvance = false
        onNodeWithTag("live").performClick()
        // (a little over three seconds: the first frame only starts the clock)
        mainClock.advanceTimeBy(3_100)
        sparks.forEachIndexed { i, tag ->
            val now = values(chart(tag))
            assertEquals(SparkDays, now.size, "$tag: the oldest go")
            assertEquals(before[i].drop(3), now.take(SparkDays - 3), "$tag: three values pushed, the rest moved along")
        }
        assertNotEquals(64.0, Rchart_get_value(cpu))
        assertTrue(Rchart_get_value(cpu) in 0.0..100.0)
        assertTrue(Rchart_get_value(memory) in 8.0..32.0)

        onNodeWithTag("live").performClick()
        val held = values(chart("spark.users"))
        mainClock.advanceTimeBy(2_000)
        assertEquals(held, values(chart("spark.users")), "not live: nothing pushed")
    }

    @Test
    fun theSharesAndTheHeatmapAreShuffledInPlace() = runRavenTest {
        show()
        val traffic = chart("traffic")
        val browsers = chart("browsers")
        val activity = chart("activity")
        assertEquals(R_CHART_PIE, Rchart_get_kind(traffic))
        assertEquals(R_CHART_DONUT, Rchart_get_kind(browsers))
        assertEquals("Visits by source", Rchart_get_title(traffic).toRavenString())
        assertEquals(0, Rchart_get_selected(browsers), "Chrome selected, as the XML has it")
        assertEquals(-1, Rchart_get_selected(traffic))
        assertEquals(R_CHART_HEATMAP, Rchart_get_kind(activity))
        assertEquals(7, Rchart_get_row_count(activity))
        assertEquals(24, Rchart_get_column_count(activity))
        assertEquals("Sun", Rchart_get_row_label(activity, 6).toRavenString())
        assertEquals("23h", Rchart_get_column_label(activity, 23).toRavenString())

        val shares = slices(traffic)
        val cells = List(7 * 24) { Rchart_get_cell(activity, it / 24, it % 24) }
        onNodeWithTag("shuffle").performClick()
        waitForIdle()
        val shuffled = slices(traffic)
        assertEquals(shares.map { it.first }, shuffled.map { it.first }, "the same slices")
        assertNotEquals(shares, shuffled)
        shuffled.forEach { (_, value) -> assertEquals(kotlin.math.floor(value), value) }
        assertEquals(0, Rchart_get_selected(browsers), "the selection kept")
        assertEquals(7, Rchart_get_row_count(activity))
        assertNotEquals(cells, List(7 * 24) { Rchart_get_cell(activity, it / 24, it % 24) })
    }

    @Test
    fun aClickOnACellWritesItUnderTheTitle() = runRavenTest {
        show()
        val activity = chart("activity")
        assertEquals(ActivityTitle, Rchart_get_title(activity).toRavenString())
        val rect = widgetRect(activity)
        val window = Rwidget_get_window(activity)
        Rwindow_inject_mouse_move(window, rect.x + rect.width * 0.55f, rect.y + rect.height * 0.5f)
        frame()
        val hovered = Rchart_get_hovered(activity)
        assertTrue(hovered >= 0, "the pointer is over a cell")
        val row = hovered / 24
        val column = hovered % 24
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertEquals(cellTitle(row, column, Rchart_get_cell(activity, row, column).toDouble()), Rchart_get_title(activity).toRavenString())
    }

    @Test
    fun theDarkSwitchTurnsTheApplicationLight() = runRavenTest {
        setApplicationContent { ChartsApp({}) }
        assertEquals(R_TRUE, Rtheme_is_dark())
        onNodeWithTag("live").performClick()
        onNodeWithTag("dark").performClick()
        waitForIdle()
        assertEquals(R_FALSE, Rtheme_is_dark())
        assertEquals("Orders by weekday and hour  -  Mon 07h: 12", cellTitle(0, 7, 12.0))
    }
}
