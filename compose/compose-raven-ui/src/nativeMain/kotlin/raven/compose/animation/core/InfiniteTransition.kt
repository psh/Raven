package raven.compose.animation.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember

/**
 * Values that animate for as long as they are composed, as Compose's: each one from its initial
 * value to its target and again, by an [InfiniteRepeatableSpec], on compose-raven's frame clock. It
 * stops when it leaves the composition. A test's `waitForIdle` doesn't wait for it, as frame
 * awaiters don't count.
 */
public class InfiniteTransition internal constructor(public val label: String)

/** An [InfiniteTransition] remembered here. */
@Composable
public fun rememberInfiniteTransition(label: String = "InfiniteTransition"): InfiniteTransition = remember { InfiniteTransition(label) }

/** A Float going from [initialValue] to [targetValue] for ever, by [animationSpec]. */
@Composable
public fun InfiniteTransition.animateFloat(
    initialValue: Float,
    targetValue: Float,
    animationSpec: InfiniteRepeatableSpec<Float>,
    label: String = "FloatAnimation",
): State<Float> = animateForEver(initialValue, targetValue, FloatConverter, animationSpec)

/** The value of an [InfiniteTransition]: started again from [initialValue] whenever an argument changes. */
@Composable
internal fun <T> animateForEver(initialValue: T, targetValue: T, converter: VectorConverter<T>, spec: InfiniteRepeatableSpec<T>): State<T> {
    val animatable = remember { Animatable(initialValue, converter, null) }
    LaunchedEffect(initialValue, targetValue, spec) {
        animatable.snapTo(initialValue)
        animatable.animateTo(targetValue, spec)
    }
    return animatable.asState()
}

/** [animateForEver] for a colour, for `animateColor` in `raven.compose.animation`. */
@raven.compose.ui.InternalComposeRavenApi
@Composable
public fun animateColorForEver(initialValue: raven.compose.ui.graphics.Color, targetValue: raven.compose.ui.graphics.Color, spec: InfiniteRepeatableSpec<raven.compose.ui.graphics.Color>): State<raven.compose.ui.graphics.Color> =
    animateForEver(initialValue, targetValue, ColorConverter, spec)
