package raven.compose.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import kotlinx.cinterop.ULongVar
import kotlinx.cinterop.readBytes
import raven.cinterop.RVectorMapStats
import raven.cinterop.Rfile_read
import raven.cinterop.Rmemory_free
import raven.compose.ui.res.resolveResourcePath
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_VECTOR_MAP
import raven.cinterop.Rid
import raven.cinterop.Rvector_map_add_marker
import raven.cinterop.Rvector_map_animate_to
import raven.cinterop.Rvector_map_get_center
import raven.cinterop.Rvector_map_get_stats
import raven.cinterop.Rvector_map_get_zoom
import raven.cinterop.Rvector_map_latlon_to_screen
import raven.cinterop.Rvector_map_remove_marker
import raven.cinterop.Rvector_map_screen_to_latlon
import raven.cinterop.Rvector_map_set_attribution
import raven.cinterop.Rvector_map_set_center
import raven.cinterop.Rvector_map_set_marker_color
import raven.cinterop.Rvector_map_set_marker_label
import raven.cinterop.Rvector_map_set_marker_position
import raven.cinterop.Rvector_map_set_sprite
import raven.cinterop.Rvector_map_set_style_json
import raven.cinterop.Rvector_map_set_tile_capacity
import raven.cinterop.Rvector_map_set_tile_path
import raven.cinterop.Rvector_map_set_tile_source
import raven.cinterop.Rvector_map_set_zoom
import raven.cinterop.Rvector_map_set_zoom_range
import raven.cinterop.Rvector_map_set_tile_failed
import raven.cinterop.Rvector_map_set_tile_data
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.VectorMapCameraChanged
import raven.compose.ui.VectorMapMarkerClicked
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.geometry.Offset
import raven.compose.ui.graphics.Color
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * A MapLibre style: its JSON, the vector [source] it draws (null: its first), and its sprite sheet,
 * the JSON index and the PNG it names (null: no icons), such as the style's "sprite" URL with
 * "@2x.json" and "@2x.png".
 */
public class MapStyle(
    public val json: String,
    public val source: String? = null,
    public val spriteIndex: String? = null,
    public val spritePng: ByteArray? = null,
) {
    public companion object {
        /**
         * The style in the file [style], and its sprite sheet from [sprite], a base path:
         * `sprite@2x.json` and `.png`, else `sprite.json` and `.png` (null: no icons). The style's own
         * `"sprite"` is not followed. A relative path is the application's resource: embedded
         * (`registerResource`) first, then in the resource root; an absolute one is read as it is.
         * Call it in a composable and remember the result: a new [MapStyle] is applied again,
         * forgetting the tiles. A file that can't be read throws.
         */
        public fun files(style: String, source: String? = null, sprite: String? = null): MapStyle {
            val json = readResource(style)?.decodeToString() ?: throw IllegalStateException("can't read the map style $style (${resolved(style)})")
            if (sprite == null) return MapStyle(json, source)
            for (scale in listOf("@2x", "")) {
                val index = readResource("$sprite$scale.json") ?: continue
                val png = readResource("$sprite$scale.png") ?: continue
                return MapStyle(json, source, index.decodeToString(), png)
            }
            throw IllegalStateException("can't read the map sprite $sprite (${resolved(sprite)}@2x.json and .png, or .json and .png)")
        }
    }
}

/** Where Raven finds the application's file [path]: embedded, absolute, or in the resource root. */
internal fun resolved(path: String): String = resolveResourcePath(path)

/** The bytes of the application's file [path], embedded or in the resource root; null when it can't be read. */
@OptIn(ExperimentalForeignApi::class)
private fun readResource(path: String): ByteArray? = memScoped {
    val size = alloc<ULongVar>()
    val data = Rfile_read(resolved(path), size.ptr) ?: return null
    try {
        if (size.value == 0uL) ByteArray(0) else data.readBytes(size.value.toInt())
    } finally {
        Rmemory_free(data)
    }
}

/** What a map's last frame drew, and what its tiles and labels cost (Raven's `RVectorMapStats`). */
public data class MapStats(
    val tiles: Int,
    val triangles: Int,
    val segments: Int,
    val drawMs: Double,
    val preparedTiles: Int,
    val pendingTiles: Int,
    val failedTiles: Int,
    val requestedTiles: Int,
    val memoryBytes: Long,
    val decodeMs: Double,
    val prepareMs: Double,
    val labelsPlaced: Int,
    val labelCandidates: Int,
    val icons: Int,
    val labelsMs: Double,
    val placeMs: Double,
    val labelsReused: Boolean,
)

/**
 * Where a [VectorMapView] looks: its centre in degrees and its zoom, fractional. The app moves the map
 * by writing them; the user's drags, scrolls, keys and pinches write them too, as do the flights of
 * [animateTo]. [latLonToScreen], [screenToLatLon], [cacheUsage] and [stats] read the map shown.
 */
