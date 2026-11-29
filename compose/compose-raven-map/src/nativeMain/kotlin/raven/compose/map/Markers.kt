package raven.compose.map

import raven.cinterop.Rid
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified

/** How a [MarkerMirror] talks to its widget: one map's marker calls, by Raven's id for each marker. */
internal interface MarkerTarget {
    /** Adds a marker; Raven's id for it, or a negative number if it couldn't. */
    fun add(widget: Rid, latitude: Double, longitude: Double, label: String): Int

    fun remove(widget: Rid, id: Int)

    fun move(widget: Rid, id: Int, latitude: Double, longitude: Double)

    fun label(widget: Rid, id: Int, label: String)

    fun color(widget: Rid, id: Int, color: Color)
}

/** The markers as Raven has them, by key: Raven's id for each and what it last showed. Both maps share it. */
internal class MarkerMirror(private val target: MarkerTarget) {
    private class Shown(val id: Int, var marker: MapMarker)

    private val shown = LinkedHashMap<Any, Shown>()

    fun key(id: Int): Any? = shown.values.firstOrNull { it.id == id }?.marker?.key

    fun sync(widget: Rid, markers: List<MapMarker>) {
        val keys = markers.map { it.key }
        require(keys.toSet().size == keys.size) { "two markers have the same key: keys must be unique" }
        shown.keys.filter { it !in keys }.forEach { target.remove(widget, shown.remove(it)!!.id) }
        for (marker in markers) {
            val before = shown[marker.key]
            // (a colour back to the accent: Raven has no way back, so the marker is made again)
            if (before != null && marker.color != before.marker.color && !marker.color.isSpecified) {
                target.remove(widget, before.id)
                shown.remove(marker.key)
            }
            val current = shown[marker.key]
            if (current == null) {
                val id = target.add(widget, marker.latitude, marker.longitude, marker.label)
                if (id < 0) continue
                if (marker.color.isSpecified) target.color(widget, id, marker.color)
                shown[marker.key] = Shown(id, marker)
                continue
            }
            val old = current.marker
            if (old.latitude != marker.latitude || old.longitude != marker.longitude) target.move(widget, current.id, marker.latitude, marker.longitude)
            if (old.label != marker.label) target.label(widget, current.id, marker.label)
            if (old.color != marker.color) target.color(widget, current.id, marker.color)
            current.marker = marker
        }
    }
}
