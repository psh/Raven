@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_get_focused_widget
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.ui.Alignment
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Popup
import raven.compose.ui.PopupPositionProvider
import raven.compose.ui.PopupProperties
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.key.Key
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.WidgetRect
import raven.compose.ui.test.click
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

class PopupTest {
    private fun RavenTestScope.rect(tag: String): WidgetRect = widgetRect(onNodeWithTag(tag).fetchWidget())

    @Test
    fun aPopupIsAlignedInsideItsParent() = runRavenTest {
        var alignment by mutableStateOf(Alignment.TopStart)
        setContent {
            Box(Modifier.size(200.dp, 100.dp).testTag("parent")) {
                Popup(alignment = alignment, offset = IntOffset(5, 3)) { Box(Modifier.size(40.dp, 20.dp).testTag("content")) {} }
            }
        }
        val parent = rect("parent")
        assertEquals(parent.x + 5, rect("content").x)
        assertEquals(parent.y + 3, rect("content").y)
        alignment = Alignment.BottomEnd
        waitForIdle()
        assertEquals(parent.x + 200 - 40 + 5, rect("content").x)
        assertEquals(parent.y + 100 - 20 + 3, rect("content").y)
        alignment = Alignment.Center
        waitForIdle()
        assertEquals(parent.x + 80 + 5, rect("content").x)
    }

    @Test
    fun aCustomProviderPlacesIt() = runRavenTest {
        setContent {
            Box(Modifier.size(200.dp, 100.dp).testTag("parent")) {
                Popup(PopupPositionProvider { anchor, _, _, size -> IntOffset(anchor.right, anchor.bottom - size.height) }) {
                    Box(Modifier.size(40.dp, 20.dp).testTag("content")) {}
                }
            }
        }
        val parent = rect("parent")
        assertEquals(parent.x + 200, rect("content").x)
        assertEquals(parent.y + 80, rect("content").y)
    }

    @Test
    fun itFollowsAParentThatMovesAndContentThatGrows() = runRavenTest {
        var above by mutableStateOf(10)
        var wide by mutableStateOf(40)
        setContent {
            Column {
                Box(Modifier.size(10.dp, above.dp)) {}
                Box(Modifier.size(200.dp, 100.dp).testTag("parent")) {
                    Popup(alignment = Alignment.TopEnd) { Box(Modifier.size(wide.dp, 20.dp).testTag("content")) {} }
                }
            }
        }
        above = 60
        waitForIdle()
        assertEquals(rect("parent").y, rect("content").y)
        wide = 80
        waitForIdle()
        assertEquals(rect("parent").x + 200 - 80, rect("content").x)
    }

    @Test
    fun dismissingAsksTheAppAndThePopupStaysUntilItGoes() = runRavenTest {
        var shown by mutableStateOf(true)
        var properties by mutableStateOf(PopupProperties())
        val requests = mutableListOf<String>()
        setContent {
            Box(Modifier.size(300.dp, 200.dp).testTag("parent")) {
                if (shown) {
                    Popup(onDismissRequest = { requests += "dismiss" }, properties = properties) {
                        Box(Modifier.size(40.dp, 20.dp).testTag("content")) {}
                    }
                }
            }
        }
        onNodeWithTag("parent").performMouseInput { click(Offset(250f, 150f)) }
        assertEquals(listOf("dismiss"), requests)
        onNodeWithTag("content").assertExists()
        pressKey(Key.Escape)
        assertEquals(listOf("dismiss", "dismiss"), requests)
        properties = PopupProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        waitForIdle()
        pressKey(Key.Escape)
        onNodeWithTag("parent").performMouseInput { click(Offset(250f, 150f)) }
        assertEquals(2, requests.size)
        onNodeWithTag("content").assertExists()
        shown = false
        waitForIdle()
        onNodeWithTag("content").assertDoesNotExist()
    }

    @Test
    fun aFocusablePopupTakesTheFocusAndGivesItBack() = runRavenTest {
        var shown by mutableStateOf(false)
        setContent {
            Column {
                TextField("", {}, Modifier.testTag("outside"))
                if (shown) {
                    Popup(properties = PopupProperties(focusable = true)) { TextField("", {}, Modifier.testTag("inside")) }
                }
            }
        }
        onNodeWithTag("outside").performClick()
        val window = Rwidget_get_window(onNodeWithTag("outside").fetchWidget())
        shown = true
        waitForIdle()
        assertEquals(onNodeWithTag("inside").fetchWidget(), Rwindow_get_focused_widget(window))
        shown = false
        waitForIdle()
        assertEquals(onNodeWithTag("outside").fetchWidget(), Rwindow_get_focused_widget(window))
    }
}
