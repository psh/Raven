@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.native.toRavenString
import raven.compose.ui.unit.LayoutDirection
import raven.cinterop.Rwidget_is_focusable
import raven.cinterop.R_ROLE_NONE
import raven.cinterop.Rwidget_get_accessible_role
import raven.cinterop.R_DIRECTION_LTR
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.R_DIRECTION_INHERIT
import raven.cinterop.Rwidget_set_direction
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.nestedscroll.NestedScrollConnection
import raven.compose.ui.input.nestedscroll.NestedScrollSource
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import raven.cinterop.Rwidget_get_rect
import raven.compose.ui.input.pointer.PointerEventListenerElement
import raven.compose.ui.input.pointer.PointerInputSession
import raven.compose.ui.input.pointer.SuspendingPointerInputElement
import raven.compose.ui.unit.IntSize
import androidx.compose.runtime.ComposeNodeLifecycleCallback
import kotlinx.cinterop.COpaquePointer
import raven.cinterop.RAccessibleRole
import raven.cinterop.REvent
import raven.cinterop.RCursor
import raven.cinterop.R_FALSE
import raven.cinterop.R_HALIGN_CENTER
import raven.cinterop.R_HALIGN_FILL
import raven.cinterop.R_ROLE_AUTO
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_CHECKBOX
import raven.cinterop.R_WIDGET_COMBO_BOX
import raven.cinterop.R_WIDGET_HBOX
import raven.cinterop.R_WIDGET_LABEL
import raven.cinterop.R_WIDGET_SLIDER
import raven.cinterop.R_WIDGET_SPIN_BOX
import raven.cinterop.R_WIDGET_TEXT_INPUT
import raven.cinterop.R_WIDGET_WRAP_BOX
import raven.cinterop.Rid
import raven.cinterop.Rslot_set_halign
import raven.cinterop.Rwidget_destroy
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwindow_get_focused_widget
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_remove_child
import raven.cinterop.Rwidget_insert_child
import raven.cinterop.Rwidget_get_child_count
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_type
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwidget_set_accessible_hidden
import raven.cinterop.Rwidget_set_accessible_labelled_by
import raven.cinterop.Rwidget_set_accessible_name
import raven.cinterop.Rwidget_set_accessible_role
import raven.cinterop.Rwidget_set_cursor
import raven.cinterop.Rwidget_set_event_callback
import raven.cinterop.Rwidget_set_focusable
import raven.cinterop.Rwidget_set_font
import raven.cinterop.Rwidget_set_hit_testable
import raven.cinterop.Rwidget_set_material
import raven.cinterop.Rwidget_set_tooltip
import raven.compose.ui.graphics.Material
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.semantics.SemanticsElement
import raven.compose.ui.semantics.LiveRegionMode
import raven.cinterop.Rwidget_set_accessible_checked
import raven.compose.ui.semantics.accessibilityCalls
import raven.compose.ui.text.font.font
import raven.native.CallbackRegistry
import kotlin.time.Duration

/** What kind of children a widget takes. Raven keeps this in private flags, so each composable states it. */
@InternalComposeRavenApi
public enum class ChildKind {
    /** Leaf widgets: Label, Slider, ... */
    None,

    /** Border, SizeBox, Button, Expander, BackgroundBlur: Raven destroys the old child on a second insert. */
    Single,

    /** Panels: VBox, HBox, Overlay, ... */
    Many,

    /**
     * A DockArea: each child is added at the end and docked as its slot says, its place Raven's
     * from then on, so the order of the children means nothing; and a panel torn off into a window
     * of its own leaves the area's children until it is docked again.
     */
    Docked,

    /**
     * A widget that holds each child somewhere of its own, by the child's [RavenNode.slotKey]: its
     * [RavenNode.childPlacer] puts each one there and takes it away, and the order of the children
     * means nothing.
     */
    Placed,
}

/** Where a [ChildKind.Placed] widget's children go. */
@InternalComposeRavenApi
public interface ChildPlacer {
    /** [child] was inserted into [parent] (or its [slot][RavenNode.slotKey] changed): put its widget in its slot. */
    public fun place(parent: RavenNode, child: RavenNode)

    /** [child], whose slot was [slotKey], leaves [parent]: take its widget out of the slot, if it's still there. */
    public fun unplace(parent: RavenNode, child: RavenNode, slotKey: Any?)
}

/**
 * The node behind one Raven widget. The factory of a composable creates the widget, and the node
 * owns it from then on: [onRelease] destroys it, and Raven's destroy callback then disposes the
 * node's [StableRef][kotlinx.cinterop.StableRef].
 *
 * Nodes made through the binding layer know their [host], which receives what their callbacks
 * throw and checks their controlled values. A [content node][isContentNode] is the internal panel
 * that holds a single-child widget's content. A [popup][isPopup] (a `DropdownMenu`'s Menu) is a
 * child of its parent in Compose only: Raven keeps it out of the parent's widget, and opens it as a
 * popup. [defaultRole] is the accessible role its composable gives it, or [R_ROLE_AUTO] for Raven's
 * own, which `Modifier.semantics` overrides.
 */
