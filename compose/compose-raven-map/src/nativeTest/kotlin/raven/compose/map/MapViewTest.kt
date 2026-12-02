@file:OptIn(InternalComposeRavenApi::class, ExperimentalForeignApi::class, ExperimentalEncodingApi::class)

package raven.compose.map

import raven.compose.foundation.gestures.transformable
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
import raven.cinterop.R_MAP_TILE_FAILED
import raven.cinterop.R_MAP_TILE_LOADED
import raven.cinterop.Rid
import raven.cinterop.Rmap_view_get_center
import raven.cinterop.Rmap_view_get_marker_count
import raven.cinterop.Rmap_view_get_tile_path
import raven.cinterop.Rmap_view_get_tile_state
import raven.cinterop.Rmap_view_get_zoom
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.callbackUserData
import raven.compose.ui.geometry.Offset
import raven.compose.ui.onMapMarkerClicked
import raven.compose.ui.onMapViewChanged
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** MapView over upstream's raster MapView: tiles from a Kotlin source or files, markers, the view, flights. */
class MapViewTest {
    /** A source of one small PNG for every tile, counting what it is asked; [gate] holds tiles, [failing] throws. */
    private class PngSource(
        val gate: CompletableDeferred<Unit>? = null,
        val failing: Boolean = false,
        override val maxZoom: Int = 19,
    ) : TileSource {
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
            return Png
        }
    }

    /** Draws frames until [done], or fails after two seconds: tiles are decoded on Raven's side. */
    private fun RavenTestScope.waitUntil(what: String, done: () -> Boolean) {
        repeat(400) {
            if (done()) return
            frame()
            usleep(5_000u)
        }
        fail("timed out waiting for $what")
    }

    private fun RavenTestScope.map(): Rid = onNodeWithTag("map").fetchWidget()

    /** The four tiles around the middle of the world at zoom 2. */
    private fun middleTiles(map: Rid) = listOf(1 to 1, 2 to 1, 1 to 2, 2 to 2).map { (x, y) -> Rmap_view_get_tile_state(map, 2, x, y) }

    @Test
    fun theTilesAreAskedForAndShown() = runRavenTest {
        val source = PngSource()
        val state = MapViewState(0.0, 0.0, 2.0)
        setContent { MapView(source, Modifier.size(500.dp, 400.dp).testTag("map"), state, attribution = "© test") }
        val map = map()
        waitUntil("the tiles") { R_MAP_TILE_LOADED in middleTiles(map) }
        assertTrue(source.asked > 0)
        assertTrue(state.cacheUsage() > 0, "decoded tiles in the cache")
    }

    @Test
    fun aTileNoLongerWantedIsCancelledAndAFailedOneSaysSo() = runRavenTest {
        val gate = CompletableDeferred<Unit>()
        val waiting = PngSource(gate)
        var source by mutableStateOf<TileSource>(waiting)
        val state = MapViewState(0.0, 0.0, 2.0)
        setContent { MapView(source, Modifier.size(500.dp, 400.dp).testTag("map"), state) }
        waitUntil("the tiles asked for") { waiting.asked > 0 }
        // Far away and deeper: the tiles of the middle are no longer wanted.
        state.latitude = 60.0
        state.longitude = 150.0
        state.zoom = 9.0
        waitUntil("the tiles cancelled") { waiting.cancelled > 0 }

        val failing = PngSource(failing = true)
        source = failing
        state.latitude = 0.0
        state.longitude = 0.0
        state.zoom = 2.0
        val map = map()
        waitUntil("a failed tile") { R_MAP_TILE_FAILED in middleTiles(map) }
        gate.complete(Unit)
    }

    @Test
    fun tilesOutsideTheSourcesZoomsAreNoneAndFilesAreReadByRaven() = runRavenTest {
        val shallow = PngSource(maxZoom = 1)
        var source by mutableStateOf<TileSource>(shallow)
        setContent { MapView(source, Modifier.size(500.dp, 400.dp).testTag("map"), MapViewState(0.0, 0.0, 2.0)) }
        val map = map()
        waitUntil("the deeper tiles none") { R_MAP_TILE_FAILED in middleTiles(map) }
        assertEquals(0, shallow.asked, "zoom 2 isn't asked for")

        source = TileSource.files("/no/such/tiles/{z}/{x}/{y}.png")
        waitForIdle()
        assertEquals("/no/such/tiles/{z}/{x}/{y}.png", Rmap_view_get_tile_path(map)?.toKString())
        source = shallow
        waitForIdle()
        assertEquals("", Rmap_view_get_tile_path(map)?.toKString().orEmpty(), "the source again")
    }

    @Test
    fun theMarkersAreTheListByKeyAndAClickGivesTheKey() = runRavenTest {
        var markers by mutableStateOf(listOf(MapMarker("paris", 48.85, 2.35, "Paris"), MapMarker("rome", 41.9, 12.5, "Rome")))
        val clicked = mutableListOf<Any>()
        setContent {
            MapView(PngSource(), Modifier.size(500.dp, 400.dp).testTag("map"), MapViewState(45.0, 5.0, 4.0), markers = markers, onMarkerClick = { clicked += it })
        }
        val node = onNodeWithTag("map").fetchNode()
        assertEquals(2, Rmap_view_get_marker_count(node.widget))
        // Raven numbers the markers from 1 as they are added: the second is Rome.
        onMapMarkerClicked.invoke(node.widget, 2, node.callbackUserData)
        waitForIdle()
        assertEquals(listOf<Any>("rome"), clicked)

        markers = listOf(MapMarker("rome", 41.9, 12.5, "Roma", raven.compose.ui.graphics.Color(0xFFE5484D)), MapMarker("oslo", 59.9, 10.75, "Oslo"))
        waitForIdle()
        assertEquals(2, Rmap_view_get_marker_count(node.widget), "Paris gone, Oslo come, Rome kept")
        onMapMarkerClicked.invoke(node.widget, 2, node.callbackUserData)
        onMapMarkerClicked.invoke(node.widget, 3, node.callbackUserData)
        onMapMarkerClicked.invoke(node.widget, 1, node.callbackUserData)
        waitForIdle()
        assertEquals(listOf<Any>("rome", "rome", "oslo"), clicked, "Rome keeps its id; Paris's is no one's")
        markers = emptyList()
        waitForIdle()
        assertEquals(0, Rmap_view_get_marker_count(node.widget))
    }

    @Test
    fun theStateMovesTheMapAndRavensMovesTheState() = runRavenTest {
        val state = MapViewState(0.0, 0.0, 2.0)
        setContent { MapView(PngSource(), Modifier.size(500.dp, 400.dp).testTag("map"), state) }
        val node = onNodeWithTag("map").fetchNode()
        state.latitude = 48.85
        state.longitude = 2.35
        state.zoom = 6.0
        waitForIdle()
        val (lat, lon) = memScoped {
            val la = alloc<DoubleVar>()
            val lo = alloc<DoubleVar>()
            Rmap_view_get_center(node.widget, la.ptr, lo.ptr)
            la.value to lo.value
        }
        assertTrue(abs(lat - 48.85) < 1e-6 && abs(lon - 2.35) < 1e-6, "$lat, $lon")
        assertEquals(6.0, Rmap_view_get_zoom(node.widget), 1e-9)

        // The user moved it: Raven says so, and the state follows.
        onMapViewChanged.invoke(node.widget, 40.0, -3.7, 5.0, node.callbackUserData)
        waitForIdle()
        assertEquals(40.0, state.latitude)
        assertEquals(-3.7, state.longitude)
        assertEquals(5.0, state.zoom)

        // A place and its point agree.
        val point = assertNotNull(state.latLonToScreen(state.latitude, state.longitude))
        val back = assertNotNull(state.screenToLatLon(point))
        assertTrue(abs(point.x - 250f) < 1f && abs(point.y - 200f) < 1f, "the middle of the map: $point")
        assertTrue(abs(back.latitude - state.latitude) < 1e-3 && abs(back.longitude - state.longitude) < 1e-3, "$back")
        assertEquals(null, MapViewState(0.0, 0.0, 1.0).latLonToScreen(0.0, 0.0), "not shown")
        assertEquals(null, MapViewState(0.0, 0.0, 1.0).screenToLatLon(Offset(1f, 1f)))
    }

    @Test
    fun animateToReturnsWhenTheFlightEnds() = runRavenTest {
        val state = MapViewState(0.0, 0.0, 2.0)
        var landed = false
        var fly by mutableStateOf(false)
        setContent {
            MapView(PngSource(), Modifier.size(500.dp, 400.dp).testTag("map"), state)
            if (fly) LaunchedEffect(Unit) {
                state.animateTo(35.68, 139.69, 7.0)
                landed = true
            }
        }
        fly = true
        waitUntil("the flight to end") { landed }
        assertTrue(abs(state.latitude - 35.68) < 1e-3 && abs(state.longitude - 139.69) < 1e-3, "${state.latitude}, ${state.longitude}")
        assertEquals(7.0, state.zoom, 1e-6)

        // Before the map is shown, it jumps there.
        val unshown = MapViewState(0.0, 0.0, 1.0)
        kotlinx.coroutines.runBlocking { unshown.animateTo(10.0, 20.0, 3.0) }
        assertEquals(LatLon(10.0, 20.0), LatLon(unshown.latitude, unshown.longitude))
    }

    private companion object {
        /** A 1 x 1 PNG, as every tile. */
        val Png: ByteArray = Base64.decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==")
    }

    @Test
    fun aMapInsideATransformableKeepsItsOwnPinch() = runRavenTest {
        var zoomed = 1f
        val transform = raven.compose.foundation.gestures.TransformableState { z, _, _ -> zoomed *= z }
        val state = MapViewState(0.0, 0.0, 2.0)
        setContent {
            raven.compose.foundation.layout.Box(Modifier.size(600.dp, 500.dp).transformable(transform)) {
                MapView(PngSource(), Modifier.size(500.dp, 400.dp).testTag("map"), state)
            }
        }
        onNodeWithTag("map").performTrackpadInput { pinch(2f) }
        assertEquals(1f, zoomed, "the transformable left the map's pinch alone")
        assertTrue(state.zoom > 2.5, "the map zoomed: ${state.zoom}")
    }
}
