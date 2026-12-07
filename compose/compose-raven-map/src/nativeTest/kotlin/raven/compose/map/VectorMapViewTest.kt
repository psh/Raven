@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.map

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.invoke
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import kotlinx.coroutines.CompletableDeferred
import platform.posix.usleep
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rvector_map_get_marker_count
import raven.cinterop.Rvector_map_get_tile_path
import raven.cinterop.Rvector_map_get_center
import raven.cinterop.Rvector_map_get_zoom
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.callbackUserData
import raven.compose.ui.geometry.Offset
import raven.compose.ui.onVectorMapMarkerClicked
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.sinh
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertContentEquals
import raven.compose.ui.res.resolveResourcePath
import raven.compose.ui.res.registerResource
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

@OptIn(ExperimentalForeignApi::class)
class VectorMapViewTest {
    /** A source of the water tile anywhere, counting what it is asked; [gate] holds a tile until completed, [failing] throws. */
    private class FakeSource(
        val gate: CompletableDeferred<Unit>? = null,
        val failing: Boolean = false,
    ) : TileSource {
        override val minZoom = 14
        override val maxZoom = 14
        var asked = 0
        var cancelled = 0

        override suspend fun tile(z: Int, x: Int, y: Int): ByteArray? {
            asked++
            try {
                gate?.await()
            } catch (e: kotlinx.coroutines.CancellationException) {
                cancelled++
                throw e
            }
            if (failing) error("no network")
            return waterTile()
        }
    }

    /** Draws frames until [done], or fails after two seconds: tiles land from other threads. */
    private fun RavenTestScope.waitUntil(what: String, done: () -> Boolean) {
        repeat(400) {
            if (done()) return
            frame()
            usleep(5_000u)
        }
        fail("timed out waiting for $what")
    }

    private fun tileCenter(x: Int, y: Int): Pair<Double, Double> {
        val n = 16384.0
        return atan(sinh(PI * (1 - 2 * (y + 0.5) / n))) * 180 / PI to (x + 0.5) / n * 360 - 180
    }

    @Test
    fun aMapAsksForItsTilesAndDrawsThem() = runRavenTest {
        val source = FakeSource()
        val (lat, lon) = tileCenter(4203, 6089)
        val state = VectorMapViewState(lat, lon, 14.0)
        setContent {
            VectorMapView(MapStyle(STYLE), source, Modifier.size(500.dp, 400.dp).testTag("map"), state, attribution = "© test")
        }
        waitUntil("the tile") { state.stats()?.preparedTiles == 1 }
        frame()
        val stats = assertNotNull(state.stats())
        assertEquals(1, source.asked, "asked for once")
        assertEquals(1, stats.tiles)
        assertEquals(2, stats.triangles)
    }

    @Test
    fun theStateMovesTheMapAndTheUserMovesTheState() = runRavenTest {
        val (lat, lon) = tileCenter(4203, 6089)
        val state = VectorMapViewState(lat, lon, 14.0)
        setContent { VectorMapView(MapStyle(STYLE), FakeSource(), Modifier.size(500.dp, 400.dp).testTag("map"), state) }
        waitForIdle()
        val widget = onNodeWithTag("map").fetchWidget()
        // written by the app
        state.zoom = 15.0
        waitForIdle()
        assertEquals(15.0, Rvector_map_get_zoom(widget), 1e-9)
        // dragged by the user: the state follows, and the widget isn't moved back
        val (x, y) = memScoped {
            val rx = alloc<kotlinx.cinterop.FloatVar>()
            val ry = alloc<kotlinx.cinterop.FloatVar>()
            Rwidget_get_rect(widget, rx.ptr, ry.ptr, null, null)
            rx.value to ry.value
        }
        val window = Rwidget_get_window(widget)
        Rwindow_inject_mouse_move(window, x + 200f, y + 200f)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_move(window, x + 300f, y + 200f)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertTrue(state.longitude < lon, "dragged right, the map looks further west")
        val widgetLongitude = memScoped {
            val a = alloc<DoubleVar>()
            val b = alloc<DoubleVar>()
            Rvector_map_get_center(widget, a.ptr, b.ptr)
            b.value
        }
        assertEquals(state.longitude, widgetLongitude, 1e-9)
        assertEquals(100.0 / (512.0 * 32768.0) * 360.0, lon - state.longitude, 1e-9)
    }

