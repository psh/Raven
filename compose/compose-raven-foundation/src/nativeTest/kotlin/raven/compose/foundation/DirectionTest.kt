@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.CompositionLocalProvider
import raven.cinterop.R_DIRECTION_LTR
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.Rwidget_get_direction
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.ui.AbsoluteAlignment
import raven.compose.ui.Alignment
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.LocaleDirection
import raven.compose.ui.Modifier
import raven.compose.ui.RavenLocale
import raven.compose.ui.absolutePadding
import raven.compose.ui.layout.Layout
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Right to left: Raven's mirror, absolute alignment and padding, overrides and RavenLocale. */
class DirectionTest {
    /** [tag]'s left edge in the 300 dp wide parent tagged "parent". */
    private fun RavenTestScope.left(tag: String): Float =
        widgetRect(onNodeWithTag(tag).fetchWidget()).x - widgetRect(onNodeWithTag("parent").fetchWidget()).x

    private fun RavenTestScope.content(direction: LayoutDirection) = setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            Column(Modifier.size(300.dp, 300.dp).testTag("parent")) {
                Row(Modifier.fillMaxWidth().testTag("row")) {
                    Box(Modifier.size(40.dp).testTag("first")) {}
                    Box(Modifier.size(40.dp).testTag("second")) {}
                }
                Box(Modifier.size(40.dp).align(Alignment.End).testTag("end")) {}
                Box(Modifier.size(40.dp).align(AbsoluteAlignment.Left).testTag("left")) {}
                Box(Modifier.padding(start = 10.dp).size(40.dp).testTag("start10")) {}
                Box(Modifier.absolutePadding(left = 10.dp).size(40.dp).align(AbsoluteAlignment.Left).testTag("left10")) {}
            }
        }
    }

    @Test
    fun leftToRight() = runRavenTest {
        content(LayoutDirection.Ltr)
        assertEquals(0f, left("first"))
        assertEquals(40f, left("second"))
        assertEquals(260f, left("end"))
        assertEquals(0f, left("left"))
        assertEquals(10f, left("start10"))
        assertEquals(10f, left("left10"))
    }

    @Test
    fun rightToLeftMirrorsAllButTheAbsolute() = runRavenTest {
        content(LayoutDirection.Rtl)
        assertEquals(260f, left("first"), "a Row starts at the right")
        assertEquals(220f, left("second"))
        assertEquals(0f, left("end"), "End is the left")
        assertEquals(0f, left("left"), "AbsoluteAlignment.Left stays left")
        assertEquals(250f, left("start10"), "padding at the start, the right")
        assertEquals(10f, left("left10"), "absolutePadding stays left")
        assertEquals(R_DIRECTION_RTL, Rwidget_get_direction(onNodeWithTag("parent").fetchWidget()))
    }

    @Test
    fun anOverriddenSubtreeAndPlaceAgainstPlaceRelative() = runRavenTest {
        setContent {
            Column(Modifier.size(300.dp).testTag("outer")) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Layout(
                        {
                            Box(Modifier.size(40.dp).testTag("relative")) {}
                            Box(Modifier.size(40.dp).testTag("absolute")) {}
                        },
                        Modifier.size(300.dp, 100.dp).testTag("parent"),
                    ) { measurables, constraints ->
                        val (r, a) = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            r.placeRelative(10, 0)
                            a.place(10, 50)
                        }
                    }
                }
            }
        }
        assertEquals(R_DIRECTION_LTR, Rwidget_get_direction(onNodeWithTag("outer").fetchWidget()))
        assertEquals(R_DIRECTION_RTL, Rwidget_get_direction(onNodeWithTag("parent").fetchWidget()))
        assertEquals(250f, left("relative"), "placeRelative follows the mirror")
        assertEquals(10f, left("absolute"), "place doesn't")
    }

    @Test
    fun ravenLocaleSetsTheWindowsDirection() = runRavenTest {
        var seen: LayoutDirection? = null
        setContent {
            seen = LocalLayoutDirection.current
            Row(Modifier.size(300.dp, 50.dp).testTag("parent")) { Box(Modifier.size(40.dp).testTag("first")) {} }
        }
        assertEquals(LayoutDirection.Ltr, seen)
        // Raven keeps the windows' direction past Rshutdown: set back before the test ends.
        try {
            RavenLocale.layoutDirection = LocaleDirection.Rtl
            waitForIdle()
            assertEquals(LayoutDirection.Rtl, seen)
            assertEquals(260f, left("first"))
        } finally {
            RavenLocale.layoutDirection = LocaleDirection.Auto
        }
    }
}
