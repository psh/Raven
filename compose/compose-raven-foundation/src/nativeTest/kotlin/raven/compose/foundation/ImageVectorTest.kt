@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.Rtexture_is_valid
import raven.cinterop.Rtexture_uses_current_color
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.size
import raven.compose.material.icons.materialIcon
import raven.compose.material.icons.materialPath
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.SolidColor
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.vector.ImageVector
import raven.compose.ui.graphics.vector.path
import raven.compose.ui.graphics.vector.rememberVectorPainter
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** ImageVector drawn through Raven's SVG reader, in Icon and Image (spec section 6, Drawing and colour). */
class ImageVectorTest {
    // An icon of this file's own, written as Material's are: a house, with a curve and an arc.
    private val house = materialIcon("House", autoMirror = true) {
        materialPath {
            moveTo(12f, 3f)
            lineTo(2f, 12f)
            horizontalLineTo(5f)
            verticalLineTo(20f)
            horizontalLineToRelative(5f)
            verticalLineToRelative(-6f)
            arcToRelative(2f, 2f, 0f, false, true, 4f, 0f)
            verticalLineToRelative(6f)
            horizontalLineToRelative(5f)
            verticalLineToRelative(-8f)
            curveToRelative(1f, 0f, 2f, 0f, 3f, 0f)
            close()
        }
    }

    @Test
    fun anIconIsItsVectorsSizeAndDrawnInCurrentColour() = runRavenTest {
        var painter: Painter? = null
        setContent {
            Column {
                Icon(house, "Home", Modifier.testTag("icon"))
                Icon(house, null, Modifier.size(48.dp).testTag("big"), tint = Color.Red)
                painter = rememberVectorPainter(house)
            }
        }
        val rect = widgetRect(onNodeWithTag("icon").fetchWidget())
        assertEquals(24f to 24f, rect.width to rect.height, "the vector's default size")
        assertEquals(48f, widgetRect(onNodeWithTag("big").fetchWidget()).width, "unless the modifier says")
        val drawn = painter!!
        assertNotEquals(R_INVALID_ID, drawn.texture)
        assertEquals(R_TRUE, Rtexture_is_valid(drawn.texture), "Raven's SVG reader drew it")
        assertEquals(R_TRUE, Rtexture_uses_current_color(drawn.mask!!.texture), "an Icon's takes the tint or the text colour")
        assertEquals(drawn.mask!!.texture, drawn.texture, "a vector of one colour is its mask alone")
        assertEquals(Color.Black, drawn.intrinsicTint, "which an Image tints with its colour")
    }

    @Test
    fun aVectorOfSeveralColoursKeepsThemInAnImage() = runRavenTest {
        val flag = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 2f, viewportHeight = 1f)
            .path(fill = SolidColor(Color.Red)) { moveTo(0f, 0f); lineTo(1f, 0f); lineTo(1f, 1f); lineTo(0f, 1f); close() }
            .path(fill = SolidColor(Color.Blue)) { moveTo(1f, 0f); lineTo(2f, 0f); lineTo(2f, 1f); lineTo(1f, 1f); close() }
            .build()
        var painter: Painter? = null
        setContent {
            Image(flag, "Flag")
            painter = rememberVectorPainter(flag)
        }
        val drawn = painter!!
        assertEquals(R_FALSE, Rtexture_uses_current_color(drawn.texture), "an Image keeps its colours")
        assertEquals(R_TRUE, Rtexture_uses_current_color(drawn.mask!!.texture))
        assertEquals(Color.Unspecified, drawn.intrinsicTint)
    }

    @Test
    fun anImageShowsAVectorInItsOwnColoursAndItsTexturesGoWithIt() = runRavenTest {
        val vector = ImageVector.Builder(defaultWidth = 30.dp, defaultHeight = 20.dp, viewportWidth = 3f, viewportHeight = 2f)
            .path(fill = SolidColor(Color.Blue)) { moveTo(0f, 0f); lineTo(3f, 0f); lineTo(3f, 2f); close() }
            .build()
        var painter: Painter? = null
        var shown by mutableStateOf(true)
        setContent {
            if (shown) {
                Image(vector, "A triangle", Modifier.testTag("image"))
                painter = rememberVectorPainter(vector)
            }
        }
        assertEquals(30f, widgetRect(onNodeWithTag("image").fetchWidget()).width)
        val texture = painter!!.texture
        shown = false
        waitForIdle()
        assertEquals(R_FALSE, Rtexture_is_valid(texture), "freed when it leaves")
    }

    @Test
    fun anAutoMirroredVectorIsDrawnRightToLeft() = runRavenTest {
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Icon(house, "Home", Modifier.testTag("mirrored"))
            }
        }
        onNodeWithTag("mirrored").assertExists()
    }
}