    @Test
    fun aTileNoLongerWantedIsCancelled() = runRavenTest {
        val gate = CompletableDeferred<Unit>()
        val source = FakeSource(gate = gate)
        val (lat, lon) = tileCenter(4203, 6089)
        val state = VectorMapViewState(lat, lon, 14.0)
        setContent { VectorMapView(MapStyle(STYLE), source, Modifier.size(500.dp, 400.dp), state) }
        waitUntil("the request") { source.asked == 1 }
        // panned far away: the tile still loading is cancelled
        val (lat2, lon2) = tileCenter(4300, 6089)
        state.latitude = lat2
        state.longitude = lon2
        waitUntil("the cancellation") { source.cancelled == 1 }
        assertEquals(2, source.asked)
        gate.complete(Unit)
    }

    @Test
    fun aTileThatCannotBeFetchedCountsAsFailed() = runRavenTest {
        val (lat, lon) = tileCenter(4203, 6089)
        val state = VectorMapViewState(lat, lon, 14.0)
        setContent { VectorMapView(MapStyle(STYLE), FakeSource(failing = true), Modifier.size(500.dp, 400.dp), state) }
        waitUntil("the failure") { state.stats()?.failedTiles == 1 }
        assertEquals(0, state.stats()?.preparedTiles)
        assertTrue(abs(Rvector_map_get_zoom(state.widget) - 14.0) < 1e-9)
    }

    @Test
    fun aMapLeavingTheCompositionLeavesNothingBehind() = runRavenTest {
        val gate = CompletableDeferred<Unit>()
        val source = FakeSource(gate = gate)
        val (lat, lon) = tileCenter(4203, 6089)
        var shown by mutableStateOf(true)
        setContent {
            if (shown) VectorMapView(MapStyle(STYLE), source, Modifier.size(500.dp, 400.dp), rememberVectorMapViewState(lat, lon, 14.0))
        }
        waitUntil("the request") { source.asked == 1 }
        shown = false
        // the fetch on its way is cancelled, on the thread it runs on
        waitUntil("the cancellation") { source.cancelled == 1 }
        gate.complete(Unit)
        waitForIdle()
    }

    @Test
    fun theMarkersAreTheListByKeyAndAClickGivesTheKey() = runRavenTest {
        val (lat, lon) = tileCenter(4203, 6089)
        var markers by mutableStateOf(listOf(MapMarker("here", lat, lon, "Here"), MapMarker("there", lat + 0.001, lon, "There")))
        val clicked = mutableListOf<Any>()
        setContent {
            VectorMapView(
                MapStyle(STYLE), FakeSource(), Modifier.size(500.dp, 400.dp).testTag("map"), VectorMapViewState(lat, lon, 14.0),
                markers = markers, onMarkerClick = { clicked += it },
            )
        }
        val node = onNodeWithTag("map").fetchNode()
        assertEquals(2, Rvector_map_get_marker_count(node.widget))
        // Raven numbers the markers from 1 as they are added: the second is "there".
        onVectorMapMarkerClicked.invoke(node.widget, 2, node.callbackUserData)
        waitForIdle()
        assertEquals(listOf<Any>("there"), clicked)

        markers = listOf(MapMarker("there", lat, lon + 0.001, "Over there", raven.compose.ui.graphics.Color(0xFFE5484D)), MapMarker("new", lat, lon, "New"))
        waitForIdle()
        assertEquals(2, Rvector_map_get_marker_count(node.widget), "here gone, new come, there kept")
        onVectorMapMarkerClicked.invoke(node.widget, 2, node.callbackUserData)
        onVectorMapMarkerClicked.invoke(node.widget, 3, node.callbackUserData)
        onVectorMapMarkerClicked.invoke(node.widget, 1, node.callbackUserData)
        waitForIdle()
        assertEquals(listOf<Any>("there", "there", "new"), clicked, "there keeps its id; here's is no one's")

        // a real click on the head of the pin in the middle (20 units over its point)
        clicked.clear()
        val widget = node.widget
        val (x, y) = memScoped {
            val rx = alloc<kotlinx.cinterop.FloatVar>()
            val ry = alloc<kotlinx.cinterop.FloatVar>()
            Rwidget_get_rect(widget, rx.ptr, ry.ptr, null, null)
            rx.value to ry.value
        }
        val window = Rwidget_get_window(widget)
        Rwindow_inject_mouse_move(window, x + 250f, y + 180f)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertEquals(listOf<Any>("new"), clicked)
        markers = emptyList()
        waitForIdle()
        assertEquals(0, Rvector_map_get_marker_count(node.widget))
    }

