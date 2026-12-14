@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rtexture_get_density
import raven.cinterop.Rtexture_is_valid
import raven.cinterop.Rtexture_uses_current_color
import raven.cinterop.Rtexture_wait
import raven.compose.foundation.layout.Column
import raven.compose.foundation.layout.Row
import raven.compose.foundation.layout.size
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.ColorFilter
import raven.compose.ui.graphics.painter.TextureRegion
import raven.compose.ui.graphics.vector.ImageVector
import raven.compose.ui.platform.LocalLayoutDirection
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.testTag
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Baked vectors drawn, and vector textures shared (Drawing: baked ImageVector and shared vector textures). */
class VectorTexturesTest {
    private val previousCalls = imageCalls

    @AfterTest
    fun restore() {
        imageCalls = previousCalls
    }

    /** The image widgets' textures and tints, which Raven has no getters for. */
    private class RecordingCalls : ImageCalls() {
        val textures = mutableMapOf<Rid, Rid>()
        val tints = mutableMapOf<Rid, ColorFilter?>()

        override fun setTexture(image: Rid, texture: Rid, region: TextureRegion) {
            textures[image] = texture
            super.setTexture(image, texture, region)
        }

        override fun setTint(image: Rid, filter: ColorFilter?) {
            tints[image] = filter
            super.setTint(image, filter)
        }
    }

    private fun recording(): RecordingCalls = RecordingCalls().also { imageCalls = it }

    // Material's star and back arrow, baked as the generator writes them.
    private val star = ImageVector.baked(
        "Filled.Star", 24.dp, 24.dp, 24f, 24f,
        "<svg width=\"24\" height=\"24\" viewBox=\"0 0 24 24\"><path d=\"M12 17.27L18.18 21l-1.64-7.03L22 9.24l-7.19-.61L12 2 " +
            "9.19 8.63 2 9.24l5.46 4.73L5.82 21z\" fill=\"currentColor\"/></svg>",
        Color.Black, autoMirror = false,
    )
    private val back = ImageVector.baked(
        "AutoMirrored.Filled.ArrowBack", 24.dp, 24.dp, 24f, 24f,
        "<svg width=\"24\" height=\"24\" viewBox=\"0 0 24 24\"><path d=\"M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z\" " +
            "fill=\"currentColor\"/></svg>",
        Color.Black, autoMirror = true,
    )

    @Test
    fun aStarAt24And96DpSharesOneTextureSharpAtTheLarger() = runRavenTest {
        val calls = recording()
        setContent {
            Row {
                Icon(star, "Small", Modifier.testTag("small"))
                Icon(star, "Large", Modifier.size(96.dp).testTag("large"))
            }
        }
        val small = assertNotNull(calls.textures[onNodeWithTag("small").fetchWidget()])
        assertEquals(small, calls.textures[onNodeWithTag("large").fetchWidget()], "one texture for both sizes")
        // Raven draws a shown SVG again at the largest scale wanted in a frame.
        repeat(20) {
            frame()
            Rtexture_wait(small)
        }
        assertTrue(Rtexture_get_density(small) >= 4f, "drawn for 96 dp, 4 pixels a unit, not scaled up: ${Rtexture_get_density(small)}")
    }

    @Test
    fun fiftyIconsOfOneVectorMakeOneTextureFreedWithTheLast() = runRavenTest {
        val calls = recording()
        var shown by mutableStateOf(50)
        setContent {
            Column { repeat(shown) { Icon(star, null, Modifier.testTag("star$it")) } }
        }
        val textures = (0 until 50).map { calls.textures.getValue(onNodeWithTag("star$it").fetchWidget()) }.toSet()
        assertEquals(1, textures.size, "one texture for 50 icons")
        val texture = textures.single()
        shown = 1
        waitForIdle()
        assertEquals(R_TRUE, Rtexture_is_valid(texture), "kept while one icon still shows it")
        shown = 0
        waitForIdle()
        assertEquals(R_FALSE, Rtexture_is_valid(texture), "freed with the last")
    }

    @Test
    fun anImageOfAOneColourVectorIsDrawnInItsColourOrWhollyInAFilters() = runRavenTest {
        val calls = recording()
        setContent {
            Row {
                Image(star, "Star", Modifier.testTag("black"))
                Image(star, "Red star", Modifier.testTag("red"), colorFilter = ColorFilter.tint(Color.Red))
            }
        }
        val black = onNodeWithTag("black").fetchWidget()
        val red = onNodeWithTag("red").fetchWidget()
        assertEquals(R_TRUE, Rtexture_uses_current_color(calls.textures.getValue(black)), "its mask")
        assertEquals(Color.Black, calls.tints[black]?.color, "in its own colour")
        assertEquals(Color.Red, calls.tints[red]?.color, "the filter replaces the colour, as SrcIn does")
        assertEquals(calls.textures[black], calls.textures[red], "and the texture is shared")
    }

    @Test
    fun aBakedAutoMirroredVectorHasAFlippedTextureRightToLeft() = runRavenTest {
        val calls = recording()
        setContent {
            Row {
                Icon(back, "Back", Modifier.testTag("ltr"))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Icon(back, "Back", Modifier.testTag("rtl"))
                    Icon(star, "Star", Modifier.testTag("rtlStar"))
                }
                Icon(star, "Star", Modifier.testTag("ltrStar"))
            }
        }
        fun texture(tag: String) = calls.textures.getValue(onNodeWithTag(tag).fetchWidget())
        assertNotEquals(texture("ltr"), texture("rtl"), "the mirrored drawing is a texture of its own")
        assertEquals(texture("ltrStar"), texture("rtlStar"), "a vector that doesn't mirror is the same either way")
    }
}
