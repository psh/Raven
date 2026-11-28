package raven.sample.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import platform.posix.getenv
import raven.compose.foundation.Button
import raven.compose.foundation.OutlinedButton
import raven.compose.foundation.Text
import raven.compose.foundation.layout.Arrangement
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.map.MapMarker
import raven.compose.map.MapView
import raven.compose.map.TileSource
import raven.compose.map.rememberMapViewState
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.alpha
import raven.compose.ui.application
import raven.compose.ui.graphics.Color
import raven.compose.ui.rememberWindowState
import raven.compose.ui.testTag
import raven.compose.ui.text.TextAlign
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import kotlin.concurrent.AtomicInt
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round

// A port of Raven's examples/map: a MapView that works offline. Its tiles are drawn by the sample
// itself when the map asks for them, on Dispatchers.Default: the sea and the land of a coarse
// outline of the world (Raven's examples/map/world.h) roughened by noise, a graticule, and the
// z/x/y of each tile in its corner, so that the tiling shows. Markers for a few cities; a click on
// one flies there.
//
//   MapView(tiles, state, markers, onMarkerClick, attribution, zoomRange)
//   state.animateTo(latitude, longitude, zoom)    the buttons' and the markers' flights
//
// RAVEN_MAP_TILE_DIR=/path/to/tiles reads real tiles from files instead ({z}/{x}/{y}.png under
// it, as a tile cache or an extracted MBTiles keeps them; RAVEN_MAP_ATTRIBUTION gives their
// credit). Nothing is fetched from the network. The C example's RAVEN_MAP_DEMO tour is left out.

fun main() = application { MapApp(::exitApplication) }

/** The application: the window and the map in it. */
@Composable
fun MapApp(onCloseRequest: () -> Unit) {
    Window(onCloseRequest = onCloseRequest, state = rememberWindowState(size = DpSize(1100.dp, 720.dp)), title = "Raven map") {
        MapSample()
    }
}

/** The tiles the sample draws, counting those asked for and those the map no longer wanted. */
internal class DrawnTiles(private val world: World) : TileSource {
    override val minZoom = 0
    override val maxZoom = 16
    val asked = AtomicInt(0)
    val cancelled = AtomicInt(0)

    override suspend fun tile(z: Int, x: Int, y: Int): ByteArray {
        asked.incrementAndGet()
        try {
            kotlinx.coroutines.yield()
            return png(world.drawTile(z, x, y), TileSize, TileSize)
        } catch (e: CancellationException) {
            cancelled.incrementAndGet()
            throw e
        }
    }
}

/** A city of the C example's map.xml, its marker coloured where the XML colours it. */
internal class City(val name: String, val latitude: Double, val longitude: Double, val color: Color = Color.Unspecified)

internal val Cities = listOf(
    City("London", 51.5074, -0.1278),
    City("Paris", 48.8566, 2.3522),
    City("New York", 40.7128, -74.0060),
    City("Los Angeles", 34.0522, -118.2437),
    City("Mexico City", 19.4326, -99.1332),
    City("Rio de Janeiro", -22.9068, -43.1729, Color(0xFF2E9E5B)),
    City("Buenos Aires", -34.6037, -58.3816),
    City("Cairo", 30.0444, 31.2357, Color(0xFFD98E04)),
    City("Lagos", 6.5244, 3.3792),
    City("Cape Town", -33.9249, 18.4241),
    City("Moscow", 55.7558, 37.6173),
    City("Mumbai", 19.0760, 72.8777, Color(0xFFD98E04)),
    City("Beijing", 39.9042, 116.4074),
    City("Tokyo", 35.6762, 139.6503, Color(0xFFD64545)),
    City("Singapore", 1.3521, 103.8198),
    City("Sydney", -33.8688, 151.2093, Color(0xFF2E9E5B)),
)

private val Markers = Cities.map { MapMarker(it.name, it.latitude, it.longitude, it.name, it.color) }

/** The buttons' places: latitude, longitude and zoom. */
internal val WorldPlace = Triple(25.0, 10.0, 2.0)
internal val EuropePlace = Triple(50.0, 10.0, 4.0)
internal val AmericasPlace = Triple(10.0, -80.0, 3.0)
internal val AsiaPlace = Triple(25.0, 110.0, 3.0)

