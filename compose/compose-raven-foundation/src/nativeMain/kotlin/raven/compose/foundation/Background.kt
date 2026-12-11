@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.ui.BackgroundBrushElement
import raven.compose.ui.BackgroundElement
import raven.compose.ui.BorderElement
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.graphics.BorderStroke
import raven.compose.ui.graphics.Brush
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RectangleShape
import raven.compose.ui.graphics.Shape
import raven.compose.ui.unit.Dp

/**
 * Draws [color] in [shape] behind the content, as Compose's: in a decoration, a hidden `Border`
 * around the composable's widget (spec section 6, Modifiers that draw). Its place in the chain
 * decides what it covers: padding after it is inside the background, padding before it outside.
 */
public fun Modifier.background(color: Color, shape: Shape = RectangleShape): Modifier = this then BackgroundElement(color, shape)

/**
 * Draws an outline [width] wide of [color] around the content, in [shape], as Compose's: in a
 * decoration, as [background] is. [Color.Unspecified] is the theme's border colour.
 */
public fun Modifier.border(width: Dp, color: Color, shape: Shape = RectangleShape): Modifier = this then BorderElement(width, color, shape)

/** Draws [border]'s outline around the content, in [shape], as Compose's. */
public fun Modifier.border(border: BorderStroke, shape: Shape = RectangleShape): Modifier = border(border.width, border.color, shape)

/**
 * Draws [brush] (a gradient, say) in [shape] behind the content at [alpha], as Compose's: in a
 * drawing decoration, through Raven's SVG reader, as a `Border` fills with one colour only. Its
 * place in the chain decides what it covers, as [background]'s does.
 */
public fun Modifier.background(brush: Brush, shape: Shape = RectangleShape, alpha: Float = 1f): Modifier =
    this then BackgroundBrushElement(brush, shape, alpha)
