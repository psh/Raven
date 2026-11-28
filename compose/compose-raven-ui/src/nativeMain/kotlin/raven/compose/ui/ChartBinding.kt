@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.Rchart_get_selected
import raven.cinterop.Rchart_set_cell_clicked_callback
import raven.cinterop.Rchart_set_selected
import raven.cinterop.Rchart_set_slice_clicked_callback
import raven.cinterop.Rid

// The chart's controlled value and event kinds.

/** A pie's selected slice, null for none. Raven calls no callback when it is written. */
@InternalComposeRavenApi
public val ChartSelection: ControlledValue<Int?> = ControlledValue(
    read = { chart -> Rchart_get_selected(chart).takeIf { it >= 0 } },
    write = { chart, slice -> Rchart_set_selected(chart, slice ?: -1) },
)

/** The user clicked a slice: its index, and whether it is now the selected one (a second click unselects it). */
@InternalComposeRavenApi
public val ChartSliceClicked: Event<(slice: Int, selected: Boolean) -> Unit> = Event(marks = ChartSelection) { widget, userData ->
    Rchart_set_slice_clicked_callback(widget, onChartSliceClicked, userData)
}

/** The user clicked a cell of a heatmap: its row, its column and its value. */
@InternalComposeRavenApi
public val ChartCellClicked: Event<(row: Int, column: Int, value: Float) -> Unit> = Event { widget, userData ->
    Rchart_set_cell_clicked_callback(widget, onChartCellClicked, userData)
}

private val onChartSliceClicked = staticCFunction { _: Rid, slice: Int, selected: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, ChartSliceClicked) { it(slice, selected != 0) }
}

private val onChartCellClicked = staticCFunction { _: Rid, row: Int, column: Int, value: Float, userData: COpaquePointer? ->
    dispatchEvent(userData, ChartCellClicked) { it(row, column, value) }
}
