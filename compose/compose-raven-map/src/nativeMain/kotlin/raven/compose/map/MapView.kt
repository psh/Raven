package raven.compose.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_MAP_VIEW
import raven.cinterop.Rid
import raven.cinterop.Rmap_view_add_marker
import raven.cinterop.Rmap_view_animate_to
import raven.cinterop.Rmap_view_get_cache_usage
import raven.cinterop.Rmap_view_get_center
import raven.cinterop.Rmap_view_get_zoom
import raven.cinterop.Rmap_view_latlon_to_screen
import raven.cinterop.Rmap_view_remove_marker
import raven.cinterop.Rmap_view_screen_to_latlon
import raven.cinterop.Rmap_view_set_attribution
import raven.cinterop.Rmap_view_set_cache_size
import raven.cinterop.Rmap_view_set_center
import raven.cinterop.Rmap_view_set_marker_color
import raven.cinterop.Rmap_view_set_marker_label
import raven.cinterop.Rmap_view_set_marker_position
import raven.cinterop.Rmap_view_set_tile_callback
import raven.cinterop.Rmap_view_set_tile_cancel_callback
import raven.cinterop.Rmap_view_set_tile_data
import raven.cinterop.Rmap_view_set_tile_failed
import raven.cinterop.Rmap_view_set_tile_path
import raven.cinterop.Rmap_view_set_tile_size
import raven.cinterop.Rmap_view_set_zoom
import raven.cinterop.Rmap_view_set_zoom_range
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.MapMarkerClicked
import raven.compose.ui.MapViewChanged
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import kotlin.coroutines.resume
import kotlin.math.abs

/** A place on a map, in degrees. */
@Immutable
public data class LatLon(val latitude: Double, val longitude: Double)

/**
 * A pin on a [MapView] at [latitude] and [longitude], with a [label] written beside it, in [color]
 * (unspecified: the theme's accent). Markers are told apart by [key]: a changed list moves,
 * relabels, recolours, adds or removes them by it, and [MapView]'s `onMarkerClick` is given it.
 */
@Immutable
public data class MapMarker(
    val key: Any,
    val latitude: Double,
    val longitude: Double,
    val label: String = "",
    val color: Color = Color.Unspecified,
)

/**
 * Where a [MapView] looks: its centre in degrees and its zoom (0: the whole world in one tile; each
 * step doubles the scale). The app moves the map by writing them; the user's drags, wheel and
 * pinches write them too, as do the flights of [animateTo]. [latLonToScreen], [screenToLatLon] and
 * [cacheUsage] read the map shown.
 */
@Stable
public class MapViewState(latitude: Double, longitude: Double, zoom: Double) {
    public var latitude: Double by mutableDoubleStateOf(latitude)
    public var longitude: Double by mutableDoubleStateOf(longitude)
    public var zoom: Double by mutableDoubleStateOf(zoom)

    internal var widget: Rid = R_INVALID_ID
    private val flights = ArrayList<CancellableContinuation<Unit>>()

    private fun view(): Rid? = widget.takeIf { it != R_INVALID_ID && Rwidget_is_valid(it) == R_TRUE }

    /**
     * Glides to [latitude], [longitude] and [zoom] (at once when animations are off), and returns
     * when the flight ends, or when the user takes the map elsewhere first. Before the map is shown,
     * it jumps there.
     */
    public suspend fun animateTo(latitude: Double, longitude: Double, zoom: Double = this.zoom) {
        val view = view()
        if (view == null) {
            this.latitude = latitude
            this.longitude = longitude
            this.zoom = zoom
            return
        }
        suspendCancellableCoroutine { continuation ->
            flights += continuation
            continuation.invokeOnCancellation { flights.remove(continuation) }
            Rmap_view_animate_to(view, latitude, longitude, zoom)
        }
    }

