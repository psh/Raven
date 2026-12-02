@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.Rwidget_get_desired_size
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.BoxWithConstraints
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.layout.Constraints
import raven.compose.ui.layout.Layout
import raven.compose.ui.layout.MeasurePolicy
import raven.compose.ui.layout.layoutId
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Layout with a MeasurePolicy, and BoxWithConstraints. */
class CustomLayoutTest {
    /** Where [tag] is in the Layout tagged "layout". */
    private fun RavenTestScope.place(tag: String): Pair<Float, Float> {
        val layout = widgetRect(onNodeWithTag("layout").fetchWidget())
        val child = widgetRect(onNodeWithTag(tag).fetchWidget())
        return (child.x - layout.x) to (child.y - layout.y)
    }

    /** Left to right, a new line when the width runs out; every other child 5 lower. */
    private val staggered = MeasurePolicy { measurables, constraints ->
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeables.sumOf { it.width }
        var x = 0
        var y = 0
        val places = placeables.mapIndexed { i, p ->
            if (x + p.width > width && x > 0) {
                x = 0
                y += 25
            }
            (x to y + (i % 2) * 5).also { x += p.width }
        }
        layout(width, y + 25) { placeables.forEachIndexed { i, p -> p.placeRelative(places[i].first, places[i].second) } }
    }

    @Test
    fun aStaggeredFlowOfFixedSizeChildren() = runRavenTest {
        setContent {
            Layout({ repeat(5) { Box(Modifier.size(40.dp, 20.dp).testTag("c$it")) {} } }, Modifier.width(100.dp).testTag("layout"), staggered)
        }
        assertEquals(0f to 0f, place("c0"))
        assertEquals(40f to 5f, place("c1"))
        assertEquals(0f to 25f, place("c2"), "a new line: 120 is past 100")
        assertEquals(40f to 30f, place("c3"))
        assertEquals(0f to 50f, place("c4"))
        // Measured unbounded: one line of the five (25 high, where three lines would be 75); the width is the modifier's.
        val (w, h) = memScoped {
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            Rwidget_get_desired_size(onNodeWithTag("layout").fetchWidget(), w.ptr, h.ptr)
            w.value to h.value
        }
        assertEquals(100f, w)
        assertEquals(25f, h)
    }

    @Test
    fun childrenAreFoundByLayoutIdAndBothPassesRun() = runRavenTest {
        val seen = mutableListOf<Constraints>()
        setContent {
            Layout(
                {
                    Box(Modifier.size(30.dp).layoutId("a").testTag("a")) {}
                    Box(Modifier.size(100.dp, 20.dp).layoutId("b").testTag("b")) {}
                },
                Modifier.size(200.dp, 100.dp).testTag("layout"),
            ) { measurables, constraints ->
                seen += constraints
                val a = measurables.first { it.layoutId == "a" }.measure(constraints)
                // Clamped into the bounds asked.
                val b = measurables.first { it.layoutId == "b" }.measure(Constraints(maxWidth = 60, maxHeight = 50))
                layout(constraints.constrainWidth(200), constraints.constrainHeight(100)) {
                    b.placeRelative(0, 0)
                    a.placeRelative(b.width, 10)
                }
            }
        }
        assertTrue(seen.any { !it.hasBoundedWidth }, "the measure pass, unbounded")
        assertTrue(seen.any { it == Constraints.fixed(200, 100) }, "the arrange pass, fixed to the rectangle: $seen")
        assertEquals(0f to 0f, place("b"))
        assertEquals(60f to 10f, place("a"))
        assertEquals(60f, widgetRect(onNodeWithTag("b").fetchWidget()).width, "100 clamped to 60")
    }

    @Test
    fun boxWithConstraintsSwitchesAcrossAWidth() = runRavenTest {
        var width by mutableStateOf(400.dp)
        setContent {
            BoxWithConstraints(Modifier.size(width, 100.dp)) {
                Text(if (maxWidth >= 300.dp) "wide" else "narrow")
            }
        }
        onNodeWithText("wide").assertExists()
        width = 200.dp
        waitForIdle()
        onNodeWithText("narrow").assertExists()
        onNodeWithText("wide").assertDoesNotExist()
    }
}
