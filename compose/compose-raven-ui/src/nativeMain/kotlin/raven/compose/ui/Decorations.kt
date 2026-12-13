@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.compose.ui.graphics.drawscope.ContentDrawScope
import raven.cinterop.Rwidget_set_size
import raven.cinterop.Rwidget_get_desired_size
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import cnames.structs.RPainter
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.set
import kotlinx.cinterop.staticCFunction
import raven.cinterop.RScrollHookPhase
import raven.cinterop.RScrollSource
import raven.cinterop.R_ASPECT_SIZING_HEIGHT_FIRST
import raven.cinterop.R_ASPECT_SIZING_WIDTH_FIRST
import raven.cinterop.R_COLOR_BORDER
import raven.cinterop.R_COLOR_CONTROL_PRESSED
import raven.cinterop.R_COLOR_ROW_HOVERED
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.R_FALSE
import raven.cinterop.R_HORIZONTAL
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.R_SCROLL_HOOK_PRE
import raven.cinterop.R_TRUE
import raven.cinterop.R_VERTICAL
import raven.cinterop.R_WIDGET_BORDER
import raven.cinterop.R_WIDGET_CUSTOM
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.R_WIDGET_SCROLL_BOX
import raven.cinterop.R_WIDGET_SIZE_BOX
import raven.cinterop.Rborder_set_background
import raven.cinterop.Rborder_set_corner_radius
import raven.cinterop.Rborder_set_outline
import raven.cinterop.Rborder_set_shadow
import raven.cinterop.Rcustom_set_paint_callback
import raven.cinterop.Rid
import raven.cinterop.Rscroll_box_set_orientation
import raven.cinterop.Rscroll_box_set_scroll_hook
import raven.cinterop.Rsize_box_set_aspect_ratio
import raven.cinterop.Rsize_box_set_aspect_sizing
import raven.cinterop.Rwidget_create
import raven.cinterop.Rwidget_destroy
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_child_count
import raven.cinterop.Rwidget_get_color
import raven.cinterop.Rwidget_get_direction
import raven.cinterop.Rwidget_insert_child
import raven.cinterop.Rwidget_invalidate
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwidget_remove_child
import raven.cinterop.Rwidget_set_accessible_hidden
import raven.cinterop.Rwidget_set_accessible_role
import raven.cinterop.Rwidget_set_clip_radii
import raven.cinterop.Rwidget_set_clipping
import raven.cinterop.Rwidget_set_hit_testable
import raven.compose.animation.TransitionRequesterElement
import raven.compose.ui.focus.FocusRequesterElement
import raven.compose.ui.focus.FocusPropertiesElement
import raven.compose.ui.focus.FocusableElement
import raven.compose.ui.geometry.Size
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.RectangleShape
import raven.compose.ui.graphics.RoundedCornerShape
import raven.compose.ui.graphics.Shape
import raven.compose.ui.graphics.applyShapeCorners
import raven.compose.ui.graphics.drawscope.DrawScope
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.radiiAt
import raven.compose.ui.graphics.ravenColor
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.input.pointer.PointerHandlerElement
import raven.compose.ui.input.pointer.PointerHoverIconElement
import raven.compose.ui.layout.LayoutIdElement
import raven.compose.ui.semantics.SemanticsElement
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.LayoutDirection
import raven.compose.ui.unit.dp
import raven.native.CallbackRegistry
import raven.native.callbackTarget

// Modifiers that draw (spec section 6): `background`, `border`, `shadow` and `drawBehind` draw in
// decorations, hidden widgets around a composable's own widget, one per run of drawing modifiers.

/** A background of [color] in [shape]. Foundation's `Modifier.background` makes it. */
@InternalComposeRavenApi
public data class BackgroundElement(val color: Color, val shape: Shape) : Modifier.Element

/** An outline [width] wide of [color] (unspecified: the theme's border colour) in [shape]. Foundation's `Modifier.border` makes it. */
@InternalComposeRavenApi
public data class BorderElement(val width: Dp, val color: Color, val shape: Shape) : Modifier.Element

/** A shadow under [shape], as `Surface`'s: blur = elevation, offset down by half of it. */
@InternalComposeRavenApi
public data class ShadowElement(val elevation: Dp, val shape: Shape, val clip: Boolean) : Modifier.Element

/** A drawing behind the content. */
@InternalComposeRavenApi
public class DrawBehindElement(public val onDraw: DrawScope.() -> Unit) : Modifier.Element {
    // A lambda compares by identity, so a new one redraws the decoration (which it is kept for).
    override fun equals(other: Any?): Boolean = other is DrawBehindElement && onDraw == other.onDraw

    override fun hashCode(): Int = onDraw.hashCode()
}

