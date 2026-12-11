package raven.compose.foundation

import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.WindowInsets
import raven.compose.foundation.layout.WindowInsetsSides
import raven.compose.foundation.layout.add
import raven.compose.foundation.layout.asPaddingValues
import raven.compose.foundation.layout.exclude
import raven.compose.foundation.layout.ime
import raven.compose.foundation.layout.only
import raven.compose.foundation.layout.safeDrawing
import raven.compose.foundation.layout.safeDrawingPadding
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.statusBars
import raven.compose.foundation.layout.union
import raven.compose.foundation.layout.windowInsetsPadding
import raven.compose.foundation.layout.windowInsetsTopHeight
import raven.compose.foundation.layout.width
import raven.compose.ui.Modifier
import raven.compose.ui.PaddingValues
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.Density
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** Compose's insets, every system inset zero as on desktop Compose (spec section 6, Window insets). */
class WindowInsetsTest {
    private val density = Density(1f)
    private fun WindowInsets.padding(direction: LayoutDirection = LayoutDirection.Ltr) = asPaddingValues(density, direction)

    @Test
    fun theSystemInsetsAreZero() {
        for (insets in listOf(WindowInsets.safeDrawing, WindowInsets.statusBars, WindowInsets.ime)) {
            assertEquals(PaddingValues(0.dp), insets.padding())
        }
    }

    @Test
    fun anAppsOwnInsetsCombineSideBySide() {
        val insets = WindowInsets(left = 10.dp, top = 5.dp, right = 2.dp, bottom = 1.dp)
        assertEquals(PaddingValues(10.dp, 5.dp, 2.dp, 1.dp), insets.padding())
        assertEquals(PaddingValues(start = 2.dp, top = 5.dp, end = 10.dp, bottom = 1.dp), insets.padding(LayoutDirection.Rtl), "the left inset is the end right to left")
        assertEquals(PaddingValues(start = 10.dp, end = 2.dp), insets.only(WindowInsetsSides.Horizontal).padding())
        assertEquals(PaddingValues(top = 5.dp), insets.only(WindowInsetsSides.Top).padding())
        assertEquals(PaddingValues(start = 0.dp, end = 10.dp), insets.only(WindowInsetsSides.Left).padding(LayoutDirection.Rtl), "left stays left")
        assertEquals(PaddingValues(20.dp, 10.dp, 4.dp, 2.dp), insets.add(insets).padding())
        assertEquals(PaddingValues(10.dp, 6.dp, 2.dp, 1.dp), insets.union(WindowInsets(top = 6.dp)).padding())
        assertEquals(PaddingValues(7.dp, 0.dp, 2.dp, 1.dp), insets.exclude(WindowInsets(left = 3.dp, top = 9.dp)).padding(), "never below zero")
    }

    @Test
    fun paddingByInsetsPadsByThemAndTheSystemsByNothing() = runRavenTest {
        setContent {
            Column(Modifier.testTag("column")) {
                Box(Modifier.windowInsetsPadding(WindowInsets(left = 12.dp, top = 8.dp)).size(10.dp).testTag("own")) {}
                Box(Modifier.safeDrawingPadding().size(10.dp).testTag("system")) {}
                Box(Modifier.windowInsetsTopHeight(WindowInsets(top = 24.dp)).width(5.dp).testTag("spacer")) {}
            }
        }
        val column = widgetRect(onNodeWithTag("column").fetchWidget())
        val own = widgetRect(onNodeWithTag("own").fetchWidget())
        assertEquals(column.x + 12f to column.y + 8f, own.x to own.y)
        assertEquals(column.x, widgetRect(onNodeWithTag("system").fetchWidget()).x)
        assertEquals(24f, widgetRect(onNodeWithTag("spacer").fetchWidget()).height)
    }
}