@InternalComposeRavenApi
public class RavenNode internal constructor(
    public val widget: Rid,
    internal val childKind: ChildKind,
    internal val host: RavenHost? = null,
    public val isContentNode: Boolean = false,
    /** The composable's name, for warnings and a test's leak report. */
    public val name: String = "a widget",
    public val isPopup: Boolean = false,
    internal val defaultRole: RAccessibleRole = R_ROLE_AUTO,
) : ComposeNodeLifecycleCallback {
    /** The `user_data` of the widget's callbacks: a reference to this node. */
    internal val userData: COpaquePointer = CallbackRegistry.register(widget, this)

    /** The node this one is inserted into, which places it. */
    internal var parent: RavenNode? = null

    /** How this node places its children. Changing it places them again. */
    internal var panelLayout: PanelLayout = PanelLayout.Box
        set(value) {
            if (value == field) return
            field = value
            children.forEach { it.applyLayout() }
        }

    private var modifier = FoldedModifier()

    // The chain as given, to plan its layers again when decorations are refused after it was set.
    private var chain: Modifier = Modifier

    /**
     * One widget of the node, its own or a decoration's, with the part of the chain placed on it and
     * what Raven was last told about it. A widget's slot stays with it when it moves to another
     * parent, so what was applied stays true.
     */
    internal class Layer(val widget: Rid) {
        var folded = FoldedModifier()
        var appliedSlot = SlotLayout.RavenDefault
        var appliedAlpha = 1f
        var appliedTransform: RenderTransformElement? = null
        var appliedMaterial: Material? = null
        var appliedClip = false
        var appliedClipShape: raven.compose.ui.graphics.Shape? = null
    }

    private val ownLayer = Layer(widget)

    // The node's decorations, outermost first, and its layers: theirs, then its own widget's.
    private var decorations: List<Decoration> = emptyList()
    private var layers: List<Layer> = listOf(ownLayer)

    /**
     * The widget the parent holds: the outermost decoration, or the node's own widget when its
     * chain draws nothing. Everything about the node's place (inserting, moving, measuring) uses it.
     */
    @InternalComposeRavenApi
    public val outerWidget: Rid get() = layers.first().widget

    /** The widget that takes the node's input: the layer of the first input element in the chain. */
    internal var inputWidget: Rid = widget
        private set

    // Why this node keeps its own widget alone (a docked panel), or null when it may have decorations.
    private var decorationsRefused: String? = if (isContentNode || isPopup) "Raven places it itself" else null

    /**
     * Keeps the node's own widget alone, for a parent that holds it by identity (a docked panel, a
     * node graph's node, a window's island): its drawing modifiers are ignored, with a warning.
     */
    internal fun refuseDecorations(reason: String) {
        if (decorationsRefused != null) return
        decorationsRefused = reason
        if (decorations.isNotEmpty()) setModifier(chain)
    }

    /** What a `Layout` measures and places its children by; null for any other node. */
    internal var measurePolicy: raven.compose.ui.layout.MeasurePolicy? = null

    /** The id of `Modifier.layoutId`, which a `Layout`'s policy reads from its children. */
    internal val layoutId: Any? get() = modifier.layoutId

    /** The tag of `Modifier.testTag`, for test finders. */
    public val testTag: String? get() = modifier.testTag

    /** The opacity last given the node's own widget (1 without one): Raven has no getter, for tests. */
    @InternalComposeRavenApi
    public val appliedAlpha: Float get() = ownLayer.appliedAlpha

    /** The node this one is a child of, for tests and the UI tools. */
    @InternalComposeRavenApi
    public val parentNode: RavenNode? get() = parent

    /** The render transform last given the node's own widget, null for none: Raven has no getter, for tests. */
    @InternalComposeRavenApi
    public val appliedRenderTransform: RenderTransformElement? get() = ownLayer.appliedTransform

    /**
     * The scroll box that scrolls the node's content: its first scroll layer's (`verticalScroll`),
     * else its own widget. For tests' scrolling.
     */
    @InternalComposeRavenApi
    public val scrollWidget: Rid get() = decorations.firstNotNullOfOrNull { (it as? ScrollDecoration)?.box } ?: widget

    /** The widgets of the node's decorations, outermost first; none when its chain draws nothing. For tests. */
    @InternalComposeRavenApi
    public val decorationWidgets: List<Rid> get() = layers.dropLast(1).map { it.widget }

    /**
     * Gives Raven, for each layer, the opacity, render transform, material and clipping the part of
     * the chain on it makes now: its alpha times its graphics layer's, and the layer's transform (run
     * now, its origin a fraction of the widget's size) or else the chain's own, scaled by `scale`
     * about the middle (or the layer's origin). Run as the chain changes, and once a frame for a node
     * with a graphics layer or a scale.
     */
    internal fun applyDrawing() {
        var rotation = 0f
        var rotationOrigin = raven.compose.ui.graphics.TransformOrigin.Center
        for (layer in layers) {
            val folded = layer.folded
            var alpha = folded.alpha
            var transform = folded.renderTransform
            val size by lazy { widgetSize(layer.widget).let { it.width.toFloat() to it.height.toFloat() } }
            folded.layer?.let { graphics ->
                val values = raven.compose.ui.graphics.GraphicsLayerValues().apply(graphics.block)
                alpha *= values.alpha.coerceIn(0f, 1f)
                if (values.rotationZ != 0f) {
                    rotation += values.rotationZ
                    rotationOrigin = values.transformOrigin
                }
                val (w, h) = size
                transform = RenderTransformElement(
                    values.translationX, values.translationY, values.scaleX, values.scaleY,
                    values.transformOrigin.pivotFractionX * w, values.transformOrigin.pivotFractionY * h,
                ).takeUnless { it.isIdentity }
            }
            if (folded.scaleX != 1f || folded.scaleY != 1f) {
                val (w, h) = size
                val base = transform ?: RenderTransformElement(originX = w / 2, originY = h / 2)
                transform = base.copy(scaleX = base.scaleX * folded.scaleX, scaleY = base.scaleY * folded.scaleY).takeUnless { it.isIdentity }
            }
            if (alpha != layer.appliedAlpha) {
                drawCalls.setAlpha(layer.widget, alpha)
                layer.appliedAlpha = alpha
            }
            if (transform != layer.appliedTransform) {
                drawCalls.setRenderTransform(layer.widget, transform ?: RenderTransformElement())
                layer.appliedTransform = transform
            }
            // A material left out of the chain is the theme's again.
            if (folded.material != layer.appliedMaterial) {
                Rwidget_set_material(layer.widget, (folded.material ?: Material.Default).toRaven())
                layer.appliedMaterial = folded.material
            }
            if (folded.clipToBounds != layer.appliedClip) {
                drawCalls.setClipping(layer.widget, folded.clipToBounds)
                layer.appliedClip = folded.clipToBounds
            }
            // A `clip` in a layer's own part of the chain: only where the node takes no decorations,
            // as a `clip` with corners is otherwise a decoration of its own (Decorations.kt).
            val clipShape = folded.clipShape?.takeUnless { it == raven.compose.ui.graphics.RectangleShape }
            if (clipShape != layer.appliedClipShape) {
                if (clipShape != null) {
                    raven.compose.ui.graphics.applyShapeCorners(layer.widget, clipShape) { r -> drawCalls.setClipRadii(layer.widget, r) }
                } else {
                    drawCalls.setClipRadii(layer.widget, FloatArray(4))
                }
                layer.appliedClipShape = clipShape
            }
        }
        applyRotation(rotation, rotationOrigin)
    }

    // The turn last given an image's picture.
    private var appliedRotation = 0f
    private var appliedRotationOrigin = raven.compose.ui.graphics.TransformOrigin.Center

    /** A graphics layer's rotationZ: an image's picture turned; anything else stays upright, with a warning. */
    private fun applyRotation(degrees: Float, origin: raven.compose.ui.graphics.TransformOrigin) {
        if (type != raven.cinterop.R_WIDGET_IMAGE) {
            if (degrees != 0f) warnOnce("$name: Raven turns only an Image's or an Icon's picture, so its rotation is ignored")
            return
        }
        if (degrees == appliedRotation && origin == appliedRotationOrigin) return
        appliedRotation = degrees
        appliedRotationOrigin = origin
        drawCalls.setImageRotation(widget, degrees, origin.pivotFractionX, origin.pivotFractionY)
    }

    internal fun setModifier(value: Modifier) {
        chain = value
        val previous = modifier
        val previousOuter = outerWidget
        modifier = fold(value)
        val plan = if (decorationsRefused == null) planLayers(value) else LayerPlan.none(value)
        decorationsRefused?.let { reason ->
            // (a `clip` stays, on the own widget: only its children are cut)
            if (planLayers(value).decorations.any { it !is ClipSpec }) warnOnce("$name: $reason, so its drawing modifiers are ignored")
        }
        arrangeLayers(plan.decorations)
        // (new decorations take the node's direction; see setDirection)
        if (appliedDirection != R_DIRECTION_INHERIT) layers.forEach { Rwidget_set_direction(it.widget, appliedDirection) }
        // Each layer takes the part of the chain just outside it; an inner layer leaves the node-wide
        // part (its place in the parent, its identity) to the outermost layer and the own widget.
        layers.forEachIndexed { i, layer ->
            val segment = plan.segments[i].let { if (i == 0) it else it.filterNot { element -> element.isNodeWide } }
            layer.folded = fold(segment.fold(Modifier as Modifier) { chain, element -> chain then element })
        }
        val outerChanged = outerWidget != previousOuter
        if (modifier.appearTransition != previous.appearTransition || outerChanged) {
            if (outerChanged && previous.appearTransition != null && Rwidget_is_valid(previousOuter) == R_TRUE) appearCalls.set(previousOuter, null, Duration.ZERO)
            setAppearTransition(modifier.appearTransition)
        }
        if (layers.any { it.folded.layer != null || it.folded.scaleX != 1f || it.folded.scaleY != 1f }) host?.layerNodes?.add(this) else host?.layerNodes?.remove(this)
        applyDrawing()
        val firstInput = plan.segments.indexOfFirst { segment -> segment.any { it.isInput } }
        applyInput(previous, layers[if (firstInput < 0) layers.lastIndex else firstInput].widget)
        applySemantics(previous)
        if (modifier.positioned.isNotEmpty()) host?.positionedNodes?.add(this) else if (previous.positioned.isNotEmpty()) host?.positionedNodes?.remove(this)
        if (modifier.transitionRequesters != previous.transitionRequesters) {
            previous.transitionRequesters.forEach { if (it.widget == widget) it.widget = null }
            modifier.transitionRequesters.forEach { it.widget = widget }
        }
        if (modifier.attached != previous.attached) {
            previous.attached.forEach { it.detach(widget) }
            modifier.attached.forEach { it.attach(widget) }
        }
        applyLayout()
    }

    /**
     * Makes the node's decorations those [specs] describe: updated in place when they are the same
     * kinds in the same order, or else made again, with the own widget moved into the innermost (or
     * back into the parent) and the new outer widget put where the old one was in the parent, so the
     * own widget and its state (text, caret, focus, scroll) survive.
     */
    private fun arrangeLayers(specs: List<DecorationSpec>) {
        if (specs.size == decorations.size && specs.indices.all { decorations[it].accepts(specs[it]) }) {
            decorations.forEachIndexed { i, decoration -> decoration.update(specs[i]) }
            return
        }
        val oldOuter = outerWidget
        // Raven drops the focus of a widget taken out of its parent: the own widget, or a widget in
        // it, that has it takes it back once it is in place again.
        val focused = focusedWithin()
        // Where the old outer widget is in the parent, taken out of it.
        val parentWidget = parent?.widget
        val at = if (parentWidget != null && Rwidget_get_parent(oldOuter) == parentWidget) {
            (0 until Rwidget_get_child_count(parentWidget)).first { Rwidget_get_child(parentWidget, it) == oldOuter }.also {
                Rwidget_remove_child(parentWidget, oldOuter)
            }
        } else {
            null
        }
        decorations.lastOrNull()?.release()
        destroyDecorations(decorations)
        decorations = specs.map { Decoration.create(it, this) }
        decorations.zipWithNext { outer, inner -> outer.hold(inner.outer) }
        decorations.lastOrNull()?.hold(widget)
        layers = decorations.map { Layer(it.outer) } + ownLayer
        if (at != null && parentWidget != null) Rwidget_insert_child(parentWidget, outerWidget, at)
        if (focused != null && Rwidget_is_valid(focused) == R_TRUE) Rwidget_focus(focused)
    }

    /** The focused widget when it is the own widget or inside it, else null. */
    private fun focusedWithin(): Rid? {
        val window = Rwidget_get_window(widget)
        if (window == R_INVALID_ID || window == 0u) return null
        var walk = Rwindow_get_focused_widget(window)
        val focused = walk
        while (walk != R_INVALID_ID && walk != 0u) {
            if (walk == widget) return focused
            walk = Rwidget_get_parent(walk)
        }
        return null
    }

    /**
     * Gives Raven the semantics that changed. What a chain drops goes back to Raven's own: the name
     * and role it finds for the widget, no description, not hidden.
     */
    private fun applySemantics(previous: FoldedModifier) {
        val now = modifier.semantics ?: NO_SEMANTICS
        val before = previous.semantics ?: NO_SEMANTICS
        if (now == before) return
        if (now.contentDescription != before.contentDescription) {
            Rwidget_set_accessible_name(widget, now.contentDescription)
            // An input named by its description takes no label from the Text after it.
            parent?.labelInputs()
        }
        if (now.description != before.description) accessibilityCalls.setDescription(widget, now.description)
        val bare = defaultRole == R_ROLE_AUTO && typeRole == R_ROLE_NONE
        val role = now.ravenRole(defaultRole, bare)
        if (role != before.ravenRole(defaultRole, bare)) Rwidget_set_accessible_role(widget, role)
        if (now.isHidden != before.isHidden) Rwidget_set_accessible_hidden(widget, if (now.isHidden) R_TRUE else R_FALSE)
        if (now.checked != before.checked) Rwidget_set_accessible_checked(widget, now.checked)
        // merged, cleared or live: read again each frame, as descendants' texts change on their own
        if (now.followsDescendants) host?.semanticNodes?.add(this) else if (before.followsDescendants) {
            host?.semanticNodes?.remove(this)
            showDescendants()
        }
        // Raven's press callback is there only while there is an action: it makes the widget pressable.
        setHandler(AccessiblePress, now.onClick)
        if (now.onClick != null && before.onClick == null) AccessiblePress.register(this)
        if (now.onClick == null && before.onClick != null) AccessiblePress.unregister(this)
    }

    // The children this node hid from screen readers while merging, and the name it gave itself.
    private var hiddenChildren: List<RavenNode> = emptyList()
    private var mergedName: String? = null
    // What a live region last read, and whether it has read anything yet.
    private var liveText: String? = null
    private var liveRead = false

    /** The texts a screen reader would read in this node and below, in order: Texts' text and names set. */
    private fun descendantTexts(into: MutableList<String>) {
        val own = modifier.semantics?.contentDescription ?: if (Rwidget_get_type(widget) == raven.cinterop.R_WIDGET_LABEL) raven.cinterop.Rlabel_get_text(widget).toRavenString() else null
        if (!own.isNullOrBlank()) into += own
        children.filterNot { it.isPopup }.forEach { it.descendantTexts(into) }
    }

    /**
     * Once a frame, for a merged, cleared or live node: names it from its descendants (merged), hides
     * them from screen readers (merged or cleared), and announces a live region's text when it changed.
     */
    internal fun refreshSemantics() {
        if (Rwidget_is_valid(widget) != R_TRUE) return
        val semantics = modifier.semantics ?: return
        val shown = children.filterNot { it.isPopup }
        if (semantics.mergeDescendants || semantics.clearDescendants) {
            val name = semantics.contentDescription ?: if (semantics.mergeDescendants) buildList { shown.forEach { it.descendantTexts(this) } }.joinToString(", ").ifEmpty { null } else null
            if (name != mergedName) {
                mergedName = name
                Rwidget_set_accessible_name(widget, name)
            }
            if (shown != hiddenChildren) {
                (hiddenChildren - shown.toSet()).forEach { it.showToScreenReaders() }
                shown.forEach { Rwidget_set_accessible_hidden(it.outerWidget, R_TRUE) }
                hiddenChildren = shown
            }
        }
        semantics.liveRegion?.let { mode ->
            val text = buildList { descendantTexts(this) }.joinToString(", ")
            if (liveRead && text != liveText && text.isNotEmpty()) accessibilityCalls.announce(text, mode == LiveRegionMode.Assertive)
            liveText = text
            liveRead = true
        }
    }

    /** Undoes what merging did: the children shown to screen readers again, as their own semantics say. */
    private fun showDescendants() {
        hiddenChildren.forEach { it.showToScreenReaders() }
        hiddenChildren = emptyList()
        if (mergedName != null) {
            mergedName = null
            Rwidget_set_accessible_name(widget, modifier.semantics?.contentDescription)
        }
        liveRead = false
    }

    private fun showToScreenReaders() {
        if (Rwidget_is_valid(outerWidget) == R_TRUE) Rwidget_set_accessible_hidden(outerWidget, if (modifier.semantics?.isHidden == true) R_TRUE else R_FALSE)
    }

    private val type by lazy { Rwidget_get_type(widget) }

    /** The node's `onPreviewKeyEvent` handlers, the outer first. */
    internal val previewKeyHandlers: List<(raven.compose.ui.input.key.KeyEvent) -> Boolean> get() = modifier.previewKeys

    // Whether the node has left the composition, for LayoutCoordinates.isAttached.
    private var released = false
    // The rectangle last reported to onSizeChanged and onGloballyPositioned (x, y in the window, w, h).
    private var reportedRect: FloatArray? = null
    private var reportedSize: raven.compose.ui.unit.IntSize? = null

    /** The outermost widget's rectangle in the window, logical units: x, y, width, height, and the window's scale. */
    private fun windowRect(widget: Rid): FloatArray = kotlinx.cinterop.memScoped {
        val x = alloc<kotlinx.cinterop.FloatVar>()
        val y = alloc<kotlinx.cinterop.FloatVar>()
        val w = alloc<kotlinx.cinterop.FloatVar>()
        val h = alloc<kotlinx.cinterop.FloatVar>()
        raven.cinterop.Rwidget_get_rect(widget, x.ptr, y.ptr, w.ptr, h.ptr)
        val scale = raven.cinterop.Rwindow_get_scale(raven.cinterop.Rwidget_get_window(widget)).takeIf { it > 0f } ?: 1f
        floatArrayOf(x.value, y.value, w.value, h.value, scale)
    }

    /** Whether the node's rectangle differs from the one last reported: the host isn't idle until it is told. */
    internal fun positionPending(): Boolean =
        Rwidget_is_valid(outerWidget) == R_TRUE && !windowRect(outerWidget).contentEquals(reportedRect)

    /** Calls the node's onSizeChanged and onGloballyPositioned when its rectangle changed since the last call, and at first. */
    internal fun reportPosition() {
        val widget = outerWidget
        if (Rwidget_is_valid(widget) != R_TRUE) return
        val rect = windowRect(widget)
        if (rect.contentEquals(reportedRect)) return
        reportedRect = rect
        // in pixels, as Compose's, at the scale LocalDensity has: with(density) { size.toDp() } gives dp
        val scale = rect[4]
        val size = raven.compose.ui.unit.IntSize(kotlin.math.round(rect[2] * scale).toInt(), kotlin.math.round(rect[3] * scale).toInt())
        var root: RavenNode = this
        while (true) root = root.parent ?: break
        val rootRect = if (root === this) rect else windowRect(root.outerWidget)
        val coordinates = NodeCoordinates(this, size, rect[0] * scale, rect[1] * scale, (rect[0] - rootRect[0]) * scale, (rect[1] - rootRect[1]) * scale)
        val sizeChanged = size != reportedSize
        reportedSize = size
        for (element in modifier.positioned) {
            if (sizeChanged) element.onSize?.invoke(size)
            element.onPositioned?.invoke(coordinates)
        }
    }

    private class NodeCoordinates(
        private val node: RavenNode,
        override val size: raven.compose.ui.unit.IntSize,
        private val windowX: Float,
        private val windowY: Float,
        private val rootX: Float,
        private val rootY: Float,
    ) : raven.compose.ui.layout.ReadCoordinates {
        override val isAttached: Boolean get() = !node.released && Rwidget_is_valid(node.outerWidget) == R_TRUE
        override val inRoot = raven.compose.ui.geometry.Offset(rootX, rootY)
        override val inWindow = raven.compose.ui.geometry.Offset(windowX, windowY)
    }

    // Whether the widget's type lets it take the focus: read at the first modifier applied, before any change.
    private val ownFocusable by lazy { Rwidget_is_focusable(widget) == R_TRUE }

    // The role Raven gives the widget's type, read before any is set (the first semantics applied).
    private val typeRole by lazy { Rwidget_get_accessible_role(widget) }

    // The Text after this input that compose-raven made its label, or NO_LABEL.
    private var autoLabel: Rid = NO_LABEL

    /**
     * In a Row or a FlowRow, labels each input that nothing names (no `contentDescription`, no Text
     * directly before it, which Raven takes as its label by itself) by the Text directly after it,
     * and takes the label back from an input that no longer needs it; elsewhere, takes back every
     * one. The Applier calls it once a batch has changed the children; a Text in a Column never
     * labels the input above it.
     */
    internal fun labelInputs() {
        // A panel removed in this batch has been destroyed, with the children it still holds.
        if (Rwidget_is_valid(widget) != R_TRUE) return
        val labels = !isContentNode && (type == R_WIDGET_HBOX || type == R_WIDGET_WRAP_BOX)
        val shown = children.filterNot { it.isPopup }
        shown.forEachIndexed { i, child ->
            val after = shown.getOrNull(i + 1)
            val label = if (
                labels && child.type in LABELLED_INPUTS && child.modifier.semantics?.contentDescription == null &&
                shown.getOrNull(i - 1)?.type != R_WIDGET_LABEL && after?.type == R_WIDGET_LABEL
            ) after.widget else NO_LABEL
            if (label != child.autoLabel) {
                Rwidget_set_accessible_labelled_by(child.widget, label)
                child.autoLabel = label
            }
        }
    }

    /**
     * Registers Raven's event callback on [target] while the chain has an input element, and gives
     * Raven the tooltip, pointer icon and focusability that changed: the input on [target] (the own
     * widget, or the decoration at the chain's first input element), the focus on the own widget. A
     * new target takes the input from the old one. Raven has no getters for a widget's own cursor,
     * focusability and hit testing, so a chain that drops them leaves the widget with its parent's
     * cursor and no focus, and still taking the pointer.
     */
    private fun applyInput(previous: FoldedModifier, target: Rid) {
        var before = previous
        if (target != inputWidget) {
            val old = inputWidget
            if (Rwidget_is_valid(old) == R_TRUE) {
                if (previous.handlesInput) Rwidget_set_event_callback(old, null, userData)
                if (previous.pointerIcon != null) Rwidget_set_cursor(old, NO_CURSOR)
                if (previous.tooltip != null) Rwidget_set_tooltip(old, null)
                if (old != widget) Rwidget_set_hit_testable(old, R_FALSE)
            }
            inputWidget = target
            before = previous.copy(inputs = emptyList(), pointerHandlers = emptyList(), pointerIcon = null, tooltip = null)
        }
        val handlesInput = modifier.handlesInput
        if (handlesInput != before.handlesInput) {
            Rwidget_set_event_callback(inputWidget, if (handlesInput) onWidgetInput else null, userData)
        }
        reconcilePointerSessions()
        // Panels and labels let the pointer through to what is under them. One that handles input,
        // or that a click can focus, takes it.
        if (handlesInput && !before.handlesInput) Rwidget_set_hit_testable(inputWidget, R_TRUE)
        if (modifier.focusable == true && previous.focusable != true) Rwidget_set_hit_testable(widget, R_TRUE)
        if (modifier.tooltip != before.tooltip) Rwidget_set_tooltip(inputWidget, modifier.tooltip)
        if (modifier.pointerIcon != before.pointerIcon) Rwidget_set_cursor(inputWidget, modifier.pointerIcon?.cursor ?: NO_CURSOR)
        // what the chain says, else the widget's own, read before compose-raven changed it
        val own = ownFocusable
        val focusNow = if (modifier.cannotFocus) false else modifier.focusable
        val focusBefore = if (previous.cannotFocus) false else previous.focusable
        if (focusNow != focusBefore) Rwidget_set_focusable(widget, if (focusNow ?: own) R_TRUE else R_FALSE)
        if (modifier.focusRequesters != previous.focusRequesters) {
            previous.focusRequesters.forEach { it.detach(widget) }
            modifier.focusRequesters.forEach { it.attach(widget) }
        }
    }

    // The coroutines of the chain's suspending pointer handlers, in chain order.
    private var pointerSessions: List<PointerInputSession> = emptyList()

    /**
     * Keeps the coroutine of each suspending pointer handler that an element of the same class and
     * keys still stands for, handing it the new element; cancels the others and makes new ones.
     */
    private fun reconcilePointerSessions() {
        val elements = modifier.pointerHandlers.filterIsInstance<SuspendingPointerInputElement>()
        if (elements.isEmpty() && pointerSessions.isEmpty()) return
        val old = pointerSessions
        pointerSessions = elements.mapIndexed { i, element ->
            val session = old.getOrNull(i)
            if (session != null && session.element::class == element::class && session.element.keys == element.keys) {
                session.also { it.element = element }
            } else {
                // A new block starts with the node; one replacing another (its keys changed) on its first
                // event, once the other has ended (its cancellation goes through the dispatcher).
                if (session != null) end(session)
                PointerInputSession(this, element).also { if (session == null) it.start() }
            }
        }
        old.drop(elements.size).forEach { end(it) }
    }

    private fun end(session: PointerInputSession) {
        session.cancel()
        host?.pointer?.forget(session)
    }

    /**
     * Hands a Raven event to the input elements. A key or focus event goes to them in chain order
     * until one consumes it. A pointer event goes to every pointer handler, innermost first, with
     * one consumed flag; consumed, it still goes on up while an ancestor's node handles the pointer.
     * Returns whether Raven should stop it here.
     */
    internal fun dispatchInput(raw: CPointer<REvent>): Boolean {
        val kind = raw.pointed.inputKind() ?: return false
        if (kind in POINTER_KINDS) return dispatchPointer(raw)
        val event = inputEvent(raw.pointed, kind)
        return modifier.inputs.any { it.onInput(event) }
    }

    private fun dispatchPointer(raw: CPointer<REvent>): Boolean {
        val handlers = modifier.pointerHandlers
        if (handlers.isEmpty()) return false
        val dispatcher = checkNotNull(host) { "a pointer handler needs a node made through the binding layer" }.pointer
        val event = dispatcher.eventFor(raw, this) ?: return false
        val sessions = pointerSessions
        var session = sessions.size
        for (handler in handlers.asReversed()) {
            when (handler) {
                is PointerEventListenerElement -> handler.onPointerEvent(event)
                is SuspendingPointerInputElement -> sessions[--session].let {
                    dispatcher.received(it, event)
                    it.offer(event)
                }
            }
        }
        return event.changes.any { it.isConsumed } && !ancestorHandlesPointer()
    }

    /** Whether a node above this one has a pointer handler, which a consumed event still goes on to. */
    private fun ancestorHandlesPointer(): Boolean {
        var walk = parent
        while (walk != null) {
            if (walk.modifier.pointerHandlers.isNotEmpty()) return true
            walk = walk.parent
        }
        return false
    }

    // What the box's scroll left for itself, from the hook before it, for the hook after it.
    private var nestedScrollLeft = Offset.Zero

    /**
     * One step of the hook of this node's scroll box: the connections of its chain and its
     * ancestors' offered [available] (Compose's direction), before the box applies it ([pre],
     * outermost first) or after with what it left (innermost first). Returns what they took.
     */
    internal fun nestedScroll(pre: Boolean, source: NestedScrollSource, available: Offset): Offset {
        val chain = ArrayList<NestedScrollConnection>()
        var walk: RavenNode? = this
        while (walk != null) {
            chain.addAll(0, walk.modifier.nestedScroll)
            walk = walk.parent
        }
        var left = available
        var taken = Offset.Zero
        if (pre) {
            for (connection in chain) {
                val used = connection.onPreScroll(left, source)
                taken += used
                left -= used
            }
            nestedScrollLeft = left
        } else {
            var consumed = nestedScrollLeft - available
            for (connection in chain.asReversed()) {
                val used = connection.onPostScroll(consumed, left, source)
                taken += used
                consumed += used
                left -= used
            }
        }
        return taken
    }

    /** The size of [of], the node's own widget unless told, in logical units. */
    internal fun widgetSize(of: Rid = widget): IntSize = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_get_rect(of, null, null, w.ptr, h.ptr)
        IntSize(w.value.toInt(), h.value.toInt())
    }

    // The subtree settings this node last applied: none, outside a themed subtree.
    private var subtreeSettings = SubtreeSettings()

    /** Applies the [SubtreeSettings] that changed to the widget, which passes them on to its descendants. */
    internal fun setSubtreeSettings(value: SubtreeSettings) {
        val previous = subtreeSettings
        subtreeSettings = value
        if (value.theme != previous.theme) {
            checkNotNull(host) { "a subtree setting needs a node made through the binding layer" }.theme.setWidgetTheme(widget, value.theme)
        }
        if (value.font != previous.font) applyFont()
    }

    // The font the composable gives the widget itself (a TextField's textStyle), or R_INVALID_ID.
    private var ownFont: Rid = R_INVALID_ID

    // The font Raven was last given for the widget: R_INVALID_ID, the parent's, at first.
    private var appliedFont: Rid = R_INVALID_ID

    /**
     * Gives the widget a font of its own, which wins over its subtree's; [R_INVALID_ID] takes it
     * back. For a widget that has no font setter but `Rwidget_set_font`, which a subtree font uses
     * too.
     */
    @InternalComposeRavenApi
    public fun setOwnFont(font: Rid) {
        ownFont = font
        applyFont()
    }

    /** Gives Raven the widget's own font, else its subtree's, else none (the parent's), when it changed. */
    private fun applyFont() {
        val subtreeFont = subtreeSettings.font
        val font = when {
            ownFont != R_INVALID_ID -> ownFont
            subtreeFont != null -> checkNotNull(host) { "a subtree setting needs a node made through the binding layer" }.font(subtreeFont)
            else -> R_INVALID_ID
        }
        if (font == appliedFont) return
        Rwidget_set_font(widget, font)
        appliedFont = font
    }

    /**
     * Raven plays a transition as soon as it is set. The first is set before the insert, which plays
     * it again as the widget appears; a later one, on a widget that has appeared, must not replay.
     */
    private fun setAppearTransition(appear: AppearTransitionElement?) {
        appearCalls.set(outerWidget, appear?.transition, appear?.delay ?: Duration.ZERO)
        if (appear != null && parent != null) appearCalls.stop(outerWidget)
    }

    /**
     * Tells Raven how the parent places this widget, calling only the setters whose values changed.
     * A content node keeps Raven's defaults, so it fills the widget that holds it.
     */
    // Whether the parent lays this widget out right to left: absolute alignment and padding are swapped then.
    private var parentRtl = false

    // The direction last set on the widget.
    private var appliedDirection = R_DIRECTION_INHERIT

    /** The widget is laid out in [own] direction, inside widgets laid out in [around]: set where they differ. */
    internal fun setDirection(own: LayoutDirection, around: LayoutDirection) {
        val wanted = if (own == around) R_DIRECTION_INHERIT else if (own == LayoutDirection.Rtl) R_DIRECTION_RTL else R_DIRECTION_LTR
        // A new widget inherits its parent's. The node's decorations are the node's, so they take
        // its direction too: a clip's start corners are on the node's start side.
        if (wanted != appliedDirection) {
            layers.forEach { Rwidget_set_direction(it.widget, wanted) }
            appliedDirection = wanted
        }
        val rtl = around == LayoutDirection.Rtl
        if (rtl != parentRtl) {
            parentRtl = rtl
            applyLayout()
        }
    }

    internal fun applyLayout() {
        applyInnerLayout()
        val parent = parent ?: return
        if (isContentNode) return
        if (isPopup) {
            if (resolve(modifier, PanelLayout.Box).slot != resolve(FoldedModifier(), PanelLayout.Box).slot) warnOnce("$name: Raven places a popup itself, so its size and placement modifiers are ignored")
            return
        }
        // The outermost layer is placed by its part of the chain and by the node-wide placement
        // (alignment, fill, weight, cell), wherever that is in the chain: it is the parent's.
        val outer = layers.first()
        // An aspectRatio with nothing to size it takes what the parent offers along its first axis, as Compose's.
        val aspect = modifier.aspectFirst
        val sized = !modifier.width.value.isNaN() || !modifier.height.value.isNaN() || modifier.horizontal != null || modifier.vertical != null || modifier.weight != null
        val placement = outer.folded.copy(
            horizontal = modifier.horizontal ?: if (aspect == LayoutAxis.Horizontal && !sized) HAlign.Fill else null,
            horizontalAbsolute = modifier.horizontalAbsolute,
            vertical = modifier.vertical ?: if (aspect == LayoutAxis.Vertical && !sized) VAlign.Fill else null,
            weight = modifier.weight,
            gridCell = modifier.gridCell,
            fractionX = modifier.fractionX,
            fractionY = modifier.fractionY,
            weightLoose = modifier.weightLoose,
            matchParentSize = modifier.matchParentSize,
        )
        val resolved = resolve(placement, parent.panelLayout, parentRtl)
        resolved.warnings.forEach { warnOnce("$name: $it, so it is ignored") }
        resolved.slot.applyChanges(outer.appliedSlot, RavenSlotTarget(outer.widget))
        outer.appliedSlot = resolved.slot
        parent.fitContent()
    }

    /** Places each inner layer in the decoration around it: filling it, with its part of the chain's padding and size. */
    private fun applyInnerLayout() {
        for ((i, layer) in layers.withIndex()) {
            if (i == 0) continue
            // the decoration around it says how it places it: filling it, or at its own size (wrapContent*)
            val panel = decorations.getOrNull(i - 1)?.innerPanel ?: PanelLayout.Fill
            val slot = resolve(layer.folded, panel, parentRtl).slot
            slot.applyChanges(layer.appliedSlot, RavenSlotTarget(layer.widget))
            layer.appliedSlot = slot
        }
    }

    /** What Raven was last told about the slot of the widget the parent holds. */
    private val appliedLayout: SlotLayout get() = layers.first().appliedSlot

    // Whether this button's content row stretches across the button.
    private var stretched = false

    /**
     * A button's content row is centred in the button, as wide as its children, except when a
     * child has a weight: then, as Compose's Row given the button's width, it spans the button
     * and the weighted child takes the room left.
     */
    internal fun fitContent() {
        if (!isContentNode || panelLayout.axis != LayoutAxis.Horizontal) return
        val stretch = children.any { it.appliedLayout.fill != null }
        if (stretch == stretched) return
        stretched = stretch
        Rslot_set_halign(widget, if (stretch) R_HALIGN_FILL else R_HALIGN_CENTER)
    }

    /**
     * The node's children as Compose sees them. For a [ChildKind.Many] widget these are its Raven
     * children, in Raven's order, and its [popups][isPopup]; a [ChildKind.Single] widget has at most
     * one of them attached in Raven.
     */
    public val children: MutableList<RavenNode> = mutableListOf()

    // The lambdas of the node's events, by event kind.
    private val handlers = HashMap<Event<*>, Any>()

    // The values the app composed for the node's controlled values, by controlled value.
    private val composedValues = HashMap<ControlledValue<*>, ComposedValue<*>>()

    @Suppress("UNCHECKED_CAST")
    internal fun <L : Any> handler(event: Event<L>): L? = handlers[event] as L?

    internal fun <L : Any> setHandler(event: Event<L>, handler: L?) {
        if (handler == null) handlers.remove(event) else handlers[event] = handler
    }

    /** Shows [value], which the app composed, unless the widget shows it already. */
    internal fun <T> compose(controlled: ControlledValue<T>, value: T) = composedValue(controlled).compose(value)

    /** Marks a change the user made to [controlled], to be checked against the composed value. */
    internal fun markUserChange(controlled: ControlledValue<*>) {
        checkNotNull(host) { "a controlled value needs a node made through the binding layer" }
            .markUserChange(composedValue(controlled))
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> composedValue(controlled: ControlledValue<T>): ComposedValue<T> =
        composedValues.getOrPut(controlled) { ComposedValue(widget, controlled) } as ComposedValue<T>

    /** Where a [ChildKind.Placed] node puts its children. */
    public var childPlacer: ChildPlacer? = null

    /** The slot this node takes in a [ChildKind.Placed] parent. A change once it is placed moves it. */
    public var slotKey: Any? = null
        set(value) {
            if (value == field) return
            val old = field
            field = value
            val parent = parent ?: return
            parent.childPlacer?.let { placer ->
                placer.unplace(parent, this, old)
                placer.place(parent, this)
            }
        }

    /** What follows the widget once a frame, attached while the node holds it. */
    internal var follower: WidgetFollower? = null
        set(value) {
            if (value === field) return
            val host = checkNotNull(host) { "a follower needs a node made through the binding layer" }
            field?.detach(widget)
            field = value
            value?.attach(widget)
            if (value == null) host.followedNodes -= this else host.followedNodes += this
        }

    /** True when this node's outer widget is alive and attached to [parent]'s widget. */
    internal fun isAttachedTo(parent: RavenNode): Boolean =
        Rwidget_is_valid(outerWidget) == R_TRUE && Rwidget_get_parent(outerWidget) == parent.widget

    override fun onRelease() {
        host?.layerNodes?.remove(this)
        host?.semanticNodes?.remove(this)
        host?.positionedNodes?.remove(this)
        released = true
        pointerSessions.forEach { end(it) }
        pointerSessions = emptyList()
        follower = null
        modifier.focusRequesters.forEach { it.detach(widget) }
        modifier.transitionRequesters.forEach { if (it.widget == widget) it.widget = null }
        modifier.attached.forEach { it.detach(widget) }
        decorations.forEach { it.dispose() }
        // Destroying an ancestor first has already destroyed this widget with it. The outermost
        // decoration holds the others and the own widget.
        if (Rwidget_is_valid(outerWidget) == R_TRUE) Rwidget_destroy(outerWidget) else if (Rwidget_is_valid(widget) == R_TRUE) Rwidget_destroy(widget)
    }

    // Phase 1 has no node reuse (no ReusableComposeNode).
    override fun onReuse() {}

    override fun onDeactivate() {}
}

/** The kinds of input event that are the pointer's. */
private val POINTER_KINDS = setOf(InputKind.Press, InputKind.Release, InputKind.Move, InputKind.Enter, InputKind.Exit, InputKind.Scroll)

/** No semantics: Raven's own name and role, no description, not hidden. */
private val NO_SEMANTICS = SemanticsElement()

/** `Rwidget_set_accessible_labelled_by`'s "no label": a handle that never resolves, as [R_INVALID_ID][raven.cinterop.R_INVALID_ID] does, but that Raven reads as none. */
private const val NO_LABEL: Rid = 0u

/** The widgets that take the Text after them as their label: Checkbox, Switch, RadioButton, Slider, TextField, ComboBox and SpinBox. */
private val LABELLED_INPUTS = setOf(R_WIDGET_CHECKBOX, R_WIDGET_SLIDER, R_WIDGET_TEXT_INPUT, R_WIDGET_COMBO_BOX, R_WIDGET_SPIN_BOX)

/** `Rwidget_set_cursor`'s "no cursor of its own": the parent's shows. */
private val NO_CURSOR: RCursor = 0u