    @Test
    fun aPlaceAndItsPointAgree() = runRavenTest {
        val (lat, lon) = tileCenter(4203, 6089)
        val state = VectorMapViewState(lat, lon, 14.0)
        assertEquals(null, state.latLonToScreen(lat, lon), "not shown")
        assertEquals(null, state.screenToLatLon(Offset(1f, 1f)))
        assertEquals(0L, state.cacheUsage())
        setContent { VectorMapView(MapStyle(STYLE), FakeSource(), Modifier.size(500.dp, 400.dp), state) }
        waitUntil("the tile") { state.stats()?.preparedTiles == 1 }
        val point = assertNotNull(state.latLonToScreen(lat, lon))
        assertTrue(abs(point.x - 250f) < 0.01f && abs(point.y - 200f) < 0.01f, "the middle of the map: $point")
        val back = assertNotNull(state.screenToLatLon(Offset(40f, 300f)))
        val again = assertNotNull(state.latLonToScreen(back.latitude, back.longitude))
        assertTrue(abs(again.x - 40f) < 0.01f && abs(again.y - 300f) < 0.01f, "$again")
        assertTrue(state.cacheUsage() > 0, "the prepared tile's memory")
    }

    @Test
    fun animateToReturnsWhenTheFlightEnds() = runRavenTest {
        val state = VectorMapViewState(0.0, 0.0, 3.0)
        var landed = false
        var fly by mutableStateOf(false)
        setContent {
            VectorMapView(MapStyle(STYLE), FakeSource(), Modifier.size(500.dp, 400.dp), state)
            if (fly) LaunchedEffect(Unit) {
                state.animateTo(35.68, 139.69, 7.0)
                landed = true
            }
        }
        fly = true
        waitUntil("the flight to end") { landed }
        assertTrue(abs(state.latitude - 35.68) < 1e-6 && abs(state.longitude - 139.69) < 1e-6, "${state.latitude}, ${state.longitude}")
        assertEquals(7.0, state.zoom, 1e-9)

        // Before the map is shown, it jumps there.
        val unshown = VectorMapViewState(0.0, 0.0, 1.0)
        kotlinx.coroutines.runBlocking { unshown.animateTo(10.0, 20.0, 3.0) }
        assertEquals(LatLon(10.0, 20.0), LatLon(unshown.latitude, unshown.longitude))
        assertEquals(3.0, unshown.zoom)
    }

    @Test
    fun filesAreReadByRaven() = runRavenTest {
        val source = FakeSource()
        var tiles by mutableStateOf<TileSource>(TileSource.files("/no/such/tiles/{z}/{x}/{y}.pbf", 14, 14))
        val (lat, lon) = tileCenter(4203, 6089)
        val state = VectorMapViewState(lat, lon, 14.0)
        setContent { VectorMapView(MapStyle(STYLE), tiles, Modifier.size(500.dp, 400.dp).testTag("map"), state) }
        val map = onNodeWithTag("map").fetchWidget()
        assertEquals("/no/such/tiles/{z}/{x}/{y}.pbf", Rvector_map_get_tile_path(map)?.toKString())
        // no file: a tile of nothing, prepared, and no failure
        waitUntil("the empty tile") { state.stats()?.preparedTiles == 1 }
        assertEquals(0, state.stats()?.failedTiles)
        tiles = source
        waitUntil("the source asked") { source.asked == 1 }
        assertEquals("", Rvector_map_get_tile_path(map)?.toKString().orEmpty(), "the source again")
    }

