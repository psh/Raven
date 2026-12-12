@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.R_COLOR_PANEL
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.R_TRUE
import raven.cinterop.Rborder_get_shadow
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_accessible_role
import raven.cinterop.Rwidget_get_color
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_is_focused
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.fillMaxWidth
import raven.compose.foundation.layout.height
import raven.compose.foundation.layout.padding
import raven.compose.foundation.layout.size
import raven.compose.foundation.layout.width
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.RenderTransformElement
import raven.compose.ui.composed
import raven.compose.ui.drawBehind
import raven.compose.ui.geometry.Size
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.graphicsLayer
import raven.compose.ui.graphics.ravenColor
import raven.compose.ui.scale
import raven.compose.ui.shadow
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Modifiers that draw, in decorations around the composable's own widget (spec section 6). */
class DecorationsTest {
    private fun panelColor(widget: Rid): Color = ravenColor { r, g, b, a -> Rwidget_get_color(widget, R_COLOR_PANEL, r, g, b, a) }

    private fun RavenTestScope.decorations(tag: String): List<Rid> = onNodeWithTag(tag).fetchNode().decorationWidgets

    @Test
    fun aBackgroundIsAHiddenBorderAroundTheOwnWidget() = runRavenTest {
        setContent { Box(Modifier.size(40.dp).testTag("box").background(Color.Red)) {} }
        val own = onNodeWithTag("box").fetchWidget()
        val decoration = decorations("box").single()
        assertEquals(decoration, Rwidget_get_parent(own))
        assertEquals(Color.Red, panelColor(decoration))
        assertEquals(R_ROLE_NONE, Rwidget_get_accessible_role(decoration), "screen readers see through it")
        onAllNodesWithTag("box").assertCountEquals(1)
    }

    @Test
    fun aChainThatDrawsNothingHasNoDecoration() = runRavenTest {
        setContent { Box(Modifier.size(40.dp).padding(4.dp).testTag("box")) {} }
        assertEquals(emptyList(), decorations("box"))
    }

    @Test
    fun paddingAfterABackgroundIsInsideItAndPaddingBeforeIsOutside() = runRavenTest {
        setContent {
            Column(Modifier.testTag("column")) {
                Box(Modifier.testTag("inside").background(Color.Red).padding(16.dp).size(20.dp)) {}
                Box(Modifier.testTag("outside").padding(16.dp).background(Color.Red).size(20.dp)) {}
            }
        }
        val column = widgetRect(onNodeWithTag("column").fetchWidget())
        val inside = widgetRect(decorations("inside").single())
        assertEquals(52f, inside.width, "the background covers the padding")
        assertEquals(inside.x + 16f, widgetRect(onNodeWithTag("inside").fetchWidget()).x)
        val outside = widgetRect(decorations("outside").single())
        assertEquals(20f, outside.width, "the background is inside the padding")
        assertEquals(column.x + 16f, outside.x)
    }

    @Test
    fun aSizeBeforeOrAfterABackgroundLooksAlike() = runRavenTest {
        setContent {
            Column {
                Box(Modifier.testTag("before").size(48.dp).background(Color.Red)) {}
                Box(Modifier.testTag("after").background(Color.Red).size(48.dp)) {}
            }
        }
        for (tag in listOf("before", "after")) {
            val rect = widgetRect(decorations(tag).single())
            assertEquals(48f to 48f, rect.width to rect.height, tag)
        }
    }

    @Test
    fun theParentsPlacementGoesToTheOutermostLayerWhereverItIs() = runRavenTest {
        setContent {
            Column(Modifier.width(200.dp)) {
                Box(Modifier.testTag("wide").background(Color.Red).fillMaxWidth().height(10.dp)) {}
            }
        }
        assertEquals(200f, widgetRect(decorations("wide").single()).width)
    }

    @Test
    fun aClickableBeforeABackgroundTakesClicksInItsPadding() = runRavenTest {
        var clicks = 0
        setContent { Box(Modifier.testTag("button").clickable { clicks++ }.background(Color.Red).padding(16.dp).size(20.dp)) {} }
        // the outermost: the clickable's indication, around the background
        val outer = decorations("button").first()
        val rect = widgetRect(outer)
        val window = Rwidget_get_window(outer)
        Rwindow_inject_mouse_move(window, rect.x + 4f, rect.y + 4f)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
        assertEquals(1, clicks, "in the padding")
        onNodeWithTag("button").performClick()
        assertEquals(2, clicks, "a test's click on the node reaches it")
    }