    /** Where a place is in the map, in its own logical units from its top left corner; null before it is shown. */
    @OptIn(ExperimentalForeignApi::class)
    public fun latLonToScreen(latitude: Double, longitude: Double): Offset? {
        val view = view() ?: return null
        return memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            Rmap_view_latlon_to_screen(view, latitude, longitude, x.ptr, y.ptr)
            Offset(x.value, y.value)
        }
    }

    /** The place at a point of the map, in its own logical units; null before it is shown. */
    @OptIn(ExperimentalForeignApi::class)
    public fun screenToLatLon(point: Offset): LatLon? {
        val view = view() ?: return null
        return memScoped {
            val lat = alloc<DoubleVar>()
            val lon = alloc<DoubleVar>()
            Rmap_view_screen_to_latlon(view, point.x, point.y, lat.ptr, lon.ptr)
            LatLon(lat.value, lon.value)
        }
    }

    /** The memory the decoded tiles take now, in bytes; 0 before the map is shown. */
    public fun cacheUsage(): Long = view()?.let { Rmap_view_get_cache_usage(it).toLong() } ?: 0L

    /** Raven moved the view (the user, or a flight that ended): the state follows, and the flights waiting return. */
    internal fun viewChanged(latitude: Double, longitude: Double, zoom: Double) {
        this.latitude = latitude
        this.longitude = longitude
        this.zoom = zoom
        val landed = flights.toList()
        flights.clear()
        landed.forEach { it.resume(Unit) }
    }
}

/** A [MapViewState] remembered, opening at [latitude], [longitude] and [zoom]. */
@Composable
public fun rememberMapViewState(latitude: Double = 0.0, longitude: Double = 0.0, zoom: Double = 2.0): MapViewState =
    remember { MapViewState(latitude, longitude, zoom) }

private val MapWidget = WidgetDescriptor("MapView", R_WIDGET_MAP_VIEW, events = listOf(MapViewChanged, MapMarkerClicked))

private val Attribution = Property<String?> { widget, text -> Rmap_view_set_attribution(widget, text) }
private val ZoomRange = Property<ClosedFloatingPointRange<Double>> { widget, range -> Rmap_view_set_zoom_range(widget, range.start, range.endInclusive) }
private val TileSize = Property<Int> { widget, size -> Rmap_view_set_tile_size(widget, size) }
private val CacheSize = Property<Long> { widget, bytes -> Rmap_view_set_cache_size(widget, bytes.convert()) }

/** Moves the widget to where the state says, unless it is there already (the user's own move, read back). */
@OptIn(ExperimentalForeignApi::class)
private fun moveWidget(widget: Rid, latitude: Double, longitude: Double, zoom: Double) {
    memScoped {
        val lat = alloc<DoubleVar>()
        val lon = alloc<DoubleVar>()
        Rmap_view_get_center(widget, lat.ptr, lon.ptr)
        if (abs(lat.value - latitude) > 1e-9 || abs(lon.value - longitude) > 1e-9) Rmap_view_set_center(widget, latitude, longitude)
    }
    if (abs(Rmap_view_get_zoom(widget) - zoom) > 1e-9) Rmap_view_set_zoom(widget, zoom)
}

/** The raster map's tile calls, for the shared [TileLoader]: an image file's bytes, or none. */
@OptIn(ExperimentalForeignApi::class)
private object RasterTiles : TileTarget {
    override fun connect(widget: Rid, source: TileSource, userData: COpaquePointer?) {
        Rmap_view_set_tile_callback(widget, if (userData == null) null else onTileRequest, userData)
        Rmap_view_set_tile_cancel_callback(widget, if (userData == null) null else onTileCancel, userData)
    }

    override fun accepts(source: TileSource, z: Int): Boolean = z in source.minZoom..source.maxZoom

    override fun loaded(widget: Rid, z: Int, x: Int, y: Int, bytes: ByteArray?) {
        if (bytes == null || bytes.isEmpty()) {
            Rmap_view_set_tile_failed(widget, z, x, y)
        } else {
            bytes.usePinned { Rmap_view_set_tile_data(widget, z, x, y, it.addressOf(0), bytes.size.convert()) }
        }
    }

    override fun failed(widget: Rid, z: Int, x: Int, y: Int) = Rmap_view_set_tile_failed(widget, z, x, y)
}

/** The markers as Raven has them, by key: Raven's id for each and what it last showed. */
private class MarkerMirror {
    private class Shown(val id: Int, var marker: MapMarker)

    private val shown = LinkedHashMap<Any, Shown>()

