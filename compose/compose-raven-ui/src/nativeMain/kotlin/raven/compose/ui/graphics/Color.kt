package raven.compose.ui.graphics

import kotlin.math.cbrt
import kotlin.math.pow

import kotlinx.cinterop.CPointer
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.compose.ui.InternalComposeRavenApi

/**
 * A colour in sRGB, 8 bits a channel, as Raven stores it: `0xAARRGGBB` in the low 32 bits.
 * [Unspecified] lies outside them, so it is no colour at all, not even [Transparent].
 */
public value class Color internal constructor(internal val value: ULong) {
    /** The alpha channel, 0 to 1. */
    public val alpha: Float get() = channel(24)

    /** The red channel, 0 to 1. */
    public val red: Float get() = channel(16)

    /** The green channel, 0 to 1. */
    public val green: Float get() = channel(8)

    /** The blue channel, 0 to 1. */
    public val blue: Float get() = channel(0)

    private fun channel(shift: Int): Float = ((value shr shift) and 0xFFuL).toFloat() / 255f

    override fun toString(): String =
        if (isSpecified) "Color(0x${(value and 0xFFFFFFFFuL).toString(16).uppercase().padStart(8, '0')})" else "Color.Unspecified"

    public companion object {
        public val Black: Color = Color(0xFF000000)
        public val White: Color = Color(0xFFFFFFFF)
        public val Gray: Color = Color(0xFF888888)
        public val DarkGray: Color = Color(0xFF444444)
        public val LightGray: Color = Color(0xFFCCCCCC)
        public val Cyan: Color = Color(0xFF00FFFF)
        public val Magenta: Color = Color(0xFFFF00FF)
        public val Red: Color = Color(0xFFFF0000)
        public val Green: Color = Color(0xFF00FF00)
        public val Blue: Color = Color(0xFF0000FF)
        public val Yellow: Color = Color(0xFFFFFF00)
        public val Transparent: Color = Color(0x00000000)

        /** No colour: the setting is left to the theme. */
        public val Unspecified: Color = Color(0x1_0000_0000uL)

        /**
         * The colour of [hue] (0 to 360 degrees), [saturation] and [lightness] (0 to 1), as
         * Compose's `Color.hsl`.
         */
        public fun hsl(hue: Float, saturation: Float, lightness: Float, alpha: Float = 1f): Color {
            fun channel(n: Int): Float {
                val k = (n + hue / 30f) % 12f
                return lightness - saturation * minOf(lightness, 1f - lightness) * maxOf(-1f, minOf(k - 3f, 9f - k, 1f))
            }
            return Color(channel(0), channel(8), channel(4), alpha)
        }

        /** The colour of [hue] (0 to 360 degrees), [saturation] and [value] (0 to 1), as Compose's `Color.hsv`. */
        public fun hsv(hue: Float, saturation: Float, value: Float, alpha: Float = 1f): Color {
            fun channel(n: Int): Float {
                val k = (n + hue / 60f) % 6f
                return value - value * saturation * maxOf(0f, minOf(k, 4f - k, 1f))
            }
            return Color(channel(5), channel(3), channel(1), alpha)
        }
    }

    /** This colour with the channels given changed, as Compose's: `color.copy(alpha = 0.5f)`. */
    public fun copy(alpha: Float = this.alpha, red: Float = this.red, green: Float = this.green, blue: Float = this.blue): Color =
        Color(red, green, blue, alpha)
}

/** The colour `0xAARRGGBB`, as `Color(0xFF3B82F6)`. Bits above the low 32 are ignored. */
public fun Color(color: Long): Color = Color(color.toULong() and 0xFFFFFFFFuL)

/**
 * The colour of these channels, each 0 to 1. A value outside is clamped, and each is rounded to
 * 8 bits, as Raven rounds the colours it is given.
 */
public fun Color(red: Float, green: Float, blue: Float, alpha: Float = 1f): Color {
    fun bits(channel: Float, shift: Int): ULong = ((channel.coerceIn(0f, 1f) * 255f + 0.5f).toInt().toULong()) shl shift
    return Color(bits(alpha, 24) or bits(red, 16) or bits(green, 8) or bits(blue, 0))
}

