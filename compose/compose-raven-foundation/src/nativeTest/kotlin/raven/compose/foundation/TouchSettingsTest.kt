package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import raven.cinterop.RTouchSettings
import raven.cinterop.R_FALSE
import raven.cinterop.R_TOUCH_MODE_AUTO
import raven.cinterop.R_TOUCH_MODE_NONE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rtouch_get_settings
import raven.cinterop.Rwidget_get_pen_mouse
import raven.cinterop.Rwidget_get_touch_gestures
import raven.cinterop.Rwidget_get_touch_mode
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_advance_touch
import raven.cinterop.Rwindow_get_touch_settings
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.VerticalScroll
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.Window
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.TouchMode
import raven.compose.ui.input.pointer.TouchSettings
import raven.compose.ui.input.pointer.setTouchSettings
import raven.compose.ui.input.pointer.touchBehavior
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Touch, pen and trackpad settings, and trackpad scrolling in the harness (0427). */
class TouchSettingsTest {
    private data class Read(val mouseEmulation: Int, val slop: Float, val inertia: Int, val penMouse: Int, val minTouchSize: Float)

    private fun read(fill: (kotlinx.cinterop.CPointer<RTouchSettings>) -> Unit): Read = memScoped {
        val settings = alloc<RTouchSettings>()
        fill(settings.ptr)
        Read(settings.mouse_emulation, settings.slop, settings.inertia, settings.pen_mouse_emulation, settings.min_touch_size)
    }

    private fun appSettings() = read { Rtouch_get_settings(it) }

    private fun windowSettings(window: Rid) = read { Rwindow_get_touch_settings(window, it) }

    @Test
    fun aWidgetsTouchBehaviourGoesWithItsModifier() = runRavenTest {
        var drawing by mutableStateOf(true)
        setContent {
            val modifier = if (drawing) Modifier.touchBehavior(TouchMode.None, twoFingerGestures = false, penAsMouse = false) else Modifier
            Box(Modifier.size(100.dp).testTag("canvas").then(modifier)) {}
        }
        val widget = onNodeWithTag("canvas").fetchWidget()
        assertEquals(R_TOUCH_MODE_NONE, Rwidget_get_touch_mode(widget))
        assertEquals(R_FALSE, Rwidget_get_touch_gestures(widget))
        assertEquals(R_FALSE, Rwidget_get_pen_mouse(widget))
        drawing = false
        waitForIdle()
        assertEquals(R_TOUCH_MODE_AUTO, Rwidget_get_touch_mode(widget), "Raven's defaults again")
        assertEquals(R_TRUE, Rwidget_get_touch_gestures(widget))
        assertEquals(R_TRUE, Rwidget_get_pen_mouse(widget))
    }

    @Test
    fun theAppsSettingsAndAWindowsOwn() = runRavenTest {
        var own by mutableStateOf<TouchSettings?>(TouchSettings(slop = 12.dp, inertia = false, minTouchSize = 40.dp))
        setApplicationContent { Window(onCloseRequest = {}, title = "Test", touchSettings = own) { Box(Modifier.testTag("x")) {} } }
        val window = Rwidget_get_window(onNodeWithTag("x").fetchWidget())
        val defaults = appSettings()
        assertEquals(Read(R_TRUE, 12f, R_FALSE, R_TRUE, 40f), windowSettings(window), "its own")

        setTouchSettings(TouchSettings(mouseEmulation = false, penAsMouse = false))
        try {
            assertEquals(Read(R_FALSE, 8f, R_TRUE, R_FALSE, defaults.minTouchSize), appSettings(), "the system's minimum touch size kept")
            assertEquals(12f, windowSettings(window).slop, "a window with its own keeps them")
            own = null
            waitForIdle()
            assertEquals(appSettings(), windowSettings(window), "and follows the app's without")
        } finally {
            setTouchSettings(null)
        }
        assertEquals(defaults, appSettings(), "null: Raven's defaults")
    }

    @Test
    fun settingsAreCheckedAndSetOnTheUiThread() {
        assertFailsWith<IllegalArgumentException> { TouchSettings(slop = (-1).dp) }
        assertFailsWith<IllegalArgumentException> { TouchSettings(pressureThreshold = 2f) }
        assertFailsWith<IllegalArgumentException> { TouchSettings(pressureCurve = 0f) }
        assertFailsWith<IllegalStateException> { setTouchSettings(null) }
    }

    private fun RavenTestScope.scrollingList(state: ScrollState, inertia: Boolean) = setApplicationContent {
        Window(onCloseRequest = {}, title = "Test", touchSettings = TouchSettings(inertia = inertia)) {
            VerticalScroll(Modifier.size(200.dp, 200.dp).testTag("list"), state = state) {
                Column { repeat(40) { Box(Modifier.fillMaxWidth().height(50.dp)) {} } }
            }
        }
    }

    /** Scrolls the list 120 units with two fingers, lifts them, and runs any coast to its end on Raven's touch clock. */
    private fun RavenTestScope.flick() {
        val window = Rwidget_get_window(onNodeWithTag("list").fetchWidget())
        onNodeWithTag("list").performTrackpadInput {
            scroll(Offset(0f, -120f), steps = 6)
            Rwindow_advance_touch(window, 5.0)
        }
    }

    @Test
    fun twoFingersOnATrackpadScrollAndAFlickGoesOn() = runRavenTest {
        val state = ScrollState(0)
        scrollingList(state, inertia = true)
        flick()
        assertTrue(state.value > 120, "kept going past the fingers' 120: ${state.value}")
    }

    @Test
    fun withoutInertiaItStopsWithTheFingers() = runRavenTest {
        val state = ScrollState(0)
        scrollingList(state, inertia = false)
        flick()
        assertEquals(120, state.value, "the window's settings have no inertia")
    }
}
