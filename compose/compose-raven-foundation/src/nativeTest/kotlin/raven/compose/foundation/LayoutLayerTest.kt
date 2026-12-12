package raven.compose.foundation

import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.IntrinsicSize
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxHeight
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.layout.layout
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Modifier.layout as a layout layer, and IntrinsicSize (spec section 6, Measuring). */
class LayoutLayerTest {
    private fun RavenTestScope.rect(tag: String) = widgetRect(onNodeWithTag(tag).fetchWidget())

    @Test
    fun aLayerOffsetsItsContentByItsMeasuredSize() = runRavenTest {
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height * 2) { placeable.place(0, placeable.height) }
                    }.size(50.dp, 20.dp).testTag("me"),
                ) {}
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        val top = rect("top").y + 10f
        assertEquals(top + 20f, rect("me").y, "placed below its own height")
        assertEquals(top + 40f, rect("below").y, "the layer twice as tall")
        assertEquals(50f, rect("me").width)
    }

    @Test
    fun aLayerForcesItsSize() = runRavenTest {
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(Modifier.layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(100, 30) { placeable.place(0, 0) }
                }.size(50.dp, 20.dp)) {}
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        assertEquals(rect("top").y + 10f + 30f, rect("below").y)
    }

    @Test
    fun aLayerPadsByAFractionOfItsContent() = runRavenTest {
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(
                    Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val pad = placeable.width / 10
                        layout(placeable.width + 2 * pad, placeable.height + 2 * pad) { placeable.place(pad, pad) }
                    }.size(100.dp, 50.dp).testTag("me"),
                ) {}
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        val top = rect("top")
        assertEquals(top.x + 10f, rect("me").x)
        assertEquals(top.y + 10f + 10f, rect("me").y)
        assertEquals(top.y + 10f + 70f, rect("below").y)
    }

    @Test
    fun aLayerMixesWithDecorations() = runRavenTest {
        setContent {
            Column {
                Box(Modifier.testTag("top").size(10.dp)) {}
                Box(
                    Modifier.background(Color.Red).layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height + 10) { placeable.place(0, 10) }
                    }.padding(5.dp).size(40.dp).testTag("me"),
                ) {}
                Box(Modifier.testTag("below").size(10.dp)) {}
            }
        }
        assertEquals(2, onNodeWithTag("me").fetchNode().decorationWidgets.size, "a background and the layout layer")
        val top = rect("top").y + 10f
        assertEquals(top + 10f + 5f, rect("me").y, "the padding inside the layer")
        assertEquals(top + 10f + 50f, rect("below").y)
    }

    @Test
    fun anIntrinsicHeightRowIsAsTallAsItsTallestChild() = runRavenTest {
        setContent {
            Box(Modifier.height(300.dp)) {
                Row(Modifier.fillMaxHeight().height(IntrinsicSize.Min).testTag("row")) {
                    Text("short", Modifier.testTag("short"))
                    VerticalDivider(Modifier.fillMaxHeight().testTag("divider"), thickness = 2.dp)
                    Text("one\ntwo\nthree", Modifier.testTag("tall"))
                }
            }
        }
        val row = rect("row")
        val tall = rect("tall")
        assertTrue(row.height < 300f, "not stretched: ${row.height}")
        assertEquals(tall.height, row.height, "as tall as the taller text")
        assertTrue(rect("short").height < tall.height)
        assertEquals(row.height, rect("divider").height, "the divider fills it")
    }

    @Test
    fun aLayerLaidOutAtTheMaximumFillsWhatItIsGiven() = runRavenTest {
        setContent {
            Box(Modifier.size(200.dp, 100.dp).testTag("box")) {
                Box(
                    Modifier.fillMaxSize().layout { measurable, constraints ->
                        val placeable = measurable.measure(raven.compose.ui.layout.Constraints.fixed(20, 20))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(constraints.maxWidth / 2 - 10, constraints.maxHeight / 2 - 10)
                        }
                    }.testTag("dot"),
                ) {}
            }
        }
        val box = rect("box")
        val dot = rect("dot")
        assertEquals(20f, dot.width)
        assertEquals(box.x + 90f, dot.x, "placed by the size it was given")
        assertEquals(box.y + 40f, dot.y)
    }
}