@Stable
public class VectorMapViewState(latitude: Double, longitude: Double, zoom: Double) {
    public var latitude: Double by mutableDoubleStateOf(latitude)
    public var longitude: Double by mutableDoubleStateOf(longitude)
    public var zoom: Double by mutableDoubleStateOf(zoom)

    internal var widget: Rid = R_INVALID_ID
    private val flights = ArrayList<CancellableContinuation<Unit>>()

    private fun view(): Rid? = widget.takeIf { it != R_INVALID_ID && Rwidget_is_valid(it) == R_TRUE }

    /**
     * Glides to [latitude], [longitude] and [zoom] (at once when animations are off), the shorter way
     * round the world, and returns when the flight ends, or when the user takes the map elsewhere
     * first. Before the map is shown, it jumps there.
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
            Rvector_map_animate_to(view, latitude, longitude, zoom)
        }
    }

    /** Where a place is in the map, in its own logical units from its top left corner; null before it is shown. */
    @OptIn(ExperimentalForeignApi::class)
    public fun latLonToScreen(latitude: Double, longitude: Double): Offset? {
        val view = view() ?: return null
        return memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            Rvector_map_latlon_to_screen(view, latitude, longitude, x.ptr, y.ptr)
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
            Rvector_map_screen_to_latlon(view, point.x, point.y, lat.ptr, lon.ptr)
            LatLon(lat.value, lon.value)
        }
    }

    /** The memory the prepared tiles take now, in bytes; 0 before the map is shown. */
    public fun cacheUsage(): Long = stats()?.memoryBytes ?: 0L

    /** Raven moved the camera (the user, or a flight that ended): the state follows, and the flights waiting return. */
    @OptIn(ExperimentalForeignApi::class)
    internal fun cameraChanged() {
        val view = view() ?: return
        memScoped {
            val lat = alloc<DoubleVar>()
            val lon = alloc<DoubleVar>()
            Rvector_map_get_center(view, lat.ptr, lon.ptr)
            latitude = lat.value
            longitude = lon.value
        }
        zoom = Rvector_map_get_zoom(view)
        val landed = flights.toList()
        flights.clear()
        landed.forEach { it.resume(Unit) }
    }

    /** What the map's last frame drew and cost, or null before it is shown. */
    @OptIn(ExperimentalForeignApi::class)
    public fun stats(): MapStats? {
        val widget = view() ?: return null
        return memScoped {
            val s = alloc<RVectorMapStats>()
            Rvector_map_get_stats(widget, s.ptr)
            MapStats(
                s.tiles, s.triangles, s.segments, s.draw_ms, s.prepared_tiles, s.pending_tiles, s.failed_tiles, s.requested_tiles,
                s.memory_bytes.toLong(), s.decode_ms, s.prepare_ms, s.labels_placed, s.label_candidates, s.icons, s.labels_ms, s.place_ms,
                s.labels_reused != 0,
            )
        }
    }
}

/** A [VectorMapViewState] remembered, opening at [latitude], [longitude] and [zoom]. */
@Composable
public fun rememberVectorMapViewState(latitude: Double, longitude: Double, zoom: Double): VectorMapViewState =
    remember { VectorMapViewState(latitude, longitude, zoom) }

private val MapWidget = WidgetDescriptor("VectorMapView", R_WIDGET_VECTOR_MAP, events = listOf(VectorMapCameraChanged, VectorMapMarkerClicked))

private val StyleProperty = Property<MapStyle> { widget, style ->
    Rvector_map_set_style_json(widget, style.json, -1, style.source)
    val index = style.spriteIndex
    val png = style.spritePng
    if (index != null && png != null && png.isNotEmpty()) {
        png.usePinned { Rvector_map_set_sprite(widget, index, -1, it.addressOf(0), png.size.convert()) }
    } else {
        Rvector_map_set_sprite(widget, null, 0, null, 0u)
    }
}

private val AttributionProperty = Property<String?> { widget, text -> Rvector_map_set_attribution(widget, text) }

private val ZoomRangeProperty = Property<ClosedFloatingPointRange<Double>> { widget, range ->
    Rvector_map_set_zoom_range(widget, range.start, range.endInclusive)
}

private val CapacityProperty = Property<Int> { widget, capacity -> Rvector_map_set_tile_capacity(widget, capacity) }

/** Moves the widget to where the state says, unless it is there already (the user's own move, read back). */
@OptIn(ExperimentalForeignApi::class)
private fun moveWidget(widget: Rid, latitude: Double, longitude: Double, zoom: Double) {
    memScoped {
        val lat = alloc<DoubleVar>()
        val lon = alloc<DoubleVar>()
        Rvector_map_get_center(widget, lat.ptr, lon.ptr)
        if (abs(lat.value - latitude) > 1e-9 || abs(lon.value - longitude) > 1e-9) Rvector_map_set_center(widget, latitude, longitude)
    }
    if (abs(Rvector_map_get_zoom(widget) - zoom) > 1e-9) Rvector_map_set_zoom(widget, zoom)
}

