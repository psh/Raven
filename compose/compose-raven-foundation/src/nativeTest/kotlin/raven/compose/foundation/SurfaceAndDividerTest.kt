package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_COLOR_PANEL
import raven.cinterop.R_ROLE_BUTTON
import raven.cinterop.R_ROLE_CHECKBOX
import raven.cinterop.R_ROLE_TAB
import raven.cinterop.Rborder_get_corner_radius
import raven.cinterop.Rwidget_get_accessible_role
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_color
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Divider thickness and the clickable, selectable and toggleable Surfaces (spec section 6, Dividers and Surface). */
class SurfaceAndDividerTest {
    @Test
    fun aThickDividerIsThatThick() = runRavenTest {
        setContent {
            Column(Modifier.width(200.dp)) {
                HorizontalDivider(Modifier.testTag("thin"))
                HorizontalDivider(Modifier.testTag("thick"), thickness = 4.dp)
                HorizontalDivider(Modifier.testTag("hairline"), thickness = raven.compose.ui.unit.Dp.Hairline)
                Row(Modifier.height(50.dp)) { VerticalDivider(Modifier.testTag("upright"), thickness = 3.dp) }
            }
        }
        assertEquals(1f, widgetRect(onNodeWithTag("thin").fetchWidget()).height)
        val thick = widgetRect(onNodeWithTag("thick").fetchWidget())
        assertEquals(4f, thick.height)
        assertEquals(200f, thick.width)
        assertEquals(3f, widgetRect(onNodeWithTag("upright").fetchWidget()).width)
        assertEquals(1.dp, DividerDefaults.Thickness)
        assertEquals(1f, widgetRect(onNodeWithTag("hairline").fetchWidget()).height, "a hairline is Raven's one-unit line")
    }

    @Test
    fun aClickableSurfaceIsAButtonWithAShapedShade() = runRavenTest {
        var clicks = 0
        setContent {
            Surface(onClick = { clicks++ }, modifier = Modifier.size(100.dp, 40.dp).testTag("card"), shape = RoundedCornerShape(12.dp)) {
                Text("Open")
            }
        }
        val node = onNodeWithTag("card").fetchNode()
        assertEquals(R_ROLE_BUTTON, Rwidget_get_accessible_role(node.widget))
        onNodeWithTag("card").performClick()
        assertEquals(1, clicks)

        val shade = Rwidget_get_child(node.decorationWidgets.single(), 1)
        memScoped {
            val r = alloc<FloatVar>()
            val g = alloc<FloatVar>()
            val b = alloc<FloatVar>()
            val a = alloc<FloatVar>()
            Rborder_get_corner_radius(shade, r.ptr, g.ptr, b.ptr, a.ptr)
            assertEquals(12f, r.value, "the shade has the Surface's corners")
            onNodeWithTag("card").performMouseInput { moveTo(center) }
            waitForIdle()
            Rwidget_get_color(shade, R_COLOR_PANEL, r.ptr, g.ptr, b.ptr, a.ptr)
            assertTrue(a.value > 0f, "a shade while hovered")
        }
    }

    @Test
    fun aSelectedSurfaceIsATab() = runRavenTest {
        var chosen by mutableStateOf(0)
        setContent {
            Row {
                Surface(selected = chosen == 0, onClick = { chosen = 0 }, modifier = Modifier.size(60.dp, 30.dp).testTag("a")) { Text("A") }
                Surface(selected = chosen == 1, onClick = { chosen = 1 }, modifier = Modifier.size(60.dp, 30.dp).testTag("b")) { Text("B") }
            }
        }
        assertEquals(R_ROLE_TAB, Rwidget_get_accessible_role(onNodeWithTag("a").fetchWidget()))
        onNodeWithTag("a").assertIsSelected()
        onNodeWithTag("b").assertIsNotSelected()
        onNodeWithTag("b").performClick()
        onNodeWithTag("b").assertIsSelected()
        onNodeWithTag("a").assertIsNotSelected()
    }

    @Test
    fun aCheckedSurfaceToggles() = runRavenTest {
        var on by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        setContent {
            Surface(checked = on, onCheckedChange = { on = it }, enabled = enabled, modifier = Modifier.size(60.dp, 30.dp).testTag("t")) { Text("Wi-Fi") }
        }
        assertEquals(R_ROLE_CHECKBOX, Rwidget_get_accessible_role(onNodeWithTag("t").fetchWidget()))
        onNodeWithTag("t").assertIsOff()
        onNodeWithTag("t").performClick()
        onNodeWithTag("t").assertIsOn()
        enabled = false
        waitForIdle()
        onNodeWithTag("t").performClick()
        onNodeWithTag("t").assertIsOn()
    }
}
