package raven.compose.ui

import raven.compose.ui.geometry.CornerRadius
import raven.compose.ui.geometry.Offset
import raven.compose.ui.geometry.RoundRect
import raven.compose.ui.geometry.Size
import raven.compose.ui.geometry.isSpecified
import raven.compose.ui.geometry.lerp
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.compositeOver
import raven.compose.ui.graphics.lerp
import raven.compose.ui.graphics.luminance
import raven.compose.ui.unit.Density
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.coerceAtLeast
import raven.compose.ui.unit.coerceAtMost
import raven.compose.ui.unit.coerceIn
import raven.compose.ui.unit.div
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.lerp
import raven.compose.ui.unit.max
import raven.compose.ui.unit.min
import raven.compose.ui.unit.sp
import raven.compose.ui.unit.times
import raven.compose.ui.unit.toSize
import raven.compose.ui.unit.unaryMinus
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Compose's small values and helpers (Compose parity: small fills). */
class SmallFillsTest {
    private fun assertNear(expected: Float, actual: Float, tolerance: Float = 0.01f, message: String = "") =
        assertTrue(abs(expected - actual) <= tolerance, "$message: expected $expected, got $actual")

    @Test
    fun namedColoursAndCopyAreCompose() {
        assertEquals(Color(0xFFFF00FF), Color.Magenta)
        assertEquals(Color(0xFF00FFFF), Color.Cyan)
        assertEquals(Color(0xFF444444), Color.DarkGray)
        assertEquals(Color(0xFFCCCCCC), Color.LightGray)
        assertEquals(Color(1f, 0f, 0f, 0.5f), Color.Red.copy(alpha = 0.5f))
        assertEquals(Color.Yellow, Color.Red.copy(green = 1f))
    }

    @Test
    fun hslAndHsvGiveTheirPrimaries() {
        assertEquals(Color.Red, Color.hsl(0f, 1f, 0.5f))
        assertEquals(Color.Green, Color.hsv(120f, 1f, 1f))
        assertEquals(Color.Blue, Color.hsl(240f, 1f, 0.5f))
        assertEquals(Color.White, Color.hsv(0f, 0f, 1f))
    }

    @Test
    fun lerpMixesInOklabAndEndsOnItsColours() {
        assertEquals(Color.Red, lerp(Color.Red, Color.Blue, 0f))
        assertEquals(Color.Blue, lerp(Color.Red, Color.Blue, 1f))
        // Half-way from black to white in Oklab is a perceptual mid-grey, darker than sRGB's 0.5.
        val grey = lerp(Color.Black, Color.White, 0.5f)
        assertEquals(grey.red, grey.green)
        assertNear(0.39f, grey.red, 0.02f, "mid-grey")
        assertNear(0.5f, lerp(Color.Transparent, Color.Black, 0.5f).alpha, message = "alpha mixes linearly")
    }

    @Test
    fun luminanceAndCompositeOver() {
        assertEquals(1f, Color.White.luminance())
        assertEquals(0f, Color.Black.luminance())
        assertNear(0.7152f, Color.Green.luminance(), 0.001f, "green")
        assertEquals(Color.Red, Color.Red.compositeOver(Color.Blue), "opaque over anything")
        val half = Color.White.copy(alpha = 0.5f).compositeOver(Color.Black)
        assertEquals(1f, half.alpha)
        assertNear(0.5f, half.red)
    }

    @Test
    fun dpAndTextUnitArithmetic() {
        assertEquals(0.dp, Dp.Hairline)
        assertEquals(10.dp, 20.dp.coerceIn(0.dp, 10.dp))
        assertEquals(5.dp, 2.dp.coerceAtLeast(5.dp))
        assertEquals(3.dp, 8.dp.coerceAtMost(3.dp))
        assertEquals(8.dp, max(3.dp, 8.dp))
        assertEquals(3.dp, min(3.dp, 8.dp))
        assertEquals(15.dp, lerp(10.dp, 20.dp, 0.5f))
        assertEquals(24.sp, 12.sp * 2f)
        assertEquals(6.sp, 12.sp / 2)
        assertEquals((-12).sp, -(12.sp))
        assertEquals(14.sp, lerp(12.sp, 16.sp, 0.5f))
    }

    @Test
    fun sizesAndOffsets() {
        assertFalse(Size.Unspecified.isSpecified)
        assertTrue(Size.Zero.isSpecified)
        assertFalse(Offset.Unspecified.isSpecified)
        assertEquals(Size(15f, 30f), lerp(Size(10f, 20f), Size(20f, 40f), 0.5f))
        assertEquals(Offset(5f, 10f), lerp(Offset.Zero, Offset(10f, 20f), 0.5f))
        assertEquals(Size(3f, 4f), IntSize(3, 4).toSize())
        assertEquals(1f, Density(2f).fontScale)
        assertEquals(1.5f, Density(2f, fontScale = 1.5f).fontScale)
        val round = RoundRect(0f, 0f, 10f, 20f, cornerRadius = CornerRadius(3f))
        assertEquals(CornerRadius(3f, 3f), round.bottomLeftCornerRadius)
        assertEquals(10f to 20f, round.width to round.height)
        assertEquals(CornerRadius(2f, 4f), RoundRect(0f, 0f, 1f, 1f, 2f, 4f).topRightCornerRadius)
    }

    @Test
    fun paddingValuesFollowTheDirection() {
        val padding = PaddingValues(start = 1.dp, top = 2.dp, end = 3.dp, bottom = 4.dp)
        assertEquals(1.dp, padding.calculateLeftPadding(LayoutDirection.Ltr))
        assertEquals(3.dp, padding.calculateLeftPadding(LayoutDirection.Rtl), "the end is on the left right to left")
        assertEquals(3.dp, padding.calculateRightPadding(LayoutDirection.Ltr))
        assertEquals(1.dp, padding.calculateRightPadding(LayoutDirection.Rtl))
        assertEquals(2.dp, padding.calculateTopPadding())
        assertEquals(4.dp, padding.calculateBottomPadding())
    }
}