    fun key(id: Int): Any? = shown.values.firstOrNull { it.id == id }?.marker?.key

    fun sync(widget: Rid, markers: List<MapMarker>) {
        val keys = markers.map { it.key }
        require(keys.toSet().size == keys.size) { "two markers have the same key: keys must be unique" }
        shown.keys.filter { it !in keys }.forEach { Rmap_view_remove_marker(widget, shown.remove(it)!!.id) }
        for (marker in markers) {
            val before = shown[marker.key]
            // (a colour back to the accent: Raven has no way back, so the marker is made again)
            if (before != null && marker.color != before.marker.color && !marker.color.isSpecified) {
                Rmap_view_remove_marker(widget, before.id)
                shown.remove(marker.key)
            }
            val current = shown[marker.key]
            if (current == null) {
                val id = Rmap_view_add_marker(widget, marker.latitude, marker.longitude, marker.label)
                if (id < 0) continue
                if (marker.color.isSpecified) color(widget, id, marker.color)
                shown[marker.key] = Shown(id, marker)
                continue
            }
            val old = current.marker
            if (old.latitude != marker.latitude || old.longitude != marker.longitude) Rmap_view_set_marker_position(widget, current.id, marker.latitude, marker.longitude)
            if (old.label != marker.label) Rmap_view_set_marker_label(widget, current.id, marker.label)
            if (old.color != marker.color) color(widget, current.id, marker.color)
            current.marker = marker
        }
    }

    private fun color(widget: Rid, id: Int, color: Color) = Rmap_view_set_marker_color(widget, id, color.red, color.green, color.blue, color.alpha)
}

/**
 * A map of slippy-map tiles (the Web Mercator z/x/y of OpenStreetMap and most tile servers) over
 * Raven's MapView: [tiles] gives each tile Raven asks for as a PNG or JPEG file's bytes, or has
 * Raven read them from files ([TileSource.files]); Raven fetches nothing from the network itself.
 * It looks where [state] says; the user drags it (it glides on when flung), zooms with the wheel, a
 * pinch or a double click, within [zoomRange], and [state] follows. [markers] are pins, keyed;
 * [onMarkerClick] is given the key of the one clicked. [attribution] is written in the corner, as
 * tile licences ask; [tileSize] is a tile's logical size at a whole zoom; [cacheSize] is the memory
 * decoded tiles may take, in bytes. Tiles outside the source's zooms are none.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
public fun MapView(
    tiles: TileSource,
    modifier: Modifier = Modifier,
    state: MapViewState = rememberMapViewState(),
    markers: List<MapMarker> = emptyList(),
    onMarkerClick: (key: Any) -> Unit = {},
    attribution: String? = null,
    zoomRange: ClosedFloatingPointRange<Double> = 0.0..19.0,
    tileSize: Int = 256,
    cacheSize: Long = 64L shl 20,
) {
    val scope = rememberCoroutineScope()
    val loader = remember { TileLoader(scope, RasterTiles) }
    val mirror = remember { MarkerMirror() }
    DisposableEffect(loader) { onDispose { loader.dispose() } }
    val latitude = state.latitude
    val longitude = state.longitude
    val zoom = state.zoom
    RavenWidget(MapWidget, modifier, {
        set(state) { state.widget = widget }
        // The range and the size before the camera, which Raven holds within them.
        bind(zoomRange, ZoomRange)
        bind(tileSize, TileSize)
        bind(cacheSize, CacheSize)
        set(tiles) { source ->
            if (source is FileTiles) {
                loader.dispose()
                Rmap_view_set_tile_path(widget, source.pathTemplate)
            } else {
                Rmap_view_set_tile_path(widget, null)
                loader.attach(widget, source)
            }
        }
        bind(attribution, Attribution)
        set(markers) { mirror.sync(widget, it) }
        set(Triple(latitude, longitude, zoom)) { moveWidget(widget, it.first, it.second, it.third) }
        bind({ lat: Double, lon: Double, z: Double -> state.viewChanged(lat, lon, z) }, MapViewChanged)
        bind({ id: Int -> mirror.key(id)?.let(onMarkerClick) ?: Unit }, MapMarkerClicked)
    })
}
