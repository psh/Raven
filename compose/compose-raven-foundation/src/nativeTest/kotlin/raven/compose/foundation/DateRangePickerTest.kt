package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import raven.cinterop.R_DATE_SELECTION_RANGE
import raven.cinterop.R_FALSE
import raven.cinterop.R_METRIC_ROW_HEIGHT
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rdate_picker_get_month_count
import raven.cinterop.Rdate_picker_get_preset_count
import raven.cinterop.Rdate_picker_get_selection
import raven.cinterop.Rdate_picker_get_selection_mode
import raven.cinterop.Rdate_picker_get_text
import raven.cinterop.Rtheme_get_metric
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.native.toRavenString
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** DateRangePicker over Raven's DatePicker in its range mode. */
class DateRangePickerTest {
    // The geometry of Raven's calendar (widgets/date_picker.c, as tests/test_date_range.c has it).
    private val cell = 32f
    private val pad = 8f
    private val weekdays = 22f
    private val gap = 20f
    private val presetsWidth = 136f

    private fun RavenTestScope.picker() = onNodeWithTag("range").fetchWidget()

    private fun selectionOf(picker: Rid): ClosedRange<LocalDate>? = memScoped {
        val v = List(6) { alloc<IntVar>() }
        if (Rdate_picker_get_selection(picker, v[0].ptr, v[1].ptr, v[2].ptr, v[3].ptr, v[4].ptr, v[5].ptr) != R_TRUE) return null
        LocalDate(v[0].value, v[1].value, v[2].value)..LocalDate(v[3].value, v[4].value, v[5].value)
    }

    private fun click(picker: Rid, x: Float, y: Float) {
        val window = Rwidget_get_window(picker)
        Rwindow_inject_mouse_move(window, x, y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
    }

    /** A click on [date] in the open calendar, in its [index]-th month; Monday starts the weeks. */
    private fun RavenTestScope.clickDay(date: LocalDate, index: Int = 0, presets: Boolean = false) {
        val picker = picker()
        val rect = widgetRect(picker)
        val header = Rtheme_get_metric(R_METRIC_ROW_HEIGHT) + 4f
        val first = LocalDate(date.year, date.month, 1)
        val at = (first.dayOfWeek.ordinal) + date.day - 1
        val left = floor(rect.x) + pad + (if (presets) presetsWidth else 0f) + (cell * 7f + gap) * index
        val top = floor(rect.y + rect.height + 2f) + pad + header + weekdays
        click(picker, left + cell * (at % 7) + cell / 2, top + cell * (at / 7) + cell / 2)
        waitForIdle()
    }

    private fun RavenTestScope.clickPreset(index: Int) {
        val picker = picker()
        val rect = widgetRect(picker)
        val row = Rtheme_get_metric(R_METRIC_ROW_HEIGHT) + 4f
        click(picker, floor(rect.x) + pad + 30f, floor(rect.y + rect.height + 2f) + pad + row * index + row / 2)
        waitForIdle()
    }

    @Test
    fun theSelectionIsTheAppsAndShownAsFirstToLast() = runRavenTest {
        var selection by mutableStateOf<ClosedRange<LocalDate>?>(LocalDate(2026, 3, 12)..LocalDate(2026, 3, 18))
        setContent { DateRangePicker(selection, { selection = it }, Modifier.testTag("range"), placeholder = "Your stay") }
        val picker = picker()
        assertEquals(R_DATE_SELECTION_RANGE, Rdate_picker_get_selection_mode(picker))
        assertEquals(LocalDate(2026, 3, 12)..LocalDate(2026, 3, 18), selectionOf(picker))
        assertEquals("2026-03-12 – 2026-03-18", Rdate_picker_get_text(picker).toRavenString())
        assertEquals(2, Rdate_picker_get_month_count(picker))

        selection = null
        waitForIdle()
        assertEquals(null, selectionOf(picker))
        assertEquals("", Rdate_picker_get_text(picker).toRavenString(), "no text: the placeholder is drawn in its place")
    }

    @Test
    fun twoClicksChooseARangeAndARefusalReverts() = runRavenTest {
        var selection by mutableStateOf<ClosedRange<LocalDate>?>(LocalDate(2026, 3, 2)..LocalDate(2026, 3, 3))
        var take by mutableStateOf(true)
        val reported = mutableListOf<ClosedRange<LocalDate>>()
        val state = DatePickerState()
        setContent {
            DateRangePicker(
                selection, { reported += it; if (take) selection = it }, Modifier.testTag("range"),
                firstDayOfWeek = DayOfWeek.MONDAY, state = state,
            )
        }
        state.open()
        waitForIdle()
        clickDay(LocalDate(2026, 3, 20))
        assertEquals(emptyList<ClosedRange<LocalDate>>(), reported, "not on the first click")
        clickDay(LocalDate(2026, 3, 12))
        assertEquals<List<ClosedRange<LocalDate>>>(listOf(LocalDate(2026, 3, 12)..LocalDate(2026, 3, 20)), reported, "the ends swapped")
        assertEquals(LocalDate(2026, 3, 12)..LocalDate(2026, 3, 20), selection)

        take = false
        state.open()
        waitForIdle()
        clickDay(LocalDate(2026, 3, 25))
        clickDay(LocalDate(2026, 4, 2), index = 1)
        assertEquals(LocalDate(2026, 3, 25)..LocalDate(2026, 4, 2), reported.last())
        assertEquals(LocalDate(2026, 3, 12)..LocalDate(2026, 3, 20), selectionOf(picker()), "refused, it reverts")
    }

    @Test
    fun limitsAndPresets() = runRavenTest {
        var selection by mutableStateOf<ClosedRange<LocalDate>?>(LocalDate(2026, 3, 2)..LocalDate(2026, 3, 3))
        val state = DatePickerState()
        val spring = DatePreset("Spring break", LocalDate(2026, 3, 30)..LocalDate(2026, 4, 5))
        setContent {
            DateRangePicker(
                selection, { selection = it }, Modifier.testTag("range"),
                firstDayOfWeek = DayOfWeek.MONDAY, minDays = 2, maxDays = 7, months = 1, presets = listOf(spring), state = state,
            )
        }
        val picker = picker()
        assertEquals(1, Rdate_picker_get_month_count(picker))
        assertEquals(1, Rdate_picker_get_preset_count(picker))
        state.open()
        waitForIdle()
        clickDay(LocalDate(2026, 3, 10), presets = true)
        clickDay(LocalDate(2026, 3, 17), presets = true)
        assertEquals(LocalDate(2026, 3, 2)..LocalDate(2026, 3, 3), selection, "8 days: refused by Raven")
        clickDay(LocalDate(2026, 3, 16), presets = true)
        assertEquals(LocalDate(2026, 3, 10)..LocalDate(2026, 3, 16), selection, "7 days")

        state.open()
        waitForIdle()
        clickPreset(0)
        assertEquals(spring.range, selection)
    }

    @Test
    fun whatRavenCantShowThrows() = runRavenTest {
        assertFailsWith<IllegalArgumentException> { setContent { DateRangePicker(null, {}, months = 4) } }
    }
}
