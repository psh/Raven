package raven.compose.foundation

import raven.compose.ui.semantics.semantics
import raven.compose.ui.semantics.ToggleableState
import raven.compose.ui.semantics.Role
import raven.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import raven.cinterop.RShaderLook
import raven.cinterop.R_COLOR_BORDER
import raven.cinterop.R_COLOR_PANEL
import raven.cinterop.R_COLOR_TEXT
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_BORDER
import raven.cinterop.R_WIDGET_EXPANDER
import raven.cinterop.Rborder_set_background
import raven.cinterop.Rborder_set_corner_radius
import raven.cinterop.Rborder_set_effect
import raven.cinterop.Rborder_set_outline
import raven.cinterop.Rborder_set_shadow
import raven.cinterop.Rexpander_set_title
import raven.cinterop.Rid
import raven.cinterop.Rwidget_clear_color
import raven.cinterop.Rwidget_get_color
import raven.cinterop.Rwidget_set_clip_radii
import raven.cinterop.Rwidget_set_clipping
import raven.compose.ui.ChildKind
import raven.compose.ui.ContentKind
import raven.compose.ui.ExpanderChanged
import raven.compose.ui.ExpanderExpanded
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.graphics.BorderStroke
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.EffectStyle
import raven.compose.ui.graphics.RectangleShape
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.graphics.ShaderEffect
import raven.compose.ui.graphics.Shape
import raven.compose.ui.graphics.applyShapeCorners
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.radiiAt
import raven.compose.ui.graphics.ravenColor
import raven.compose.ui.graphics.rememberShader
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

private val SurfaceWidget = WidgetDescriptor("Surface", R_WIDGET_BORDER, ChildKind.Single, ContentKind.Box)
private val ExpanderWidget =
    WidgetDescriptor("Expander", R_WIDGET_EXPANDER, ChildKind.Single, ContentKind.Box, events = listOf(ExpanderChanged))

/** Unspecified clears the border's own panel colour, so the theme's shows again. */
private val SurfaceColor = Property<Color> { widget, color ->
    if (color.isSpecified) color.toRaven { r, g, b, a -> Rborder_set_background(widget, r, g, b, a) } else Rwidget_clear_color(widget, R_COLOR_PANEL)
}

/** Raven's corners are left to right, as `Start` and `End` are. */
private val SurfaceShape = Property<Shape> { widget, shape ->
    // A percentage corner follows the Surface's size. Its content is cut to the same corners, as
    // Compose's Surface clips it; its own fill, outline and shadow are its own drawing, not cut.
    Rwidget_set_clipping(widget, R_TRUE)
    applyShapeCorners(widget, shape) { r ->
        Rborder_set_corner_radius(widget, r[0], r[1], r[2], r[3])
        Rwidget_set_clip_radii(widget, r[0], r[1], r[2], r[3])
    }
}

/** No stroke is Raven's width 0, no outline. An unspecified stroke colour is the theme's border colour. */
private val SurfaceBorder = Property<BorderStroke?> { widget, border ->
    if (border == null) {
        Rborder_set_outline(widget, 0f, 0f, 0f, 0f, 0f)
    } else {
        val color = if (border.color.isSpecified) border.color else ravenColor { r, g, b, a -> Rwidget_get_color(widget, R_COLOR_BORDER, r, g, b, a) }
        color.toRaven { r, g, b, a -> Rborder_set_outline(widget, border.width.value, r, g, b, a) }
    }
}

/** An approximation of Compose's elevation: blur = elevation, offset down by half of it. 0 is none. */
private val SurfaceShadow = Property<Dp> { widget, elevation -> Rborder_set_shadow(widget, elevation.value, 0f, elevation.value / 2) }

/** An effect as the background, its look filled from the style; none removes it. */
private class SurfaceEffect(val shader: Rid, val style: EffectStyle, val radius: Float) {
    override fun equals(other: Any?): Boolean = other is SurfaceEffect && shader == other.shader && style == other.style && radius == other.radius

    override fun hashCode(): Int = (shader.hashCode() * 31 + style.hashCode()) * 31 + radius.hashCode()
}