/**
 * A background of [brush] in [shape] at [alpha]: a drawing decoration, as `drawBehind`'s, since a
 * `Border` fills with one colour only. Foundation's `Modifier.background(brush)` makes it.
 */
@InternalComposeRavenApi
public data class BackgroundBrushElement(val brush: raven.compose.ui.graphics.Brush, val shape: Shape, val alpha: Float) : Modifier.Element {
    /** The drawing, made once per element, so an unchanged background doesn't draw again. */
    internal val drawing: DrawBehindElement by lazy {
        DrawBehindElement {
            val r = shape.radiiAt(size.width, size.height)
            val bounds = raven.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)
            val corners = raven.compose.ui.geometry.RoundRect(
                bounds.left, bounds.top, bounds.right, bounds.bottom,
                raven.compose.ui.geometry.CornerRadius(r[0]), raven.compose.ui.geometry.CornerRadius(r[1]),
                raven.compose.ui.geometry.CornerRadius(r[2]), raven.compose.ui.geometry.CornerRadius(r[3]),
            )
            drawPath(raven.compose.ui.graphics.Path().apply { addRoundRect(corners) }, brush, alpha)
        }
    }
}

/** A scale of what the widget draws, about its middle (or its graphics layer's origin). */
internal data class ScaleElement(val scaleX: Float, val scaleY: Float) : Modifier.Element

/**
 * Draws a shadow under [shape], as Compose's: here `Surface`'s approximation, blur = [elevation]
 * and offset down by half of it, in the theme's shadow colour. With [clip] (true whenever there is
 * an elevation), the content is clipped to the bounds. [ambientColor] and [spotColor] are taken and
 * ignored. Raven's border draws its shadow only under what it draws, so a shadow wants a
 * `background` beside it.
 */
public fun Modifier.shadow(
    elevation: Dp,
    shape: Shape = RectangleShape,
    clip: Boolean = elevation > 0.dp,
    @Suppress("UNUSED_PARAMETER") ambientColor: Color = Color.Black,
    @Suppress("UNUSED_PARAMETER") spotColor: Color = Color.Black,
): Modifier = if (elevation.value <= 0f && !clip) this else this then ShadowElement(elevation, shape, clip)

/**
 * Draws [onDraw] behind the content, as Compose's: a hidden canvas under the widget, sized as the
 * place the chain gives it. State [onDraw] reads draws it again when it changes.
 */
public fun Modifier.drawBehind(onDraw: DrawScope.() -> Unit): Modifier = this then DrawBehindElement(onDraw)

/**
 * Draws [onDraw] around what follows it in the chain, as Compose's: what it draws before
 * `drawContent()` is behind the content, what it draws after is over it (a badge, a scrim). Two
 * hidden canvases, one under and one over, that take no input. State it reads draws it again.
 */
public fun Modifier.drawWithContent(onDraw: raven.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit): Modifier =
    this then DrawWithContentElement(onDraw)

/**
 * Draws what [onBuildDrawCache] gives, as Compose's: the block runs once per size, and again when
 * state it read changes, so what it makes (a gradient, a path) is kept between frames; the drawing
 * it returns (`onDrawBehind`, `onDrawWithContent`) draws as `drawBehind` or `drawWithContent` does.
 */
public fun Modifier.drawWithCache(onBuildDrawCache: CacheDrawScope.() -> DrawResult): Modifier =
    this then DrawWithCacheElement(onBuildDrawCache)

/** Scales what the widget and its children draw by [scale] about the middle; layout and input are unchanged. */
public fun Modifier.scale(scale: Float): Modifier = this.scale(scale, scale)

/** Scales what the widget and its children draw by [scaleX] and [scaleY] about the middle; layout and input are unchanged. */
public fun Modifier.scale(scaleX: Float, scaleY: Float): Modifier =
    if (scaleX == 1f && scaleY == 1f) this else this then ScaleElement(scaleX, scaleY)

/** A part of a chain made as it composes. */
internal class ComposedElement(val factory: @Composable Modifier.() -> Modifier) : Modifier.Element

/**
 * A part of the chain made as the composable composes, so [factory] may `remember` and read
 * composition locals, as Compose's `composed`.
 */
public fun Modifier.composed(factory: @Composable Modifier.() -> Modifier): Modifier = this then ComposedElement(factory)

/**
 * The chain with each `composed` part made: `RavenWidget` expands it before the node folds it. Each
 * part is known by its place in the chain, as Compose's is, so what it remembers survives a new lambda.
 */
@Composable
internal fun Modifier.materialize(): Modifier {
    val elements = foldIn(ArrayList<Modifier.Element>()) { list, element -> list.apply { add(element) } }
    if (elements.none { it is ComposedElement }) return this
    var result: Modifier = Modifier
    elements.forEachIndexed { i, element ->
        result = result then if (element is ComposedElement) key(i) { element.factory(Modifier).materialize() } else element
    }
    return result
}

