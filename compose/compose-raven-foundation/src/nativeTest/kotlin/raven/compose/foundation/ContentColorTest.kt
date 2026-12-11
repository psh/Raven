@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.graphics.Color
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.theme.LocalContentColor
import raven.compose.ui.theme.RavenTheme
import raven.compose.ui.theme.providedContentColor
import kotlin.test.Test
import kotlin.test.assertEquals

/** The content colour: readable everywhere, colouring Text and Icon only where provided (spec section 6). */
class ContentColorTest {
    /** What was read at each place: the local, and the colour a Text or an Icon there is given. */
    private val seen = mutableMapOf<String, Pair<Color, Color>>()

    @Composable
    private fun Seen(place: String) {
        seen[place] = LocalContentColor.current to providedContentColor()
    }

    @Test
    fun itReadsAsAColourAndColoursOnlyWhereProvided() = runRavenTest {
        var theme = Color.Unspecified
        setContent {
            theme = RavenTheme.colors.text
            Seen("default")
            CompositionLocalProvider(LocalContentColor provides Color.Red) {
                Seen("provided")
                CompositionLocalProvider(LocalContentColor provides Color.Blue) { Seen("nested") }
            }
            // As Material's code imports it.
            CompositionLocalProvider(raven.compose.material3.LocalContentColor provides Color.Green) { Seen("material3") }
        }
        assertEquals(theme to Color.Unspecified, seen["default"], "the theme's text colour, left to Raven")
        assertEquals(Color.Red to Color.Red, seen["provided"])
        assertEquals(Color.Blue to Color.Blue, seen["nested"], "the nearest wins")
        assertEquals(Color.Green to Color.Green, seen["material3"])
    }

    @Test
    fun aSurfacesOrAButtonsContentColourIsLeftToRaven() = runRavenTest {
        setContent {
            Surface(contentColor = Color.Green) {
                Seen("surface")
                CompositionLocalProvider(LocalContentColor provides Color.Red) { Seen("inside") }
            }
            Button({}, enabled = false, colors = ButtonDefaults.buttonColors(contentColor = Color.Blue)) { Seen("button") }
        }
        assertEquals(Color.Green to Color.Unspecified, seen["surface"], "readable, and Raven passes it down itself")
        assertEquals(Color.Red to Color.Red, seen["inside"], "an app's own provider inside it colours")
        assertEquals(Color.Blue to Color.Unspecified, seen["button"], "left to Raven, so a disabled button fades it")
    }
}
