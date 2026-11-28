package raven.compose.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import raven.cinterop.RVectorMapStats
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_VECTOR_MAP
import raven.cinterop.Rid
import raven.cinterop.Rvector_map_get_center
import raven.cinterop.Rvector_map_get_stats
import raven.cinterop.Rvector_map_get_zoom
import raven.cinterop.Rvector_map_set_attribution
import raven.cinterop.Rvector_map_set_center
import raven.cinterop.Rvector_map_set_sprite
import raven.cinterop.Rvector_map_set_style_json
import raven.cinterop.Rvector_map_set_tile_capacity
import raven.cinterop.Rvector_map_set_tile_source
import raven.cinterop.Rvector_map_set_zoom
import raven.cinterop.Rvector_map_set_zoom_range
import raven.cinterop.Rvector_map_set_tile_failed
import raven.cinterop.Rvector_map_set_tile_data
import raven.cinterop.Rwidget_is_valid
import raven.compose.ui.VectorMapCameraChanged
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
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
)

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
 * by writing them; the user's drags and scrolls write them too.
 */
public class VectorMapViewState(latitude: Double, longitude: Double, zoom: Double) {
    public var latitude: Double by mutableDoubleStateOf(latitude)
    public var longitude: Double by mutableDoubleStateOf(longitude)
    public var zoom: Double by mutableDoubleStateOf(zoom)

    internal var widget: Rid = R_INVALID_ID

    /** What the map's last frame drew and cost, or null before it is shown. */
    @OptIn(ExperimentalForeignApi::class)
    public fun stats(): MapStats? {
        if (widget == R_INVALID_ID || Rwidget_is_valid(widget) != R_TRUE) return null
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

private val MapWidget = WidgetDescriptor("VectorMapView", R_WIDGET_VECTOR_MAP, events = listOf(VectorMapCameraChanged))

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

/**
 * A vector map: [tiles] drawn as [style] says, by Raven's VectorMap widget, which decodes, styles and
 * labels them in C on its worker threads. It looks where [state] says; the user drags it to pan and
 * scrolls to zoom, within [zoomRange], and [state] follows. [attribution] is shown in its corner,
 * as the tiles' licence usually asks; past [capacity] prepared tiles, those used least recently go.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
public fun VectorMapView(
    style: MapStyle,
    tiles: TileSource,
    modifier: Modifier = Modifier,
    state: VectorMapViewState = rememberVectorMapViewState(0.0, 0.0, 2.0),
    attribution: String? = null,
    zoomRange: ClosedFloatingPointRange<Double> = 2.0..18.0,
    capacity: Int = 160,
) {
    val scope = rememberCoroutineScope()
    val loader = remember { TileLoader(scope, VectorTiles) }
    DisposableEffect(loader) { onDispose { loader.dispose() } }
    val latitude = state.latitude
    val longitude = state.longitude
    val zoom = state.zoom
    // The user moved the map: the state follows, and composing it back finds the widget there already.
    val onCameraChanged = remember(state) {
        {
            memScoped {
                val lat = alloc<DoubleVar>()
                val lon = alloc<DoubleVar>()
                Rvector_map_get_center(state.widget, lat.ptr, lon.ptr)
                state.latitude = lat.value
                state.longitude = lon.value
            }
            state.zoom = Rvector_map_get_zoom(state.widget)
        }
    }
    RavenWidget(MapWidget, modifier, {
        set(state) { state.widget = widget }
        bind(style, StyleProperty)
        set(tiles) { loader.attach(widget, it) }
        bind(attribution, AttributionProperty)
        bind(zoomRange, ZoomRangeProperty)
        bind(capacity, CapacityProperty)
        set(Triple(latitude, longitude, zoom)) { moveWidget(widget, it.first, it.second, it.third) }
        bind(onCameraChanged, VectorMapCameraChanged)
    })
}