// ------------------------------------------------------------------------------------------------
// The plan: a chain split into decorations and the parts of the chain between them.

/** What one decoration draws. */
internal sealed interface DecorationSpec

/** A Raven `Border`: its shadow, background and outline, drawn in that order, with one shape. */
internal data class BorderSpec(
    val shape: Shape,
    val shadow: ShadowElement? = null,
    val background: BackgroundElement? = null,
    val outline: BorderElement? = null,
) : DecorationSpec {
    /** The highest part drawn so far: 0 shadow, 1 background, 2 outline, -1 none. */
    val highest: Int get() = if (outline != null) 2 else if (background != null) 1 else if (shadow != null) 0 else -1

    fun has(part: Int): Boolean = when (part) {
        0 -> shadow != null
        1 -> background != null
        else -> outline != null
    }
}

/** A drawing behind the inner layer. */
internal data class DrawBehindSpec(val element: DrawBehindElement) : DecorationSpec

/** A drawing behind and over the inner layer: `drawWithContent`'s or `drawWithCache`'s. */
internal data class ContentDrawSpec(val content: DrawWithContentElement?, val cache: DrawWithCacheElement?) : DecorationSpec

/** A clip with corners around the inner layer: everything after the `clip` in the chain is cut. */
internal data class ClipSpec(val shape: Shape) : DecorationSpec

/** A size layer: the inner layer at its own size, placed by [horizontal] and [vertical] (null: filling). */
internal data class WrapSpec(val horizontal: Alignment.Horizontal?, val vertical: Alignment.Vertical?) : DecorationSpec

/** A size layer sized by an aspect ratio, a Raven SizeBox. */
internal data class AspectSpec(val ratio: Float, val heightFirst: Boolean) : DecorationSpec

/** A scroll layer, a Raven ScrollBox around the inner layer. */
internal data class ScrollSpec(val element: ScrollLayerElement) : DecorationSpec

/** A size layer whose size [animation] gives: `animateContentSize`. */
internal data class ContentSizeSpec(val animation: ContentSizeAnimation, val alignment: Alignment?) : DecorationSpec

/** A layout layer: `Modifier.layout`'s lambda measuring and placing the inner layer. */
internal data class LayoutLayerSpec(val element: raven.compose.ui.layout.LayoutLayerElement) : DecorationSpec

/** The default indication over the inner layer: none, hovered or pressed. */
internal data class IndicationSpec(val level: Int, val shape: Shape) : DecorationSpec

/**
 * A chain split for decorations: [decorations], outermost first, and the [segments] of the chain
 * around them. Segment 0 is what comes before the first decoration, and so is outside it; segment
 * `i` comes after decoration `i - 1`, and is the place of the layer inside it: decoration `i`, or the
 * own widget for the last. So there is always one segment more than decorations.
 */
internal class LayerPlan(val decorations: List<DecorationSpec>, val segments: List<List<Modifier.Element>>) {
    init {
        require(segments.size == decorations.size + 1)
    }

    companion object {
        /** The chain on the own widget alone, as without drawing modifiers. */
        fun none(modifier: Modifier): LayerPlan = LayerPlan(emptyList(), listOf(modifier.elements().filterNot { it.isDrawing }))
    }
}

private fun Modifier.elements(): List<Modifier.Element> = foldIn(ArrayList()) { list, element -> list.apply { add(element) } }

private val Modifier.Element.isDrawing: Boolean
    get() = this is BackgroundElement || this is BorderElement || this is ShadowElement || this is DrawBehindElement || this is BackgroundBrushElement ||
        this is DrawWithContentElement || this is DrawWithCacheElement

/**
 * Elements that act on the node wherever they are in the chain: what identifies it (its tag,
 * semantics, focus, requesters, layout id) and how its parent places it (alignment, fill, weight,
 * cell). They neither take a layer of their own nor break a run of drawing modifiers.
 */
internal val Modifier.Element.isNodeWide: Boolean
    get() = this is TestTagElement || this is SemanticsElement || this is FocusableElement || this is FocusPropertiesElement || this is FocusRequesterElement ||
        this is raven.compose.ui.layout.OnPositionedElement || this is raven.compose.ui.input.key.OnPreviewKeyEventElement ||
        this is TransitionRequesterElement || this is WidgetAttachedElement || this is LayoutIdElement ||
        this is AlignElement || this is FillElement || this is IntrinsicSizeElement || this is WeightElement || this is GridCellElement || this is MatchParentSizeElement

