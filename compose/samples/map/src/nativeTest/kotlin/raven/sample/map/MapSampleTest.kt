@file:OptIn(InternalComposeRavenApi::class)

package raven.sample.map

import kotlinx.cinterop.invoke
import platform.posix.usleep
import raven.cinterop.R_MAP_TILE_LOADED
import raven.cinterop.Rid
import raven.cinterop.Rlabel_get_text
import raven.cinterop.Rmap_view_get_marker_count
import raven.cinterop.Rmap_view_get_tile_state
import raven.cinterop.Rmap_view_get_zoom
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.callbackUserData
import raven.compose.ui.onMapMarkerClicked
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.native.toRavenString
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** The map sample, headless, in its own 1100 by 720 window: its tiles, each button, a marker's click, its labels. */
class MapSampleTest {
    private fun RavenTestScope.map(): Rid = onNodeWithTag("map").fetchWidget()

    private fun RavenTestScope.label(tag: String): String = Rlabel_get_text(onNodeWithTag(tag).fetchWidget()).toRavenString()

    /** Draws frames until [done], or fails after five seconds: tiles are drawn on other threads, flights take frames. */
    private fun RavenTestScope.waitUntil(what: String, done: () -> Boolean) {
        repeat(1000) {
            if (done()) return
            frame()
            usleep(5_000u)
        }
        fail("timed out waiting for $what")
    }

    private fun RavenTestScope.at(place: Triple<Double, Double, Double>): Boolean {
        val shown = label("place")
        return shown == place(place.first, place.second, place.third) && abs(Rmap_view_get_zoom(map()) - place.third) < 1e-6
    }

    @Test
    fun theWorldIsReadFromRavensExampleAndItsLandIsWhereItShouldBe() {
        val world = World.read("$EXAMPLE_DIR/world.h")
        assertTrue(world.land(2.35, 48.85) > 0.99, "Paris is on land")
        assertTrue(world.land(-30.0, 30.0) < 0.01, "the middle of the Atlantic isn't")
        assertTrue(world.land(51.0, 42.0) < 0.5, "the Caspian Sea is a hole in Eurasia")
        val tile = png(world.drawTile(2, 2, 1), TileSize, TileSize)
        assertEquals(listOf(0x89, 0x50, 0x4E, 0x47), tile.take(4).map { it.toInt() and 0xFF }, "a PNG")
    }

    @Test
    fun theDrawnTilesAreShownAndCounted() = runRavenTest {
        setApplicationContent { MapApp({}) }
        val map = map()
        assertEquals(Cities.size, Rmap_view_get_marker_count(map))
        assertEquals(place(25.0, 10.0, 2.0), label("place"))
        // Raven decodes each PNG: a tile shown is one it could read.
        waitUntil("a tile drawn and shown") { listOf(1 to 1, 2 to 1, 1 to 2, 2 to 2).any { (x, y) -> Rmap_view_get_tile_state(map, 2, x, y) == R_MAP_TILE_LOADED } }
        waitUntil("the status counting them") { !label("status").startsWith("tiles asked 0 ") && !label("status").endsWith("in memory 0.0 MB") }
        assertTrue(Regex("tiles asked \\d+   cancelled \\d+   in memory \\d+\\.\\d MB").matches(label("status")), label("status"))
    }

    @Test
    fun theButtonsFlyToTheirPlacesAndZoom() = runRavenTest {
        setApplicationContent { MapApp({}) }
        onNodeWithTag("europe").performClick()
        waitUntil("Europe") { at(EuropePlace) }
        onNodeWithTag("in").performClick()
        waitUntil("a zoom in") { at(Triple(EuropePlace.first, EuropePlace.second, 5.0)) }
        // (a click during a flight starts from the zoom shown then, as the C example's does: one at a time)
        onNodeWithTag("out").performClick()
        waitUntil("a zoom out") { at(EuropePlace) }
        onNodeWithTag("out").performClick()
        waitUntil("another") { abs(Rmap_view_get_zoom(map()) - 3.0) < 1e-6 }
        onNodeWithTag("asia").performClick()
        waitUntil("Asia") { at(AsiaPlace) }
        onNodeWithTag("americas").performClick()
        waitUntil("the Americas") { at(AmericasPlace) }
        onNodeWithTag("world").performClick()
        waitUntil("the world") { at(WorldPlace) }
    }

    @Test
    fun aMarkersClickFliesToItsCity() = runRavenTest {
        setApplicationContent { MapApp({}) }
        val node = onNodeWithTag("map").fetchNode()
        // Raven numbers the markers from 1 in the order they are added: the cities' order.
        val tokyo = Cities.indexOfFirst { it.name == "Tokyo" } + 1
        onMapMarkerClicked.invoke(node.widget, tokyo, node.callbackUserData)
        waitUntil("Tokyo") { at(Triple(35.6762, 139.6503, 6.0)) }
    }

    @Test
    fun theLabelsAreWrittenAsTheCExampleWritesThem() {
        assertEquals("48.8566° N   2.3522° E   zoom 6.00", place(48.8566, 2.3522, 6.0))
        assertEquals("33.8688° S   151.2093° E   zoom 2.50", place(-33.8688, 151.2093, 2.5))
        assertEquals("tiles asked 12   cancelled 3   in memory 1.5 MB", status(12, 3, 1572864))
    }
}