public val Color.isSpecified: Boolean get() = this != Color.Unspecified
public val Color.isUnspecified: Boolean get() = this == Color.Unspecified

/**
 * Passes the colour to a Raven setter [set], as the four channels Raven takes. Unspecified has no
 * Raven colour: the caller restores the theme's instead.
 */
@InternalComposeRavenApi
public inline fun <T> Color.toRaven(set: (red: Float, green: Float, blue: Float, alpha: Float) -> T): T {
    check(isSpecified) { "Color.Unspecified has no Raven colour" }
    return set(red, green, blue, alpha)
}

/** The colour a Raven getter [get] writes through its four channel pointers. */
@InternalComposeRavenApi
public inline fun ravenColor(
    get: (red: CPointer<FloatVar>, green: CPointer<FloatVar>, blue: CPointer<FloatVar>, alpha: CPointer<FloatVar>) -> Unit,
): Color = memScoped {
    val red = alloc<FloatVar>()
    val green = alloc<FloatVar>()
    val blue = alloc<FloatVar>()
    val alpha = alloc<FloatVar>()
    get(red.ptr, green.ptr, blue.ptr, alpha.ptr)
    Color(red.value, green.value, blue.value, alpha.value)
}

/**
 * The colour [fraction] of the way from [start] to [stop], as Compose's: mixed in the Oklab space,
 * so the way between looks even, and the alpha linearly.
 */
public fun lerp(start: Color, stop: Color, fraction: Float): Color {
    val a = start.oklab()
    val b = stop.oklab()
    fun mix(x: Float, y: Float) = x + (y - x) * fraction
    return oklabColor(mix(a[0], b[0]), mix(a[1], b[1]), mix(a[2], b[2]), mix(start.alpha, stop.alpha))
}

/** The relative luminance, 0 for black to 1 for white, as Compose's (Rec. 709 weights of the linear channels). */
public fun Color.luminance(): Float =
    (0.2126f * linear(red) + 0.7152f * linear(green) + 0.0722f * linear(blue)).coerceIn(0f, 1f)

/** This colour drawn over [background], as Compose's: one colour, opaque where either is. */
public fun Color.compositeOver(background: Color): Color {
    val a = alpha + background.alpha * (1f - alpha)
    if (a == 0f) return Color.Transparent
    fun over(fg: Float, bg: Float) = (fg * alpha + bg * background.alpha * (1f - alpha)) / a
    return Color(over(red, background.red), over(green, background.green), over(blue, background.blue), a)
}

private fun linear(c: Float): Float = if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()

private fun gamma(c: Float): Float = if (c <= 0.0031308f) 12.92f * c else (1.055 * c.toDouble().pow(1 / 2.4) - 0.055).toFloat()

private fun Color.oklab(): FloatArray {
    val r = linear(red)
    val g = linear(green)
    val b = linear(blue)
    val l = cbrt(0.4122214708f * r + 0.5363325363f * g + 0.0514459929f * b)
    val m = cbrt(0.2119034982f * r + 0.6806995451f * g + 0.1073969566f * b)
    val s = cbrt(0.0883024619f * r + 0.2817188376f * g + 0.6299787005f * b)
    return floatArrayOf(
        0.2104542553f * l + 0.7936177850f * m - 0.0040720468f * s,
        1.9779984951f * l - 2.4285922050f * m + 0.4505937099f * s,
        0.0259040371f * l + 0.7827717662f * m - 0.8086757660f * s,
    )
}

private fun oklabColor(lightness: Float, a: Float, b: Float, alpha: Float): Color {
    val l = (lightness + 0.3963377774f * a + 0.2158037573f * b).let { it * it * it }
    val m = (lightness - 0.1055613458f * a - 0.0638541728f * b).let { it * it * it }
    val s = (lightness - 0.0894841775f * a - 1.2914855480f * b).let { it * it * it }
    return Color(
        gamma(4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s),
        gamma(-1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s),
        gamma(-0.0041960863f * l - 0.7034186147f * m + 1.7076147010f * s),
        alpha,
    )
}