/** Elements that take the pointer or show something under it: a node's input goes to the layer of the first. */
internal val Modifier.Element.isInput: Boolean
    get() = this is InputElement || this is PointerHandlerElement || this is PointerHoverIconElement || this is TooltipElement

/**
 * Splits [modifier] into decorations. Walking from the left, drawing modifiers fill one `Border`:
 * a new one nests inside it when its part is already drawn (a second background), when the part
 * would be drawn below what is already drawn (a background after a border), or when the shape
 * differs; any element other than a drawing or node-wide one ends the run, so the next drawing
 * modifier nests inside it too. `drawBehind` is a decoration of its own, and so is a `clip` with
 * corners, so that what comes after it, drawings included, is inside its clip.
 */
internal fun planLayers(modifier: Modifier): LayerPlan {
    val decorations = ArrayList<DecorationSpec>()
    val segments = arrayListOf(ArrayList<Modifier.Element>())
    var open: BorderSpec? = null

    fun close() {
        open?.let { decorations[decorations.lastIndex] = it }
        open = null
    }

    fun startBorder(shape: Shape): BorderSpec {
        close()
        val spec = BorderSpec(shape)
        decorations += spec
        segments.add(ArrayList())
        return spec
    }

    for (element in modifier.elements()) {
        when (element) {
            is ShadowElement, is BackgroundElement, is BorderElement -> {
                val (part, shape) = when (element) {
                    is ShadowElement -> 0 to element.shape
                    is BackgroundElement -> 1 to element.shape
                    is BorderElement -> 2 to element.shape
                    else -> error("unreachable")
                }
                var spec = open
                if (spec == null || spec.has(part) || part < spec.highest || spec.shape != shape) spec = startBorder(shape)
                open = when (element) {
                    is ShadowElement -> spec.copy(shadow = element)
                    is BackgroundElement -> spec.copy(background = element)
                    is BorderElement -> spec.copy(outline = element)
                    else -> error("unreachable")
                }
                decorations[decorations.lastIndex] = open!!
            }
            is DrawBehindElement, is BackgroundBrushElement -> {
                close()
                decorations += DrawBehindSpec(if (element is BackgroundBrushElement) element.drawing else element as DrawBehindElement)
                segments.add(ArrayList())
            }
            is DrawWithContentElement, is DrawWithCacheElement -> {
                close()
                decorations += ContentDrawSpec(element as? DrawWithContentElement, element as? DrawWithCacheElement)
                segments.add(ArrayList())
            }
            is WrapContentElement -> {
                close()
                decorations += WrapSpec(element.horizontal, element.vertical)
                segments.add(ArrayList())
            }
            is IndicationShadeElement -> {
                close()
                decorations += IndicationSpec(element.level, element.shape)
                segments.add(ArrayList())
            }
            is ScrollLayerElement -> {
                close()
                decorations += ScrollSpec(element)
                segments.add(ArrayList())
            }
            is raven.compose.ui.layout.LayoutLayerElement -> {
                close()
                decorations += LayoutLayerSpec(element)
                segments.add(ArrayList())
            }
            is AnimateContentSizeElement -> {
                close()
                decorations += ContentSizeSpec(element.animation, element.alignment)
                segments.add(ArrayList())
            }
            is AspectRatioElement -> {
                close()
                decorations += AspectSpec(element.ratio, element.matchHeightConstraintsFirst)
                segments.add(ArrayList())
            }
            is ClipElement -> {
                close()
                if (element.shape == RectangleShape) {
                    segments.last() += element
                } else {
                    decorations += ClipSpec(element.shape)
                    segments.add(ArrayList())
                }
            }
            else -> {
                if (!element.isNodeWide) close()
                segments.last() += element
            }
        }
    }
    close()
    return LayerPlan(decorations, segments)
}

// ------------------------------------------------------------------------------------------------
// The widgets a decoration is made of.

/**
 * The Raven widgets of one decoration. [outer] is what holds it in place (in its parent, or in the
 * decoration around it), and [inner] is what the next layer goes in. A decoration is hidden from
 * screen readers (its children are its parent's), takes no input unless the node's input is put on
 * it, and has a reference to its [node] as its user handle, so a widget found under the pointer
 * leads to the node.
 */
internal sealed class Decoration(protected val node: RavenNode) {
    abstract val outer: Rid
    protected abstract val inner: Rid

    /** Whether this decoration can show [spec] by updating it in place. */
    abstract fun accepts(spec: DecorationSpec): Boolean

    abstract fun update(spec: DecorationSpec)

    /** Puts [widget] in this decoration, in place of the layer it held. */
    fun hold(widget: Rid) {
        release()
        Rwidget_insert_child(inner, widget, heldIndex)
    }

