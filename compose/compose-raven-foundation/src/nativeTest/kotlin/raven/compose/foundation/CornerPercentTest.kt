@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rborder_get_corner_radius
import raven.cinterop.Rid
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** RoundedCornerShape's percentages, resolved at the size drawn and again as it changes. */
class CornerPercentTest {
    private fun corners(widget: Rid): List<Float> = memScoped {
        val values = List(4) { alloc<FloatVar>() }
        Rborder_get_corner_radius(widget, values[0].ptr, values[1].ptr, values[2].ptr, values[3].ptr)
        values.map { it.value }
    }

    @Test
    fun aPercentageFollowsTheSurfacesSizeAndADecorations() = runRavenTest {
        var tall by mutableStateOf(40.dp)
        setContent {
            Surface(Modifier.size(100.dp, tall).testTag("surface"), shape = RoundedCornerShape(25)) {}
            Box(Modifier.testTag("box").background(Color.Red, RoundedCornerShape(topStartPercent = 10)).size(60.dp, 30.dp)) {}
        }
        waitForIdle()
        assertEquals(List(4) { 10f }, corners(onNodeWithTag("surface").fetchWidget()), "a quarter of the shorter side")
        assertEquals(listOf(3f, 0f, 0f, 0f), corners(onNodeWithTag("box").fetchNode().decorationWidgets.single()))
        tall = 80.dp
        waitForIdle()
        frame()
        assertEquals(List(4) { 20f }, corners(onNodeWithTag("surface").fetchWidget()), "again at the new size")
    }
}