/** This number with [decimals] places, as printf's `%.Nf` writes it. */
internal fun Double.fixed(decimals: Int): String {
    val scale = 10.0.pow(decimals)
    val rounded = round(abs(this) * scale).toLong()
    val sign = if (this < 0 && rounded != 0L) "-" else ""
    val unit = scale.toLong()
    return if (decimals == 0) "$sign$rounded" else "$sign${rounded / unit}.${(rounded % unit).toString().padStart(decimals, '0')}"
}

/** The place in the bar, as the C example writes it: "48.8566° N   2.3522° E   zoom 6.00". */
internal fun place(latitude: Double, longitude: Double, zoom: Double): String =
    "${abs(latitude).fixed(4)}° ${if (latitude < 0) 'S' else 'N'}   ${abs(longitude).fixed(4)}° ${if (longitude < 0) 'W' else 'E'}   zoom ${zoom.fixed(2)}"

/** The status under the map: the tiles asked for, those cancelled, and the cache in MB. */
internal fun status(asked: Int, cancelled: Int, cacheBytes: Long): String =
    "tiles asked $asked   cancelled $cancelled   in memory ${(cacheBytes / (1024.0 * 1024.0)).fixed(1)} MB"

@OptIn(ExperimentalForeignApi::class)
private fun environment(name: String): String? = getenv(name)?.toKString()?.takeIf { it.isNotEmpty() }

/** The window's content: the bar of places and zooms, the map, and the status. */
@Composable
fun MapSample() {
    val directory = remember { environment("RAVEN_MAP_TILE_DIR") }
    val drawn = remember { if (directory == null) DrawnTiles(World.read("$EXAMPLE_DIR/world.h")) else null }
    val tiles = remember { drawn ?: TileSource.files("$directory/{z}/{x}/{y}.png", 0, 19) }
    val attribution = remember {
        if (directory == null) "Tiles drawn by the example (no network)" else environment("RAVEN_MAP_ATTRIBUTION") ?: "© OpenStreetMap contributors"
    }
    val state = rememberMapViewState(WorldPlace.first, WorldPlace.second, WorldPlace.third)
    val scope = rememberCoroutineScope()
    fun fly(to: Triple<Double, Double, Double>) {
        scope.launch { state.animateTo(to.first, to.second, to.third) }
    }
    var status by remember { mutableStateOf(status(0, 0, 0)) }
    // Four times a second, as the C example's timer: what the tiles have cost.
    LaunchedEffect(drawn) {
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (now - last >= 250_000_000L) {
                last = now
                status = status(drawn?.asked?.value ?: 0, drawn?.cancelled?.value ?: 0, state.cacheUsage())
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Button({ fly(WorldPlace) }, Modifier.testTag("world")) { Text("World") }
            OutlinedButton({ fly(EuropePlace) }, Modifier.testTag("europe")) { Text("Europe") }
            OutlinedButton({ fly(AmericasPlace) }, Modifier.testTag("americas")) { Text("Americas") }
            OutlinedButton({ fly(AsiaPlace) }, Modifier.testTag("asia")) { Text("Asia") }
            Text(
                place(state.latitude, state.longitude, state.zoom),
                Modifier.weight(1f).alpha(0.7f).testTag("place"), textAlign = TextAlign.End,
            )
            OutlinedButton({ fly(Triple(state.latitude, state.longitude, ceil(state.zoom) - 1.0)) }, Modifier.testTag("out")) { Text("-") }
            OutlinedButton({ fly(Triple(state.latitude, state.longitude, floor(state.zoom) + 1.0)) }, Modifier.testTag("in")) { Text("+") }
        }
        MapView(
            tiles, Modifier.weight(1f).fillMaxWidth().testTag("map"), state, markers = Markers,
            onMarkerClick = { key -> Cities.firstOrNull { it.name == key }?.let { fly(Triple(it.latitude, it.longitude, maxOf(state.zoom, 6.0))) } },
            attribution = attribution, zoomRange = 1.0..16.0,
        )
        Text(status, Modifier.alpha(0.6f).padding(horizontal = 10.dp, vertical = 5.dp).testTag("status"))
    }
}