    /** Takes the layer it holds out, leaving it alive. */
    fun release() {
        if (Rwidget_is_valid(inner) != R_TRUE) return
        if (Rwidget_get_child_count(inner) <= heldIndex) return
        val held = Rwidget_get_child(inner, heldIndex)
        // (a widget of the decoration's own isn't the layer it holds)
        if (held != own) Rwidget_remove_child(inner, held)
    }

    /** A widget of the decoration's own among [inner]'s children, which [release] leaves; none by default. */
    protected open val own: Rid get() = R_INVALID_ID

    protected open val heldIndex: Int = 0

    /** How this decoration places the layer it holds: filling it, unless a size layer says otherwise. */
    open val innerPanel: PanelLayout get() = PanelLayout.Fill

    /** Frees what isn't a Raven widget. The widgets go when the outermost decoration is destroyed. */
    open fun dispose() {}

    protected fun hidden(widget: Rid): Rid = widget.also {
        Rwidget_set_accessible_role(it, R_ROLE_NONE)
        Rwidget_set_hit_testable(it, R_FALSE)
    }

    companion object {
        fun create(spec: DecorationSpec, node: RavenNode): Decoration = when (spec) {
            is BorderSpec -> BorderDecoration(node)
            is DrawBehindSpec -> DrawBehindDecoration(node)
            is ContentDrawSpec -> ContentDrawDecoration(node)
            is ClipSpec -> ClipDecoration(node)
            is WrapSpec -> WrapDecoration(node)
            is AspectSpec -> AspectDecoration(node)
            is ScrollSpec -> ScrollDecoration(node)
            is IndicationSpec -> IndicationDecoration(node)
            is ContentSizeSpec -> ContentSizeDecoration(node)
            is LayoutLayerSpec -> LayoutLayerDecoration(node)
        }.also { it.update(spec) }
    }
}

/** A `Border` drawing a shadow, a background and an outline, transparent where the chain draws none. */
private class BorderDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_BORDER)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    private var spec: BorderSpec? = null

    override fun accepts(spec: DecorationSpec): Boolean = spec is BorderSpec

    override fun update(spec: DecorationSpec) {
        spec as BorderSpec
        val before = this.spec
        this.spec = spec
        if (spec.background != before?.background) {
            val color = spec.background?.color?.takeIf { it.isSpecified } ?: Color.Transparent
            color.toRaven { r, g, b, a -> Rborder_set_background(outer, r, g, b, a) }
        }
        if (spec.outline != before?.outline) {
            val outline = spec.outline
            if (outline == null) {
                Rborder_set_outline(outer, 0f, 0f, 0f, 0f, 0f)
            } else {
                val color = if (outline.color.isSpecified) outline.color else ravenColor { r, g, b, a -> Rwidget_get_color(outer, R_COLOR_BORDER, r, g, b, a) }
                color.toRaven { r, g, b, a -> Rborder_set_outline(outer, outline.width.value, r, g, b, a) }
            }
        }
        if (spec.shape != before?.shape) {
            // Raven's corners are left to right, as `Start` and `End` are (as `Surface`'s).
            applyShapeCorners(outer, spec.shape) { r -> Rborder_set_corner_radius(outer, r[0], r[1], r[2], r[3]) }
        }
        if (spec.shadow != before?.shadow) {
            val elevation = spec.shadow?.elevation?.value ?: 0f
            Rborder_set_shadow(outer, elevation, 0f, elevation / 2)
            Rwidget_set_clipping(outer, if (spec.shadow?.clip == true) R_TRUE else R_FALSE)
        }
    }
}

/** An `Overlay` holding the inner layer at its own size, placed by the `wrapContent*` alignment. */
private class WrapDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_OVERLAY)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    private var panel = PanelLayout.Fill

    override val innerPanel: PanelLayout get() = panel

    override fun accepts(spec: DecorationSpec): Boolean = spec is WrapSpec

    override fun update(spec: DecorationSpec) {
        spec as WrapSpec
        panel = PanelLayout(
            LayoutAxis.None,
            spec.horizontal ?: PanelLayout.Fill.horizontal,
            spec.vertical ?: PanelLayout.Fill.vertical,
        )
    }
}

/**
 * A ScrollBox around the inner layer, which it scrolls: what comes before it in the chain sizes the
 * view, the rest scrolls inside. Unlike the other decorations it takes the pointer (the wheel, a
 * finger) and keeps the ScrollBox's role, so the composable scrolls for the user, a screen reader
 * and a test. Its state follows it through the follower the element makes, read by the host once a
 * frame as a node's follower is.
 */
