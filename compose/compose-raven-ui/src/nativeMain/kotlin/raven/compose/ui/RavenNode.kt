@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.compose.ui.unit.LayoutDirection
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
import raven.compose.ui.semantics.ToggleableState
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

    // What Raven was last told about this widget's slot and size.
    private var appliedLayout = SlotLayout.RavenDefault

    /** What a `Layout` measures and places its children by; null for any other node. */
    internal var measurePolicy: raven.compose.ui.layout.MeasurePolicy? = null

    /** The id of `Modifier.layoutId`, which a `Layout`'s policy reads from its children. */
    internal val layoutId: Any? get() = modifier.layoutId

    /** The tag of `Modifier.testTag`, for test finders. */
    public val testTag: String? get() = modifier.testTag

    /** The opacity last given the widget (1 without one): Raven has no getter, for tests. */
    @InternalComposeRavenApi
    public var appliedAlpha: Float = 1f
        private set

    /** The render transform last given the widget, null for none: Raven has no getter, for tests. */
    @InternalComposeRavenApi
    public var appliedRenderTransform: RenderTransformElement? = null
        private set

    /**
     * Gives Raven the opacity and render transform the chain makes now: its alpha times its graphics
     * layer's, and the layer's transform (run now, its origin a fraction of the widget's size) or else
     * the chain's own. Run as the chain changes, and once a frame for a node with a layer.
     */
    internal fun applyDrawing() {
        var alpha = modifier.alpha
        var transform = modifier.renderTransform
        modifier.layer?.let { layer ->
            val values = raven.compose.ui.graphics.GraphicsLayerValues().apply(layer.block)
            alpha *= values.alpha.coerceIn(0f, 1f)
            val (w, h) = widgetSize().let { it.width.toFloat() to it.height.toFloat() }
            transform = RenderTransformElement(
                values.translationX, values.translationY, values.scaleX, values.scaleY,
                values.transformOrigin.pivotFractionX * w, values.transformOrigin.pivotFractionY * h,
            ).takeUnless { it.isIdentity }
        }
        if (alpha != appliedAlpha) {
            drawCalls.setAlpha(widget, alpha)
            appliedAlpha = alpha
        }
        if (transform != appliedRenderTransform) {
            drawCalls.setRenderTransform(widget, transform ?: RenderTransformElement())
            appliedRenderTransform = transform
        }
    }

    internal fun setModifier(value: Modifier) {
        val previous = modifier
        modifier = fold(value)
        if (modifier.tooltip != previous.tooltip) Rwidget_set_tooltip(widget, modifier.tooltip)
        // A material left out of the chain is the theme's again.
        if (modifier.material != previous.material) Rwidget_set_material(widget, (modifier.material ?: Material.Default).toRaven())
        if (modifier.appearTransition != previous.appearTransition) setAppearTransition(modifier.appearTransition)
        if (modifier.layer != null) host?.layerNodes?.add(this) else host?.layerNodes?.remove(this)
        applyDrawing()
        if (modifier.clipToBounds != previous.clipToBounds) drawCalls.setClipping(widget, modifier.clipToBounds)
        applyInput(previous)
        applySemantics(previous)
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
        if (now.accessibleDescription != before.accessibleDescription) accessibilityCalls.setDescription(widget, now.accessibleDescription)
        val role = now.ravenRole(defaultRole)
        if (role != before.ravenRole(defaultRole)) Rwidget_set_accessible_role(widget, role)
        if (now.isHidden != before.isHidden) Rwidget_set_accessible_hidden(widget, if (now.isHidden) R_TRUE else R_FALSE)
        if (now.toggleableState != before.toggleableState) {
            Rwidget_set_accessible_checked(widget, when (now.toggleableState) { ToggleableState.On -> 1; ToggleableState.Off -> 0; null -> -1 })
        }
        // Raven's press callback is there only while there is an action: it makes the widget pressable.
        setHandler(AccessiblePress, now.onClick)
        if (now.onClick != null && before.onClick == null) AccessiblePress.register(this)
        if (now.onClick == null && before.onClick != null) AccessiblePress.unregister(this)
    }

    private val type by lazy { Rwidget_get_type(widget) }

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
     * Registers Raven's event callback while the chain has an input element, and gives Raven the
     * pointer icon and focusability that changed. Raven has no getters for a widget's own cursor,
     * focusability and hit testing, so a chain that drops them leaves the widget with its parent's
     * cursor and no focus, and still taking the pointer.
     */
    private fun applyInput(previous: FoldedModifier) {
        val handlesInput = modifier.handlesInput
        if (handlesInput != previous.handlesInput) {
            Rwidget_set_event_callback(widget, if (handlesInput) onWidgetInput else null, userData)
        }
        reconcilePointerSessions()
        // Panels and labels let the pointer through to what is under them. One that handles input,
        // or that a click can focus, takes it.
        val takesPointer = handlesInput || modifier.focusable == true
        if (takesPointer && !(previous.handlesInput || previous.focusable == true)) Rwidget_set_hit_testable(widget, R_TRUE)
        if (modifier.pointerIcon != previous.pointerIcon) Rwidget_set_cursor(widget, modifier.pointerIcon?.cursor ?: NO_CURSOR)
        if (modifier.focusable != previous.focusable) Rwidget_set_focusable(widget, if (modifier.focusable == true) R_TRUE else R_FALSE)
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

    /** The widget's size, in logical units. */
    internal fun widgetSize(): IntSize = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_get_rect(widget, null, null, w.ptr, h.ptr)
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
        appearCalls.set(widget, appear?.transition, appear?.delay ?: Duration.ZERO)
        if (appear != null && parent != null) appearCalls.stop(widget)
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
        // A new widget inherits its parent's.
        if (wanted != appliedDirection) {
            Rwidget_set_direction(widget, wanted)
            appliedDirection = wanted
        }
        val rtl = around == LayoutDirection.Rtl
        if (rtl != parentRtl) {
            parentRtl = rtl
            applyLayout()
        }
    }

    internal fun applyLayout() {
        val parent = parent ?: return
        if (isContentNode) return
        if (isPopup) {
            if (resolve(modifier, PanelLayout.Box).slot != resolve(FoldedModifier(), PanelLayout.Box).slot) warnOnce("$name: Raven places a popup itself, so its size and placement modifiers are ignored")
            return
        }
        val resolved = resolve(modifier, parent.panelLayout, parentRtl)
        resolved.warnings.forEach { warnOnce("$name: $it, so it is ignored") }
        resolved.slot.applyChanges(appliedLayout, RavenSlotTarget(widget))
        appliedLayout = resolved.slot
        parent.fitContent()
    }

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

    /** True when this node's widget is alive and attached to [parent]'s widget. */
    internal fun isAttachedTo(parent: RavenNode): Boolean =
        Rwidget_is_valid(widget) == R_TRUE && Rwidget_get_parent(widget) == parent.widget

    override fun onRelease() {
        host?.layerNodes?.remove(this)
        pointerSessions.forEach { end(it) }
        pointerSessions = emptyList()
        follower = null
        modifier.focusRequesters.forEach { it.detach(widget) }
        modifier.transitionRequesters.forEach { if (it.widget == widget) it.widget = null }
        modifier.attached.forEach { it.detach(widget) }
        // Destroying an ancestor first has already destroyed this widget with it.
        if (Rwidget_is_valid(widget) == R_TRUE) Rwidget_destroy(widget)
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