    @Test
    fun aTextFieldKeepsItsWidgetTextAndFocusAsABackgroundComesAndGoes() = runRavenTest {
        var decorated by mutableStateOf(false)
        var text by mutableStateOf("")
        setContent {
            Column {
                TextField(text, { text = it }, Modifier.testTag("field").then(if (decorated) Modifier.background(Color.Red).padding(4.dp) else Modifier))
            }
        }
        onNodeWithTag("field").performTextInput("abc")
        val field = onNodeWithTag("field").fetchWidget()
        assertEquals(R_TRUE, Rwidget_is_focused(field))
        decorated = true
        waitForIdle()
        assertEquals(field, onNodeWithTag("field").fetchWidget())
        assertEquals(decorations("field").single(), Rwidget_get_parent(field))
        assertEquals(R_TRUE, Rwidget_is_focused(field), "still focused inside its decoration")
        assertEquals("abc", text)
        decorated = false
        waitForIdle()
        assertEquals(emptyList(), decorations("field"))
        assertEquals(R_TRUE, Rwidget_is_focused(field), "and back in its parent")
    }

    @Test
    fun aRemovedNodeTakesItsDecorationsWithIt() = runRavenTest {
        var shown by mutableStateOf(true)
        setContent { if (shown) Box(Modifier.testTag("box").background(Color.Red).border(1.dp, Color.Black).padding(2.dp).background(Color.Blue)) {} }
        val decorations = decorations("box")
        assertEquals(2, decorations.size)
        shown = false
        waitForIdle()
        decorations.forEach { assertEquals(R_FALSE, Rwidget_is_valid(it)) }
    }

    @Test
    fun drawBehindDrawsAtTheSizeOfItsPlace() = runRavenTest {
        val sizes = mutableListOf<Size>()
        setContent { Box(Modifier.drawBehind { sizes += size }.padding(5.dp).size(50.dp, 20.dp)) {} }
        assertTrue(sizes.isNotEmpty(), "it drew")
        assertEquals(Size(60f, 30f), sizes.last(), "behind the padding too")
    }

    @Test
    fun aShadowIsTheBordersApproximation() = runRavenTest {
        setContent { Box(Modifier.testTag("card").shadow(8.dp).background(Color.White).size(40.dp)) {} }
        val decoration = decorations("card").single()
        val shadow = memScoped {
            val values = List(3) { alloc<FloatVar>() }
            Rborder_get_shadow(decoration, values[0].ptr, values[1].ptr, values[2].ptr)
            values.map { it.value }
        }
        assertEquals(listOf(8f, 0f, 4f), shadow, "blur = elevation, down by half of it")
    }

    @Test
    fun scaleScalesAboutTheMiddleAndMultipliesAGraphicsLayers() = runRavenTest {
        setContent {
            Box(Modifier.size(100.dp, 40.dp).testTag("a").scale(2f)) {}
            Box(Modifier.size(100.dp, 40.dp).testTag("b").graphicsLayer(scaleX = 2f).scale(3f)) {}
        }
        assertEquals(RenderTransformElement(0f, 0f, 2f, 2f, 50f, 20f), onNodeWithTag("a").fetchNode().appliedRenderTransform)
        assertEquals(RenderTransformElement(0f, 0f, 6f, 3f, 50f, 20f), onNodeWithTag("b").fetchNode().appliedRenderTransform)
    }

    @Test
    fun composedRemembersAsTheComposableComposes() = runRavenTest {
        var made = 0
        var recompose by mutableStateOf(0)
        setContent {
            recompose
            Box(Modifier.size(10.dp).composed { val n = remember { made++ }; testTag("box$n") }) {}
        }
        recompose++
        waitForIdle()
        assertEquals(1, made, "remembered across recompositions")
        onNodeWithTag("box0").assertExists()
    }
}