internal class ScrollDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = Rwidget_create(R_WIDGET_SCROLL_BOX).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    private var element: ScrollLayerElement? = null
    private var follower: WidgetFollower? = null

    override val innerPanel: PanelLayout
        get() = if (element?.vertical != false) {
            PanelLayout(LayoutAxis.Vertical, horizontal = PanelLayout.Fill.horizontal, mainAxis = MainAxis.Scrolling)
        } else {
            PanelLayout(LayoutAxis.Horizontal, vertical = PanelLayout.Fill.vertical, mainAxis = MainAxis.Scrolling)
        }

    /** The scroll box, for a test's scrolling of the composable. */
    val box: Rid get() = outer

    override fun accepts(spec: DecorationSpec): Boolean = spec is ScrollSpec && spec.element.vertical == element?.vertical

    override fun update(spec: DecorationSpec) {
        val element = (spec as ScrollSpec).element
        val before = this.element
        this.element = element
        if (before == null) Rscroll_box_set_orientation(outer, if (element.vertical) R_VERTICAL else R_HORIZONTAL)
        val follower = follower ?: element.follower().also {
            follower = it
            it.attach(outer)
            node.host?.followedLayers?.put(outer, it)
        }
        if (before?.state !== element.state) element.retarget(follower)
        // A disabled one takes every scroll the user makes, so the box doesn't move; the state's still does.
        if (before?.enabled != element.enabled) {
            if (element.enabled) raven.compose.ui.input.nestedscroll.installNestedScroll(outer) else Rscroll_box_set_scroll_hook(outer, takeEveryScroll, null)
        }
    }

    override fun dispose() {
        follower?.let { if (Rwidget_is_valid(outer) == R_TRUE) it.detach(outer) }
        node.host?.followedLayers?.remove(outer)
        follower = null
    }

    companion object {
        private val takeEveryScroll = staticCFunction {
                _: Rid, phase: RScrollHookPhase, _: RScrollSource, availableX: Float, availableY: Float,
                consumedX: CPointer<FloatVar>?, consumedY: CPointer<FloatVar>?, _: COpaquePointer? ->
            if (phase == R_SCROLL_HOOK_PRE) {
                consumedX!![0] = availableX
                consumedY!![0] = availableY
            }
        }
    }
}

/**
 * An `Overlay` holding the inner layer under a hidden shade, compose-raven's default indication: the
 * theme's hover or press colour, faint so the content shows through, over it while it is hovered
 * or pressed (spec section 6, Interaction and semantics).
 */
private class IndicationDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_OVERLAY)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    private val shade: Rid = hidden(Rwidget_create(R_WIDGET_BORDER)).also {
        Rwidget_set_accessible_hidden(it, R_TRUE)
        Rwidget_insert_child(outer, it, 0)
    }
    override val own: Rid get() = shade
    private var level = -1
    private var shape: Shape? = null

    override fun accepts(spec: DecorationSpec): Boolean = spec is IndicationSpec

    override fun update(spec: DecorationSpec) {
        spec as IndicationSpec
        if (spec.shape != shape) {
            shape = spec.shape
            applyShapeCorners(shade, spec.shape) { r -> Rborder_set_corner_radius(shade, r[0], r[1], r[2], r[3]) }
        }
        val level = spec.level
        if (level == this.level) return
        this.level = level
        val color = when (level) {
            1 -> ravenColor { r, g, b, a -> Rwidget_get_color(shade, R_COLOR_ROW_HOVERED, r, g, b, a) }.let { it.copy(alpha = minOf(it.alpha, 0.16f)) }
            2 -> ravenColor { r, g, b, a -> Rwidget_get_color(shade, R_COLOR_CONTROL_PRESSED, r, g, b, a) }.let { it.copy(alpha = minOf(it.alpha, 0.26f)) }
            else -> Color.Transparent
        }
        color.toRaven { r, g, b, a -> Rborder_set_background(shade, r, g, b, a) }
    }
}

/**
 * An `Overlay` clipping the inner layer, which fills it, sized as its [ContentSizeAnimation] says:
 * once a frame it reads the inner layer's desired size, tells the animation, and fixes its own size
 * to the one shown (none at rest, so it is its content's).
 */
