package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.layout.LayoutCoordinates
import raven.compose.ui.layout.boundsInRoot
import raven.compose.ui.layout.positionInRoot
import raven.compose.ui.layout.onGloballyPositioned
import raven.compose.ui.layout.onSizeChanged
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** onSizeChanged and onGloballyPositioned (spec section 6, Measuring). */
class OnPositionedTest {
    @Test
    fun aResizeIsReportedOnce() = runRavenTest {
        var wide by mutableStateOf(false)
        val sizes = mutableListOf<IntSize>()
        setContent { Box(Modifier.size(if (wide) 120.dp else 80.dp, 40.dp).onSizeChanged { sizes += it }) }
        assertEquals(listOf(IntSize(80, 40)), sizes, "once at first")
        wide = true
        waitForIdle()
        assertEquals(listOf(IntSize(80, 40), IntSize(120, 40)), sizes)
        waitForIdle()
        assertEquals(2, sizes.size, "not again while nothing changes")
    }

    @Test
    fun aMoveIsReportedOnlyToOnGloballyPositioned() = runRavenTest {
        var above by mutableStateOf(10.dp)
        val sizes = mutableListOf<IntSize>()
        val places = mutableListOf<Offset>()
        var last: LayoutCoordinates? = null
        setContent {
            Column(Modifier.padding(5.dp)) {
                Box(Modifier.width(10.dp).height(above))
                Box(Modifier.size(50.dp, 20.dp).onSizeChanged { sizes += it }.onGloballyPositioned { places += it.positionInRoot(); last = it })
            }
        }
        assertEquals(listOf(Offset(5f, 15f)), places)
        assertEquals(IntSize(50, 20), last!!.size)
        assertEquals(raven.compose.ui.geometry.Rect(5f, 15f, 55f, 35f), last!!.boundsInRoot())
        above = 30.dp
        waitForIdle()
        assertEquals(listOf(Offset(5f, 15f), Offset(5f, 35f)), places)
        assertEquals(1, sizes.size, "the size didn't change")
        assertTrue(last!!.isAttached)
    }

    @Test
    fun aNodeThatLeavesIsNoLongerRead() = runRavenTest {
        var shown by mutableStateOf(true)
        var wide by mutableStateOf(false)
        val sizes = mutableListOf<IntSize>()
        var coordinates: LayoutCoordinates? = null
        setContent {
            if (shown) Box(Modifier.size(if (wide) 60.dp else 30.dp).onSizeChanged { sizes += it }.onGloballyPositioned { coordinates = it })
        }
        assertEquals(1, sizes.size)
        shown = false
        waitForIdle()
        assertFalse(coordinates!!.isAttached)
        wide = true
        waitForIdle()
        assertEquals(1, sizes.size)
    }

    @Test
    fun sizesArePixelsThatTheDensityTurnsBackIntoDp() = runRavenTest {
        val sizes = mutableListOf<IntSize>()
        var asDp: raven.compose.ui.unit.Dp? = null
        try {
            setContent {
                val density = raven.compose.ui.platform.LocalDensity.current
                Box(Modifier.size(80.dp, 40.dp).onSizeChanged { sizes += it; asDp = with(density) { it.height.toDp() } })
            }
            raven.cinterop.Rset_ui_scale(2f)
            waitForIdle()
            waitForIdle()
            assertEquals(IntSize(160, 80), sizes.last(), "pixels at scale 2")
            assertEquals(40.dp, asDp, "the corpora's toDp() idiom gives dp back")
        } finally {
            raven.cinterop.Rset_ui_scale(1f)
        }
    }
}