    @Test
    fun aRelativeTilePathIsInTheResourceRoot() = runRavenTest {
        val (lat, lon) = tileCenter(4203, 6089)
        setContent {
            VectorMapView(MapStyle(STYLE), TileSource.files("map-tiles/{z}/{x}/{y}.pbf", 14, 14), Modifier.size(500.dp, 400.dp).testTag("map"), VectorMapViewState(lat, lon, 14.0))
        }
        val path = Rvector_map_get_tile_path(onNodeWithTag("map").fetchWidget())?.toKString()
        assertEquals(resolveResourcePath("map-tiles/{z}/{x}/{y}.pbf"), path)
        assertTrue(path!!.startsWith(host.resourceRoot), path)
    }

    @Test
    fun aStyleAndItsSpriteAreReadFromTheApplicationsFiles() = runRavenTest {
        registerResource("map-style/style.json", STYLE.encodeToByteArray())
        registerResource("map-style/hd@2x.json", "{}".encodeToByteArray())
        registerResource("map-style/hd@2x.png", byteArrayOf(1, 2))
        registerResource("map-style/hd.json", "{\"small\": 1}".encodeToByteArray())
        registerResource("map-style/hd.png", byteArrayOf(3))
        registerResource("map-style/sd.json", "{\"small\": 1}".encodeToByteArray())
        registerResource("map-style/sd.png", byteArrayOf(3))
        setContent { }
        val plain = MapStyle.files("map-style/style.json", source = "openmaptiles")
        assertEquals(STYLE, plain.json)
        assertEquals("openmaptiles", plain.source)
        assertEquals(null, plain.spriteIndex)
        // @2x first, else the sheet at one pixel a unit
        val hd = MapStyle.files("map-style/style.json", sprite = "map-style/hd")
        assertEquals("{}", hd.spriteIndex)
        assertContentEquals(byteArrayOf(1, 2), hd.spritePng)
        val sd = MapStyle.files("map-style/style.json", sprite = "map-style/sd")
        assertEquals("{\"small\": 1}", sd.spriteIndex)
        assertContentEquals(byteArrayOf(3), sd.spritePng)
        // what can't be read throws, naming it
        val noStyle = assertFailsWith<IllegalStateException> { MapStyle.files("map-style/missing.json") }
        assertTrue("map-style/missing.json" in noStyle.message.orEmpty(), noStyle.message)
        val noSprite = assertFailsWith<IllegalStateException> { MapStyle.files("map-style/style.json", sprite = "map-style/none") }
        assertTrue("map-style/none" in noSprite.message.orEmpty(), noSprite.message)
    }

    private companion object {
        const val STYLE = """{"version": 8, "sources": {"openmaptiles": {"type": "vector"}}, "layers": [
            {"id": "background", "type": "background", "paint": {"background-color": "#f8f4f0"}},
            {"id": "water", "type": "fill", "source": "openmaptiles", "source-layer": "water", "paint": {"fill-color": "#9ebdff"}}
        ]}"""
    }
}

/** A tile with one layer, "water", holding a square. */
private fun waterTile(): ByteArray {
    val geometry = intArrayOf(command(1, 1), zz(2), zz(2), command(2, 3), zz(4), zz(0), zz(0), zz(4), zz(-4), zz(0), command(7, 1))
    val feature = message(2, packed(intArrayOf(0, 0))) + varintField(3, 3) + message(4, packed(geometry))
    val layer = message(1, "water".encodeToByteArray()) + message(2, feature) + message(3, "class".encodeToByteArray()) +
        message(4, message(1, "lake".encodeToByteArray())) + varintField(5, 16) + varintField(15, 2)
    return message(3, layer)
}

private fun varint(v: Long): ByteArray {
    val out = ArrayList<Byte>()
    var n = v
    do {
        var b = (n and 0x7F).toInt()
        n = n ushr 7
        if (n != 0L) b = b or 0x80
        out += b.toByte()
    } while (n != 0L)
    return out.toByteArray()
}

private fun message(field: Int, body: ByteArray) = varint(((field shl 3) or 2).toLong()) + varint(body.size.toLong()) + body

private fun varintField(field: Int, value: Int) = varint((field shl 3).toLong()) + varint(value.toLong())

private fun packed(values: IntArray): ByteArray = values.fold(ByteArray(0)) { acc, v -> acc + varint(v.toLong() and 0xFFFFFFFFL) }

private fun command(id: Int, count: Int) = (id and 7) or (count shl 3)

private fun zz(n: Int) = (n shl 1) xor (n shr 31)
