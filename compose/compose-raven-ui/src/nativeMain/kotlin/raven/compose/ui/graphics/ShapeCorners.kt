@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.ui.graphics

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_direction
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenHost

/**
 * Gives [widget] the corners of [shape] through [set] (four radii, top-left, top-right,
 * bottom-right, bottom-left), its start corners on the right under right-to-left, as Compose's.
 * They are given now and, for a corner that is a percentage under half or a shape whose start and
 * end differ, again whenever the widget's size or direction changes, read once a frame (spec
 * section 6, Drawing and colour). A later call for the same widget replaces it, so a widget whose
 * corners go to two places (a `Surface`'s fill and its clip) sets both in one [set].
 */
@InternalComposeRavenApi
public fun applyShapeCorners(widget: Rid, shape: Shape, set: (FloatArray) -> Unit) {
    val corners = SizedCorners(widget, shape, set)
    corners.apply()
    val host = RavenHost.running ?: return
    if (shape.followsSize || corners.sided) host.sizedCorners[widget] = corners else host.sizedCorners.remove(widget)
}

/** A widget's corners that follow its size and direction. */
internal class SizedCorners(private val widget: Rid, private val shape: Shape, private val set: (FloatArray) -> Unit) {
    private var width = -1f
    private var height = -1f
    private var rtl = false

    /** Whether the start corners differ from the end ones, so the direction moves them. */
    var sided = false
        private set

    /** Gives the corners for the widget's size; false once the widget is gone. */
    fun apply(): Boolean {
        if (Rwidget_is_valid(widget) != R_TRUE) return false
        val (w, h) = memScoped {
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            Rwidget_get_rect(widget, null, null, w.ptr, h.ptr)
            w.value to h.value
        }
        val rtl = Rwidget_get_direction(widget) == R_DIRECTION_RTL
        if (w != width || h != height || rtl != this.rtl) {
            width = w
            height = h
            this.rtl = rtl
            val radii = shape.radiiAt(w, h)
            sided = radii[0] != radii[1] || radii[2] != radii[3]
            set(if (rtl) mirrored(radii) else radii)
        }
        return true
    }
}

/** Start and end swapped: top-start, top-end, bottom-end, bottom-start become right to left. */
internal fun mirrored(radii: FloatArray): FloatArray = floatArrayOf(radii[1], radii[0], radii[3], radii[2])