private class ContentSizeDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_OVERLAY)).also {
        CallbackRegistry.register(it, node)
        Rwidget_set_clipping(it, R_TRUE)
    }
    override val inner: Rid get() = outer
    private var animation: ContentSizeAnimation? = null
    private var shown = -2f to -2f
    private var panel = PanelLayout.Fill

    override val innerPanel: PanelLayout get() = panel

    private val follower = object : WidgetFollower {
        override fun attach(widget: Rid) {}

        override fun follow(widget: Rid) {
            if (Rwidget_get_child_count(widget) == 0) return
            memScoped {
                val w = alloc<FloatVar>()
                val h = alloc<FloatVar>()
                Rwidget_get_desired_size(Rwidget_get_child(widget, 0), w.ptr, h.ptr)
                animation?.contentSize(w.value, h.value)
            }
            apply(widget)
        }

        override fun settle(widget: Rid) = apply(widget)

        override fun isSettling(widget: Rid): Boolean = animation?.isMoving == true

        override fun detach(widget: Rid) {}
    }

    private fun apply(widget: Rid) {
        val animation = animation ?: return
        val size = animation.shownWidth to animation.shownHeight
        if (size == shown) return
        shown = size
        Rwidget_set_size(widget, size.first, size.second)
    }

    override fun accepts(spec: DecorationSpec): Boolean = spec is ContentSizeSpec

    override fun update(spec: DecorationSpec) {
        val before = animation
        animation = (spec as ContentSizeSpec).animation
        panel = spec.alignment?.let { PanelLayout(LayoutAxis.None, it.horizontal, it.vertical) } ?: PanelLayout.Fill
        if (before == null) node.host?.followedLayers?.put(outer, follower)
    }

    override fun dispose() {
        node.host?.followedLayers?.remove(outer)
    }
}

/**
 * A Raven custom widget with layout callbacks, `Modifier.layout`'s: its lambda measures the inner
 * layer and places it, with `Layout`'s two passes and constraints.
 */
private class LayoutLayerDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_CUSTOM)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer

    override fun accepts(spec: DecorationSpec): Boolean = spec is LayoutLayerSpec

    override fun update(spec: DecorationSpec) = raven.compose.ui.layout.setLayoutLayer(outer, (spec as LayoutLayerSpec).element)

    override fun dispose() = raven.compose.ui.layout.clearLayoutLayer(outer)
}

/** A SizeBox sized by its aspect ratio, the inner layer filling it. */
private class AspectDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_SIZE_BOX)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    private var spec: AspectSpec? = null

    override fun accepts(spec: DecorationSpec): Boolean = spec is AspectSpec

    override fun update(spec: DecorationSpec) {
        spec as AspectSpec
        if (spec == this.spec) return
        this.spec = spec
        Rsize_box_set_aspect_ratio(outer, spec.ratio)
        Rsize_box_set_aspect_sizing(outer, if (spec.heightFirst) R_ASPECT_SIZING_HEIGHT_FIRST else R_ASPECT_SIZING_WIDTH_FIRST)
    }
}

/** A transparent `Border` clipping the inner layer to its bounds, with the shape's corners. */
private class ClipDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_BORDER)).also {
        CallbackRegistry.register(it, node)
        Rwidget_set_clipping(it, R_TRUE)
    }
    override val inner: Rid get() = outer
    private var shape: Shape? = null

    override fun accepts(spec: DecorationSpec): Boolean = spec is ClipSpec

    override fun update(spec: DecorationSpec) {
        spec as ClipSpec
        if (spec.shape == shape) return
        shape = spec.shape
        applyShapeCorners(outer, spec.shape) { r -> Rwidget_set_clip_radii(outer, r[0], r[1], r[2], r[3]) }
    }
}

/**
 * An `Overlay` holding a custom widget that runs the drawing, under the inner layer. The custom
 * widget asks for no size, so the Overlay is as large as the layer, and the drawing fills it.
 */
private class DrawBehindDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_OVERLAY)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    override val heldIndex: Int = 1
    private val canvas: Rid = hidden(Rwidget_create(R_WIDGET_CUSTOM))
    private val observer = SnapshotStateObserver { it() }
    private var onDraw: DrawScope.() -> Unit = {}
    private val invalidate: (Unit) -> Unit = { if (Rwidget_is_valid(canvas) == R_TRUE) Rwidget_invalidate(canvas) }

    init {
        Rwidget_set_accessible_hidden(canvas, R_TRUE)
        Rwidget_insert_child(outer, canvas, 0)
        Rcustom_set_paint_callback(canvas, onPaint, CallbackRegistry.register(canvas, this))
        observer.start()
    }

    override fun accepts(spec: DecorationSpec): Boolean = spec is DrawBehindSpec

    override fun update(spec: DecorationSpec) {
        val draw = (spec as DrawBehindSpec).element.onDraw
        if (draw == onDraw) return
        onDraw = draw
        Rwidget_invalidate(canvas)
    }

    fun paint(painter: CPointer<RPainter>, width: Float, height: Float) {
        val host = node.host ?: return
        try {
            val direction = if (Rwidget_get_direction(canvas) == R_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
            val scope = DrawScope(painter, host, Size(width, height), direction, canvas)
            observer.observeReads(Unit, invalidate) { scope.onDraw() }
        } catch (t: Throwable) {
            host.reportError(t)
        }
    }

    override fun dispose() {
        observer.stop()
        observer.clear()
    }

    companion object {
        private val onPaint = staticCFunction { _: Rid, painter: CPointer<RPainter>?, width: Float, height: Float, userData: COpaquePointer? ->
            if (painter != null) userData!!.callbackTarget<DrawBehindDecoration>().paint(painter, width, height)
        }
    }
}

