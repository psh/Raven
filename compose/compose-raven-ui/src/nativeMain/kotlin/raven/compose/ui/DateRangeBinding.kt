@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.value
import raven.cinterop.R_TRUE
import raven.cinterop.Rdate_picker_clear_selection
import raven.cinterop.Rdate_picker_get_selection
import raven.cinterop.Rdate_picker_set_selection
import raven.cinterop.Rdate_picker_set_selection_callback
import raven.cinterop.Rid

// A date picker in its range mode: the range is a pair of dates packed as DatePickerDate's are,
// `year * 10000 + month * 100 + day`, the first and the last day, both included.

/** A range date picker's selection, its first and last days packed; null for none. */
@InternalComposeRavenApi
public val DateRangeSelection: ControlledValue<Pair<Int, Int>?> = ControlledValue(
    read = { widget ->
        memScoped {
            val y0 = alloc<IntVar>()
            val m0 = alloc<IntVar>()
            val d0 = alloc<IntVar>()
            val y1 = alloc<IntVar>()
            val m1 = alloc<IntVar>()
            val d1 = alloc<IntVar>()
            if (Rdate_picker_get_selection(widget, y0.ptr, m0.ptr, d0.ptr, y1.ptr, m1.ptr, d1.ptr) == R_TRUE) {
                (y0.value * 10000 + m0.value * 100 + d0.value) to (y1.value * 10000 + m1.value * 100 + d1.value)
            } else {
                null
            }
        }
    },
    write = { widget, range ->
        if (range == null) {
            Rdate_picker_clear_selection(widget)
        } else {
            val (start, end) = range
            Rdate_picker_set_selection(widget, start / 10000, start / 100 % 100, start % 100, end / 10000, end / 100 % 100, end % 100)
        }
    },
)

/** A range the user chose, in the calendar or with a preset, packed as [DateRangeSelection] is. */
@InternalComposeRavenApi
public val DateRangeChanged: Event<(Pair<Int, Int>) -> Unit> = Event(marks = DateRangeSelection) { widget, userData ->
    Rdate_picker_set_selection_callback(widget, onDateRangeChanged, userData)
}

private val onDateRangeChanged = staticCFunction {
        _: Rid, y0: Int, m0: Int, d0: Int, y1: Int, m1: Int, d1: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, DateRangeChanged) { it((y0 * 10000 + m0 * 100 + d0) to (y1 * 10000 + m1 * 100 + d1)) }
}