/** The vector map's tile calls, for the shared [TileLoader]. */
@OptIn(ExperimentalForeignApi::class)
private object VectorTiles : TileTarget {
    override fun connect(widget: Rid, source: TileSource, userData: COpaquePointer?) {
        if (userData == null) Rvector_map_set_tile_source(widget, 0, 14, null, null, null)
        else Rvector_map_set_tile_source(widget, source.minZoom, source.maxZoom, onTileRequest, onTileCancel, userData)
    }

    override fun loaded(widget: Rid, z: Int, x: Int, y: Int, bytes: ByteArray?) {
        if (bytes == null || bytes.isEmpty()) {
            Rvector_map_set_tile_data(widget, z, x, y, null, 0u)
        } else {
            bytes.usePinned { Rvector_map_set_tile_data(widget, z, x, y, it.addressOf(0), bytes.size.convert()) }
        }
    }

    override fun failed(widget: Rid, z: Int, x: Int, y: Int) = Rvector_map_set_tile_failed(widget, z, x, y)
}

/** The vector map's marker calls, for the shared [MarkerMirror]. */
private object VectorMarkers : MarkerTarget {
    override fun add(widget: Rid, latitude: Double, longitude: Double, label: String): Int = Rvector_map_add_marker(widget, latitude, longitude, label)
    override fun remove(widget: Rid, id: Int) = Rvector_map_remove_marker(widget, id)
    override fun move(widget: Rid, id: Int, latitude: Double, longitude: Double) = Rvector_map_set_marker_position(widget, id, latitude, longitude)
    override fun label(widget: Rid, id: Int, label: String) = Rvector_map_set_marker_label(widget, id, label)
    override fun color(widget: Rid, id: Int, color: Color) = Rvector_map_set_marker_color(widget, id, color.red, color.green, color.blue, color.alpha)
}

/**
 * A vector map: [tiles] drawn as [style] says, by Raven's VectorMap widget, which decodes, styles and
 * labels them in C on its worker threads; [TileSource.files] has Raven read them from files itself.
 * It looks where [state] says; the user drags it (it glides on when flung), zooms with the wheel, a
 * pinch, a double click or the keys, within [zoomRange], and [state] follows. [markers] are pins,
 * keyed, drawn over the map and its labels; [onMarkerClick] is given the key of the one clicked.
 * [attribution] is shown in its corner, as the tiles' licence usually asks; past [capacity]
 * prepared tiles, those used least recently go.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
public fun VectorMapView(
    style: MapStyle,
    tiles: TileSource,
    modifier: Modifier = Modifier,
    state: VectorMapViewState = rememberVectorMapViewState(0.0, 0.0, 2.0),
    markers: List<MapMarker> = emptyList(),
    onMarkerClick: (key: Any) -> Unit = {},
    attribution: String? = null,
    zoomRange: ClosedFloatingPointRange<Double> = 2.0..18.0,
    capacity: Int = 160,
) {
    val scope = rememberCoroutineScope()
    val loader = remember { TileLoader(scope, VectorTiles) }
    val mirror = remember { MarkerMirror(VectorMarkers) }
    DisposableEffect(loader) { onDispose { loader.dispose() } }
    val latitude = state.latitude
    val longitude = state.longitude
    val zoom = state.zoom
    // The user moved the map, or a flight landed: the state follows, and composing it back finds the widget there already.
    val onCameraChanged = remember(state) { { state.cameraChanged() } }
    RavenWidget(MapWidget, modifier, {
        set(state) { state.widget = widget }
        bind(style, StyleProperty)
        set(tiles) { source ->
            if (source is FileTiles) {
                loader.dispose()
                Rvector_map_set_tile_source(widget, source.minZoom, source.maxZoom, null, null, null)
                Rvector_map_set_tile_path(widget, resolved(source.pathTemplate))
            } else {
                Rvector_map_set_tile_path(widget, null)
                loader.attach(widget, source)
            }
        }
        bind(attribution, AttributionProperty)
        bind(zoomRange, ZoomRangeProperty)
        bind(capacity, CapacityProperty)
        set(markers) { mirror.sync(widget, it) }
        set(Triple(latitude, longitude, zoom)) { moveWidget(widget, it.first, it.second, it.third) }
        bind(onCameraChanged, VectorMapCameraChanged)
        bind({ id: Int -> mirror.key(id)?.let(onMarkerClick) ?: Unit }, VectorMapMarkerClicked)
    })
}