/** Set again, the effect keeps its time: Raven only replaces the look, so it moves on unbroken. */
private val SurfaceEffectProperty = Property<SurfaceEffect> { widget, effect ->
    if (effect.shader == R_INVALID_ID) {
        effectCalls.setEffect(widget, R_INVALID_ID, null)
    } else {
        memScoped {
            val look = alloc<RShaderLook>()
            effect.style.fill(look.ptr, effect.shader, effect.radius)
            effectCalls.setEffect(widget, effect.shader, look.ptr)
        }
    }
}

/** The border's effect call. Raven has no getter for it, so the tests replace [effectCalls] to see it. */
internal open class EffectCalls {
    open fun setEffect(border: Rid, shader: Rid, look: CPointer<RShaderLook>?) = Rborder_set_effect(border, shader, look)
}

internal var effectCalls: EffectCalls = EffectCalls()

private val ExpanderTitle = Property<String> { widget, title -> Rexpander_set_title(widget, title) }

/**
 * A panel in [color], cut to [shape], outlined by [border] and casting a shadow [shadowElevation]
 * high. [Color.Unspecified] is the theme's panel colour. Its [content] is stacked as in a Box;
 * inner padding is the content's own `Modifier.padding`. [contentColor] is its children's text
 * colour, unless they have their own; [Color.Unspecified] is the theme's. [tonalElevation] is
 * taken and ignored: compose-raven has no tonal palette. [effect], a shader, is drawn as its
 * background, in [effectStyle], over [color] and under the content; a changed style only replaces
 * its look, so an effect whose colours follow state keeps moving unbroken.
 */
@Composable
public fun Surface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    effect: ShaderEffect? = null,
    effectStyle: EffectStyle = EffectStyle(),
    content: @Composable () -> Unit,
) {
    // Raven passes a widget's text colour down to its descendants.
    val roleColors = roleColors(R_COLOR_TEXT to contentColor)
    val shader = rememberShader(effect)
    // The effect's look takes one fixed radius: a percentage corner under half counts as none here.
    val radius = shape.radiiAt(0f, 0f)[0]
    RavenWidget(SurfaceWidget, modifier, {
        bind(color, SurfaceColor)
        bind(roleColors, WidgetColors)
        bind(shape, SurfaceShape)
        bind(border, SurfaceBorder)
        bind(shadowElevation, SurfaceShadow)
        bind(SurfaceEffect(shader, effectStyle, radius), SurfaceEffectProperty)
    }) { ProvideNativeContentColor(contentColor, content) }
}

/**
 * A [Surface] that is clicked, as Compose's: [onClick] on a click (or Enter, or a screen reader's
 * press) while [enabled], with the button role, the default hover and press shade in its [shape],
 * and its interactions emitted into [interactionSource]. The rest is [Surface]'s.
 */
@Composable
public fun Surface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier.clickableShaped(interactionSource, enabled, Role.Button, shape, onClick),
        shape, color, contentColor, tonalElevation, shadowElevation, border, content = content,
    )
}

/**
 * A [Surface] that is one of a set, as Compose's: [onClick] on a click, [selected] read by screen
 * readers, under the tab role, with the default shade in its [shape].
 */
@Composable
public fun Surface(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier.semantics { this.selected = selected }.clickableShaped(interactionSource, enabled, Role.Tab, shape, onClick),
        shape, color, contentColor, tonalElevation, shadowElevation, border, content = content,
    )
}

/**
 * A [Surface] that is on or off, as Compose's: a click calls [onCheckedChange] with the new value,
 * [checked] read by screen readers, under the checkbox role, with the default shade in its [shape].
 */
@Composable
public fun Surface(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RectangleShape,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier.semantics { toggleableState = if (checked) ToggleableState.On else ToggleableState.Off }
            .clickableShaped(interactionSource, enabled, Role.Checkbox, shape) { onCheckedChange(!checked) },
        shape, color, contentColor, tonalElevation, shadowElevation, border, content = content,
    )
}

/**
 * A header titled [title] that shows or hides its [content], stacked as in a Box. It shows
 * [expanded], which only the app changes: a click on the header calls [onExpandedChange] with the
 * new value, and if the app doesn't take it, the expander shows [expanded] again.
 */
@Composable
public fun Expander(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    RavenWidget(ExpanderWidget, modifier, {
        bind(title, ExpanderTitle)
        bind(expanded, ExpanderExpanded)
        bind(onExpandedChange, ExpanderChanged)
    }, content)
}
