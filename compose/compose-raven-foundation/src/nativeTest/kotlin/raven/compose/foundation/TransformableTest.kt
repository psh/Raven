@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import kotlinx.coroutines.runBlocking
import raven.cinterop.R_FALSE
import raven.cinterop.R_KEY_LEFT_CTRL
import raven.cinterop.R_MOD_CTRL
import raven.cinterop.R_TRUE
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_key
import raven.compose.foundation.gestures.TransformableState
import raven.compose.foundation.gestures.panBy
import raven.compose.foundation.gestures.transformable
import raven.compose.foundation.gestures.zoomBy
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.VerticalScroll
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.pinch
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** transformable: Raven's gestures and Ctrl with the wheel zooming, panning and rotating a state. */
class TransformableTest {
    private var zoom = 1f
    private var pan = Offset.Zero
    private var rotation = 0f
    private val state = TransformableState { z, p, r ->
        zoom *= z
        pan += p
        rotation += r
    }

    private fun RavenTestScope.box(lock: Boolean = false, inside: @androidx.compose.runtime.Composable () -> Unit = {}) = setContent {
        Box(Modifier.size(300.dp).testTag("box").transformable(state, lockRotationOnZoomPan = lock)) { inside() }
    }

    @Test
    fun aTouchPinchZooms() = runRavenTest {
        box()
        onNodeWithTag("box").performTouchInput { pinch(Offset(140f, 150f), Offset(90f, 150f), Offset(160f, 150f), Offset(210f, 150f)) }
        assertTrue(zoom > 2.5f, "zoomed by $zoom")
        assertFalse(state.isTransformInProgress)
    }

    @Test
    fun aTrackpadPinchZoomsTurnsAndPans() = runRavenTest {
        box()
        onNodeWithTag("box").performTrackpadInput { pinch(2f) }
        assertEquals(2f, zoom, 0.01f)
        onNodeWithTag("box").performTrackpadInput { rotate(30f) }
        assertEquals(30f, rotation, 0.01f)
        onNodeWithTag("box").performTrackpadInput { pan(Offset(20f, 10f)) }
        assertEquals(20f, pan.x, 0.01f)
        assertEquals(10f, pan.y, 0.01f)
    }

    @Test
    fun lockRotationOnZoomPanKeepsAZoomFromTurning() = runRavenTest {
        box(lock = true)
        // A gesture that zooms first, then turns: no rotation.
        onNodeWithTag("box").performTrackpadInput {
            pinch(1.5f, steps = 2)
            rotate(40f)
        }
        assertEquals(40f, rotation, 0.01f, "a gesture of its own that only turns still turns")
        rotation = 0f
        zoom = 1f
        onNodeWithTag("box").performTrackpadInput { pinch(1.5f) }
        assertEquals(0f, rotation)
        assertTrue(zoom > 1.4f)
    }

    @Test
    fun ctrlWithTheWheelZooms() = runRavenTest {
        box()
        val window = Rwidget_get_window(onNodeWithTag("box").fetchWidget())
        Rwindow_inject_key(window, R_KEY_LEFT_CTRL, R_TRUE, R_MOD_CTRL)
        onNodeWithTag("box").performMouseInput {
            moveTo(center)
            scroll(-3f)
        }
        Rwindow_inject_key(window, R_KEY_LEFT_CTRL, R_FALSE, 0u)
        assertTrue(zoom > 1.2f, "zoomed in by $zoom")
    }

    @Test
    fun aScrollBoxInsideKeepsItsOwnPinchAndTheStateTransformsInCode() = runRavenTest {
        box { VerticalScroll(Modifier.size(200.dp).testTag("scroll")) { Box(Modifier.size(200.dp, 800.dp)) {} } }
        onNodeWithTag("scroll").performTrackpadInput { pinch(2f) }
        assertEquals(1f, zoom, "left to the scroll box")
        runBlocking {
            state.zoomBy(3f)
            state.panBy(Offset(5f, 0f))
        }
        assertEquals(3f, zoom)
        assertEquals(5f, pan.x)
    }
}
