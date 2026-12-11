@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import raven.compose.animation.core.InfiniteRepeatableSpec
import raven.compose.animation.core.InfiniteTransition
import raven.compose.animation.core.animateColorForEver
import raven.compose.ui.graphics.Color

/** A [Color] going from [initialValue] to [targetValue] for ever, by [animationSpec], channel by channel. */
@Composable
public fun InfiniteTransition.animateColor(
    initialValue: Color,
    targetValue: Color,
    animationSpec: InfiniteRepeatableSpec<Color>,
    label: String = "ColorAnimation",
): State<Color> = animateColorForEver(initialValue, targetValue, animationSpec)
