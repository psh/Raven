@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation.layout

import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rwidget_get_rect
import raven.compose.foundation.background
import raven.compose.ui.Alignment
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** `wrapContentSize` and `aspectRatio` as size layers (spec section 6, Layout, arrangements and sizes). */
class SizeLayersTest {
    /** [tag]'s own widget's bounds, relative to the widget tagged "parent". */
    private fun RavenTestScope.rect(tag: String): List<Float> = memScoped {
        fun read(t: String): List<Float> {
            val values = List(4) { alloc<FloatVar>() }
            Rwidget_get_rect(onNodeWithTag(t).fetchWidget(), values[0].ptr, values[1].ptr, values[2].ptr, values[3].ptr)
            return values.map { it.value }
        }
        val parent = read("parent")
        val r = read(tag)
        listOf(r[0] - parent[0], r[1] - parent[1], r[2], r[3])
    }

    @Test
    fun wrapContentSizeCentresAFixedSizeChildInAllTheRoom() = runRavenTest {
        setContent {
            Box(Modifier.size(300.dp, 200.dp).testTag("parent")) {
                Box(Modifier.fillMaxSize().wrapContentSize(Alignment.Center).size(60.dp, 40.dp).testTag("child"))
            }
        }
        assertEquals(listOf(120f, 80f, 60f, 40f), rect("child"))
        assertEquals(1, onNodeWithTag("child").fetchNode().decorationWidgets.size)
    }

    @Test
    fun wrapContentWidthPlacesAcrossOnly() = runRavenTest {
        setContent {
            Box(Modifier.size(300.dp, 200.dp).testTag("parent")) {
                Box(Modifier.fillMaxSize().wrapContentWidth(Alignment.End).width(60.dp).testTag("child"))
            }
        }
        assertEquals(listOf(240f, 0f, 60f, 200f), rect("child"))
    }

    @Test
    fun aspectRatioInAColumnTakesItsWidth() = runRavenTest {
        setContent {
            Column(Modifier.size(300.dp, 400.dp).testTag("parent")) {
                Box(Modifier.aspectRatio(2f).testTag("free"))
                Box(Modifier.width(100.dp).aspectRatio(2f).testTag("wide"))
                Box(Modifier.height(30.dp).aspectRatio(2f).testTag("tall"))
            }
        }
        assertEquals(listOf(0f, 0f, 300f, 150f), rect("free"))
        assertEquals(listOf(0f, 150f, 100f, 50f), rect("wide"))
        assertEquals(listOf(0f, 200f, 60f, 30f), rect("tall"))
    }

    @Test
    fun aspectRatioInARowTakesTheWidthLeft() = runRavenTest {
        setContent {
            Row(Modifier.size(300.dp, 400.dp).testTag("parent")) {
                Box(Modifier.size(100.dp).testTag("fixed"))
                Box(Modifier.aspectRatio(1f).testTag("square"))
            }
        }
        assertEquals(listOf(100f, 0f, 200f, 200f), rect("square"))
    }

    @Test
    fun aspectRatioFromTheHeightFirst() = runRavenTest {
        setContent {
            Row(Modifier.size(300.dp, 100.dp).testTag("parent")) {
                Box(Modifier.fillMaxHeight().aspectRatio(0.5f, matchHeightConstraintsFirst = true).testTag("tall"))
            }
        }
        assertEquals(listOf(0f, 0f, 50f, 100f), rect("tall"))
    }

    @Test
    fun aspectRatioInABox() = runRavenTest {
        setContent {
            Box(Modifier.size(300.dp, 400.dp).testTag("parent")) {
                Box(Modifier.aspectRatio(1.5f).testTag("card"))
            }
        }
        assertEquals(listOf(0f, 0f, 300f, 200f), rect("card"))
    }

    @Test
    fun sizeLayersMixWithDecorations() = runRavenTest {
        setContent {
            Column(Modifier.size(300.dp, 400.dp).testTag("parent")) {
                Box(Modifier.background(Color.Red).aspectRatio(1f).padding(8.dp).testTag("tile"))
            }
        }
        // the background, then the square, then the padding inside it: the own widget 8 in from each side
        assertEquals(listOf(8f, 8f, 284f, 284f), rect("tile"))
        assertEquals(2, onNodeWithTag("tile").fetchNode().decorationWidgets.size)
    }

    @Test
    fun aFractionAfterADecorationStillPlacesTheNode() = runRavenTest {
        setContent {
            Column(Modifier.size(300.dp, 100.dp).testTag("parent")) {
                Box(Modifier.background(Color.Red).fillMaxWidth(0.5f).height(10.dp).testTag("half"))
            }
        }
        assertEquals(150f, rect("half")[2])
    }
}
