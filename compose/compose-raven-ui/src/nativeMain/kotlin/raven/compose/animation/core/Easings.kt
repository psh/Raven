package raven.compose.animation.core

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

// Compose's named easings, the curves of easings.net: cubic Béziers, and elastic and bounce as
// functions, since they leave the 0..1 range more than once.

public val Ease: Easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
public val EaseIn: Easing = CubicBezierEasing(0.42f, 0f, 1f, 1f)
public val EaseOut: Easing = CubicBezierEasing(0f, 0f, 0.58f, 1f)
public val EaseInOut: Easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

public val EaseInSine: Easing = CubicBezierEasing(0.12f, 0f, 0.39f, 0f)
public val EaseOutSine: Easing = CubicBezierEasing(0.61f, 1f, 0.88f, 1f)
public val EaseInOutSine: Easing = CubicBezierEasing(0.37f, 0f, 0.63f, 1f)

public val EaseInQuad: Easing = CubicBezierEasing(0.11f, 0f, 0.5f, 0f)
public val EaseOutQuad: Easing = CubicBezierEasing(0.5f, 1f, 0.89f, 1f)
public val EaseInOutQuad: Easing = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

public val EaseInCubic: Easing = CubicBezierEasing(0.32f, 0f, 0.67f, 0f)
public val EaseOutCubic: Easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
public val EaseInOutCubic: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

public val EaseInQuart: Easing = CubicBezierEasing(0.5f, 0f, 0.75f, 0f)
public val EaseOutQuart: Easing = CubicBezierEasing(0.25f, 1f, 0.5f, 1f)
public val EaseInOutQuart: Easing = CubicBezierEasing(0.76f, 0f, 0.24f, 1f)

public val EaseInQuint: Easing = CubicBezierEasing(0.64f, 0f, 0.78f, 0f)
public val EaseOutQuint: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
public val EaseInOutQuint: Easing = CubicBezierEasing(0.83f, 0f, 0.17f, 1f)

public val EaseInExpo: Easing = CubicBezierEasing(0.7f, 0f, 0.84f, 0f)
public val EaseOutExpo: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
public val EaseInOutExpo: Easing = CubicBezierEasing(0.87f, 0f, 0.13f, 1f)

public val EaseInCirc: Easing = CubicBezierEasing(0.55f, 0f, 1f, 0.45f)
public val EaseOutCirc: Easing = CubicBezierEasing(0f, 0.55f, 0.45f, 1f)
public val EaseInOutCirc: Easing = CubicBezierEasing(0.85f, 0f, 0.15f, 1f)

public val EaseInBack: Easing = CubicBezierEasing(0.36f, 0f, 0.66f, -0.56f)
public val EaseOutBack: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
public val EaseInOutBack: Easing = CubicBezierEasing(0.68f, -0.6f, 0.32f, 1.6f)

private const val ELASTIC = (2 * PI / 3).toFloat()
private const val ELASTIC_IN_OUT = (2 * PI / 4.5).toFloat()

private fun pow2(exponent: Float): Float = 2.0.pow(exponent.toDouble()).toFloat()

public val EaseInElastic: Easing = Easing { x ->
    when (x) {
        0f, 1f -> x
        else -> -pow2(10 * x - 10) * sin((x * 10 - 10.75f) * ELASTIC)
    }
}

public val EaseOutElastic: Easing = Easing { x ->
    when (x) {
        0f, 1f -> x
        else -> pow2(-10 * x) * sin((x * 10 - 0.75f) * ELASTIC) + 1
    }
}

public val EaseInOutElastic: Easing = Easing { x ->
    when {
        x == 0f || x == 1f -> x
        x < 0.5f -> -(pow2(20 * x - 10) * sin((20 * x - 11.125f) * ELASTIC_IN_OUT)) / 2
        else -> pow2(-20 * x + 10) * sin((20 * x - 11.125f) * ELASTIC_IN_OUT) / 2 + 1
    }
}

public val EaseOutBounce: Easing = Easing { fraction ->
    val n1 = 7.5625f
    val d1 = 2.75f
    var x = fraction
    when {
        x < 1 / d1 -> n1 * x * x
        x < 2 / d1 -> {
            x -= 1.5f / d1
            n1 * x * x + 0.75f
        }
        x < 2.5f / d1 -> {
            x -= 2.25f / d1
            n1 * x * x + 0.9375f
        }
        else -> {
            x -= 2.625f / d1
            n1 * x * x + 0.984375f
        }
    }
}

public val EaseInBounce: Easing = Easing { 1 - EaseOutBounce.transform(1 - it) }

public val EaseInOutBounce: Easing = Easing { x ->
    if (x < 0.5f) (1 - EaseOutBounce.transform(1 - 2 * x)) / 2 else (1 + EaseOutBounce.transform(2 * x - 1)) / 2
}
