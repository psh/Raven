@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.Rid
import raven.cinterop.Rplot_get_drag_line_count
import raven.cinterop.Rplot_get_drag_line_value
import raven.cinterop.Rplot_set_drag_line_callback
import raven.cinterop.Rplot_set_drag_line_value
import raven.cinterop.Rplot_set_view_changed_callback

// The plot's controlled value and event kinds.

/** A plot's drag lines' values, in Raven's order. Raven calls no callback when they are written. */
@InternalComposeRavenApi
public val PlotDragLineValues: ControlledValue<List<Double>> = ControlledValue(
    read = { plot -> List(Rplot_get_drag_line_count(plot)) { Rplot_get_drag_line_value(plot, it) } },
    write = { plot, values ->
        values.forEachIndexed { line, value ->
            if (line < Rplot_get_drag_line_count(plot) && Rplot_get_drag_line_value(plot, line) != value) Rplot_set_drag_line_value(plot, line, value)
        }
    },
)

/** The user dragged a drag line: its index, and the value it is at now. */
@InternalComposeRavenApi
public val PlotDragLineMoved: Event<(line: Int, value: Double) -> Unit> = Event(marks = PlotDragLineValues) { widget, userData ->
    Rplot_set_drag_line_callback(widget, onPlotDragLineMoved, userData)
}

/** The user moved, zoomed or fitted the view. */
@InternalComposeRavenApi
public val PlotViewChanged: Event<() -> Unit> = Event { widget, userData ->
    Rplot_set_view_changed_callback(widget, onPlotViewChanged, userData)
}

private val onPlotDragLineMoved = staticCFunction { _: Rid, line: Int, value: Double, userData: COpaquePointer? ->
    dispatchEvent(userData, PlotDragLineMoved) { it(line, value) }
}

private val onPlotViewChanged = staticCFunction { _: Rid, userData: COpaquePointer? ->
    dispatchEvent(userData, PlotViewChanged) { it() }
}
