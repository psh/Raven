package raven.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.posix.getpid
import platform.posix.remove
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwindow_get_position
import raven.cinterop.Rwindow_get_remember
import raven.cinterop.Rwindow_get_size
import raven.cinterop.Rwindow_is_maximized
import raven.cinterop.Rwindow_maximize
import raven.cinterop.Rwindow_set_position
import raven.cinterop.Rwindow_set_size
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.native.toRavenString
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** RememberedState, rememberStoredString and Window(remember), across launches of a headless Raven. */
class RememberedStateTest {
    private val file = "/tmp/compose-raven-state-${getpid()}.ini"

    @AfterTest
    fun forget() {
        remove(file)
        remove("$file.tmp")
    }

    /**
     * A launch: Raven starts, its state file is [file] (a headless run has none of its own), then
     * [content] is composed. Raven writes the file when it shuts down.
     */
    private fun launch(content: @Composable () -> Unit, block: RavenHost.() -> Unit = {}) {
        var ready by mutableStateOf(false)
        withHost({ if (ready) content() }) {
            RememberedState.path = file
            ready = true
            runUntilIdle()
            block()
        }
    }

    private fun sizeOf(window: Rid): Pair<Int, Int> = memScoped {
        val width = alloc<IntVar>()
        val height = alloc<IntVar>()
        Rwindow_get_size(window, width.ptr, height.ptr)
        width.value to height.value
    }

    private fun positionOf(window: Rid): Pair<Int, Int> = memScoped {
        val x = alloc<IntVar>()
        val y = alloc<IntVar>()
        Rwindow_get_position(window, x.ptr, y.ptr)
        x.value to y.value
    }

    @Test
    fun valuesAreKeptBetweenLaunches() {
        launch({ Window(onCloseRequest = {}) {} }) {
            assertEquals(file, RememberedState.path)
            assertEquals("none", RememberedState.getString("last file", "none"))
            RememberedState.setString("last file", "/home/notes.md")
            RememberedState.setString("gone", "soon")
            RememberedState.setString("gone", null)
            assertTrue(RememberedState.save())
        }
        launch({ Window(onCloseRequest = {}) {} }) {
            assertEquals("/home/notes.md", RememberedState.getString("last file"))
            assertEquals(null, RememberedState.getString("gone"))
            RememberedState.clear()
            assertEquals(null, RememberedState.getString("last file"))
        }
    }

    @Test
    fun aStoredStringIsReadAndWritten() {
        launch({
            Window(onCloseRequest = {}) {
                var query by rememberStoredString("query", "")
                if (query.isEmpty()) query = "raven"
            }
        })
        var seen = ""
        launch({
            Window(onCloseRequest = {}) {
                val query by rememberStoredString("query", "")
                seen = query
            }
        })
        assertEquals("raven", seen)
    }

    @Test
    fun aRememberedWindowComesBackAsTheUserLeftIt() {
        launch({ Window(onCloseRequest = {}, state = WindowState(size = DpSize(500.dp, 400.dp)), remember = "main") {} }) {
            val window = windows.single().window
            assertEquals("main", Rwindow_get_remember(window).toRavenString())
            // As the user would.
            Rwindow_set_position(window, 120, 140)
            Rwindow_set_size(window, 900, 650)
            runUntilIdle()
        }
        val state = WindowState(size = DpSize(500.dp, 400.dp))
        launch({ Window(onCloseRequest = {}, state = state, remember = "main") {} }) {
            val window = windows.single().window
            assertEquals(900 to 650, sizeOf(window), "the size the user left, not the first launch's")
            assertEquals(120 to 140, positionOf(window))
            assertEquals(DpSize(900.dp, 650.dp), state.size, "in the state")
            assertEquals(WindowPosition(120.dp, 140.dp), state.position)
            Rwindow_maximize(window)
            runUntilIdle()
        }
        val maximized = WindowState(size = DpSize(500.dp, 400.dp))
        launch({ Window(onCloseRequest = {}, state = maximized, remember = "main") {} }) {
            assertEquals(R_TRUE, Rwindow_is_maximized(windows.single().window))
            assertEquals(WindowPlacement.Maximized, maximized.placement)
        }
        // Another key: left alone.
        val other = WindowState(size = DpSize(500.dp, 400.dp))
        launch({ Window(onCloseRequest = {}, state = other, remember = "other") {} }) {
            assertEquals(500 to 400, sizeOf(windows.single().window))
        }
    }
}
