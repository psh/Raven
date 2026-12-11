@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.ui.graphics

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenHost

/**
 * Gives [widget] the corners of [shape] through [set] (four radii, left to right), now and, for a
 * corner that is a percentage under half, again whenever the widget's size changes, read once a
 * frame (spec section 6, Drawing and colour). A later call for the same widget replaces it.
 */
@InternalComposeRavenApi
public fun applyShapeCorners(widget: Rid, shape: Shape, set: (FloatArray) -> Unit) {
    val corners = SizedCorners(widget, shape, set)
    corners.apply()
    val host = RavenHost.running ?: return
    if (shape.followsSize) host.sizedCorners[widget] = corners else host.sizedCorners.remove(widget)
}

/** A widget's corners that follow its size. */
internal class SizedCorners(private val widget: Rid, private val shape: Shape, private val set: (FloatArray) -> Unit) {
    private var width = -1f
    private var height = -1f

    /** Gives the corners for the widget's size; false once the widget is gone. */
    fun apply(): Boolean {
        if (Rwidget_is_valid(widget) != R_TRUE) return false
        val (w, h) = memScoped {
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            Rwidget_get_rect(widget, null, null, w.ptr, h.ptr)
            w.value to h.value
        }
        if (w != width || h != height) {
            width = w
            height = h
            set(shape.radiiAt(w, h))
        }
        return true
    }
}
