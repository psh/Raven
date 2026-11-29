@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.CFunction
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.Rid
import raven.cinterop.Rmap_view_set_marker_clicked_callback
import raven.cinterop.Rmap_view_set_view_changed_callback
import raven.cinterop.Rvector_map_set_marker_clicked_callback

// The maps' event kinds (the vector map's camera is VectorMapCameraChanged, in Binding.kt).

/** The user moved or zoomed the map, or a flight ended: its centre and zoom now. */
@InternalComposeRavenApi
public val MapViewChanged: Event<(latitude: Double, longitude: Double, zoom: Double) -> Unit> = Event { widget, userData ->
    Rmap_view_set_view_changed_callback(widget, onMapViewChanged, userData)
}

/** The user clicked a marker: Raven's id for it. */
@InternalComposeRavenApi
public val MapMarkerClicked: Event<(marker: Int) -> Unit> = Event { widget, userData ->
    Rmap_view_set_marker_clicked_callback(widget, onMapMarkerClicked, userData)
}

/** Raven's view callback, for a test that sends a move as Raven would. */
@InternalComposeRavenApi
public val onMapViewChanged: CPointer<CFunction<(Rid, Double, Double, Double, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, latitude: Double, longitude: Double, zoom: Double, userData: COpaquePointer? ->
        dispatchEvent(userData, MapViewChanged) { it(latitude, longitude, zoom) }
    }

/** Raven's marker callback, for a test that sends a click as Raven would. */
@InternalComposeRavenApi
public val onMapMarkerClicked: CPointer<CFunction<(Rid, Int, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, marker: Int, userData: COpaquePointer? ->
        dispatchEvent(userData, MapMarkerClicked) { it(marker) }
    }

/** The user clicked a marker of the vector map: Raven's id for it. */
@InternalComposeRavenApi
public val VectorMapMarkerClicked: Event<(marker: Int) -> Unit> = Event { widget, userData ->
    Rvector_map_set_marker_clicked_callback(widget, onVectorMapMarkerClicked, userData)
}

/** Raven's vector map marker callback, for a test that sends a click as Raven would. */
@InternalComposeRavenApi
public val onVectorMapMarkerClicked: CPointer<CFunction<(Rid, Int, COpaquePointer?) -> Unit>> =
    staticCFunction { _: Rid, marker: Int, userData: COpaquePointer? ->
        dispatchEvent(userData, VectorMapMarkerClicked) { it(marker) }
    }