/**
 * An `Overlay` holding a hidden canvas, the inner layer, then another hidden canvas over it: each
 * runs the `drawWithContent` lambda (or `drawWithCache`'s drawing) and draws its half of it, split
 * at `drawContent()`. The canvases take no input and have no size of their own.
 */
private class ContentDrawDecoration(node: RavenNode) : Decoration(node) {
    override val outer: Rid = hidden(Rwidget_create(R_WIDGET_OVERLAY)).also { CallbackRegistry.register(it, node) }
    override val inner: Rid get() = outer
    override val heldIndex: Int = 1
    private val behind: Rid = hidden(Rwidget_create(R_WIDGET_CUSTOM))
    private val over: Rid = hidden(Rwidget_create(R_WIDGET_CUSTOM))
    // (the over canvas is at the held index while nothing is held: release leaves it)
    override val own: Rid get() = over
    private val observer = SnapshotStateObserver { it() }
    private var spec: ContentDrawSpec? = null
    // drawWithCache's drawing, and the size it was built for
    private var cached: DrawResult? = null
    private var cachedSize: Size? = null
    private val invalidate: (Any) -> Unit = { repaint() }
    private val dropCache: (Any) -> Unit = {
        cached = null
        repaint()
    }

    private class Half(val decoration: ContentDrawDecoration, val over: Boolean)

    init {
        for (canvas in listOf(behind, over)) Rwidget_set_accessible_hidden(canvas, R_TRUE)
        Rwidget_insert_child(outer, behind, 0)
        Rwidget_insert_child(outer, over, 1)
        Rcustom_set_paint_callback(behind, onPaint, CallbackRegistry.register(behind, Half(this, false)))
        Rcustom_set_paint_callback(over, onPaint, CallbackRegistry.register(over, Half(this, true)))
        observer.start()
    }

    private fun repaint() {
        for (canvas in listOf(behind, over)) if (Rwidget_is_valid(canvas) == R_TRUE) Rwidget_invalidate(canvas)
    }

    override fun accepts(spec: DecorationSpec): Boolean = spec is ContentDrawSpec

    override fun update(spec: DecorationSpec) {
        spec as ContentDrawSpec
        if (spec == this.spec) return
        if (spec.cache != this.spec?.cache) cached = null
        this.spec = spec
        repaint()
    }

    /** The drawing to run: drawWithContent's lambda, or what drawWithCache's block built for [size]. */
    private fun drawing(size: Size, direction: LayoutDirection): (ContentDrawScope.() -> Unit)? {
        val spec = spec ?: return null
        spec.content?.let { return it.onDraw }
        val cache = spec.cache ?: return null
        if (cached == null || cachedSize != size) {
            cachedSize = size
            var built: DrawResult? = null
            observer.observeReads(CacheKey, dropCache) { built = cache.build(CacheDrawScope(size, direction)) }
            cached = built
        }
        return cached?.draw
    }

    fun paint(painter: CPointer<RPainter>, width: Float, height: Float, overHalf: Boolean) {
        val host = node.host ?: return
        val canvas = if (overHalf) over else behind
        try {
            val direction = if (Rwidget_get_direction(canvas) == R_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
            val size = Size(width, height)
            val draw = drawing(size, direction) ?: return
            val scope = ContentDrawScope(painter, host, size, direction, canvas, overHalf)
            observer.observeReads(if (overHalf) OverKey else BehindKey, invalidate) { scope.draw() }
        } catch (t: Throwable) {
            host.reportError(t)
        }
    }

    override fun dispose() {
        observer.stop()
        observer.clear()
    }

    companion object {
        private val CacheKey = Any()
        private val BehindKey = Any()
        private val OverKey = Any()

        private val onPaint = staticCFunction { _: Rid, painter: CPointer<RPainter>?, width: Float, height: Float, userData: COpaquePointer? ->
            if (painter != null) {
                val half = userData!!.callbackTarget<Half>()
                half.decoration.paint(painter, width, height, half.over)
            }
        }
    }
}

/** Destroys [decorations], outermost first, freeing what isn't a widget: the outermost takes the others with it. */
internal fun destroyDecorations(decorations: List<Decoration>) {
    decorations.forEach { it.dispose() }
    decorations.firstOrNull()?.outer?.let { if (Rwidget_is_valid(it) == R_TRUE) Rwidget_destroy(it) }
}
