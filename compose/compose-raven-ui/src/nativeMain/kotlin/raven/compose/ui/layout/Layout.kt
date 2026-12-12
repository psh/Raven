@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.value
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.R_WIDGET_CUSTOM
import raven.cinterop.Rcustom_set_layout_callbacks
import raven.cinterop.Rid
import raven.cinterop.Rwidget_arrange_child
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_child_count
import raven.cinterop.Rwidget_get_direction
import raven.cinterop.Rwidget_get_user_handle
import raven.cinterop.Rwidget_measure_child
import raven.compose.ui.ChildKind
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.Property
import raven.compose.ui.RavenNode
import raven.compose.ui.RavenWidget
import raven.compose.ui.WidgetDescriptor
import raven.compose.ui.bind
import raven.compose.ui.unit.LayoutDirection
import raven.native.callbackTarget
import kotlin.math.roundToInt

/**
 * The bounds a child is measured in, as Compose's: from [minWidth] to [maxWidth] and [minHeight] to
 * [maxHeight], in dp (Raven's logical units); [Infinity] is no bound.
 */
@Immutable
public data class Constraints(
    val minWidth: Int = 0,
    val maxWidth: Int = Infinity,
    val minHeight: Int = 0,
    val maxHeight: Int = Infinity,
) {
    val hasBoundedWidth: Boolean get() = maxWidth != Infinity
    val hasBoundedHeight: Boolean get() = maxHeight != Infinity
    val hasFixedWidth: Boolean get() = minWidth == maxWidth
    val hasFixedHeight: Boolean get() = minHeight == maxHeight

    /** [width] within the bounds. */
    public fun constrainWidth(width: Int): Int = width.coerceIn(minWidth, maxWidth)

    /** [height] within the bounds. */
    public fun constrainHeight(height: Int): Int = height.coerceIn(minHeight, maxHeight)

    public companion object {
        /** No bound. */
        public const val Infinity: Int = Int.MAX_VALUE

        /** Exactly [width] x [height]. */
        public fun fixed(width: Int, height: Int): Constraints = Constraints(width, width, height, height)
    }
}

/** A child of a [Layout], to measure: its [layoutId] and its [measure]. */
public interface Measurable {
    /** The child measured within [constraints]: its desired size (slot padding included) clamped into them. */
    public fun measure(constraints: Constraints): Placeable
}

/** The id the child was given with `Modifier.layoutId`, or null. */
public val Measurable.layoutId: Any? get() = (this as? ChildMeasurable)?.node?.layoutId

/** A child measured, with its size, to place in [Placeable.PlacementScope]. */
public abstract class Placeable internal constructor() {
    public abstract val width: Int
    public abstract val height: Int

    /** Where the [Layout]'s placement block places its children. */
    public abstract class PlacementScope internal constructor() {
        /** Places the child at [x], [y], mirrored in a right-to-left layout as Compose's. */
        public abstract fun Placeable.placeRelative(x: Int, y: Int)

        /** Places the child at [x], [y] whatever the direction. */
        public abstract fun Placeable.place(x: Int, y: Int)
    }
}

/** A [Layout]'s result: its size and how its children are placed. */
public interface MeasureResult {
    public val width: Int
    public val height: Int
    public fun placeChildren(scope: Placeable.PlacementScope)
}

/** What a [MeasurePolicy] measures in: the layout's direction, and [layout] for its result. */
public interface MeasureScope {
    public val layoutDirection: LayoutDirection

    /** The result: [width] x [height], its children placed by [placementBlock]. */
    public fun layout(width: Int, height: Int, placementBlock: Placeable.PlacementScope.() -> Unit): MeasureResult =
        object : MeasureResult {
            override val width: Int = width
            override val height: Int = height

            override fun placeChildren(scope: Placeable.PlacementScope) = scope.placementBlock()
        }
}

/**
 * How a [Layout] measures and places its children, as Compose's. It runs twice in each of Raven's
 * layout passes: at measure with unbounded constraints, for the layout's desired size, and at
 * arrange with `Constraints.fixed` of its rectangle, whose placements are applied.
 */
public fun interface MeasurePolicy {
    public fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult
}

internal data class LayoutIdElement(val layoutId: Any) : Modifier.Element

/** Names the child for its [Layout]'s policy: [Measurable.layoutId]. */
public fun Modifier.layoutId(layoutId: Any): Modifier = this then LayoutIdElement(layoutId)

private val LayoutWidget = WidgetDescriptor("Layout", R_WIDGET_CUSTOM, ChildKind.Many)

private val Policy = Property<MeasurePolicy> { widget, policy ->
    val node = Rwidget_get_user_handle(widget)!!.callbackTarget<RavenNode>()
    node.measurePolicy = policy
    // Set again, the layout is measured again with the new policy.
    Rcustom_set_layout_callbacks(widget, onMeasure, onArrange, Rwidget_get_user_handle(widget))
}

/**
 * Measures and places the children of [content] by [measurePolicy], as Compose's `Layout`, over
 * Raven's custom widget with layout callbacks.
 */
@Composable
public fun Layout(content: @Composable () -> Unit, modifier: Modifier = Modifier, measurePolicy: MeasurePolicy) {
    RavenWidget(LayoutWidget, modifier, { bind(measurePolicy, Policy) }, content)
}

private class ChildMeasurable(val child: Rid, val node: RavenNode?) : Measurable {
    override fun measure(constraints: Constraints): Placeable = memScoped {
        val w = alloc<FloatVar>()
        val h = alloc<FloatVar>()
        Rwidget_measure_child(child, w.ptr, h.ptr)
        ChildPlaceable(child, constraints.constrainWidth(w.value.roundToInt()), constraints.constrainHeight(h.value.roundToInt()))
    }
}

private class ChildPlaceable(val child: Rid, override val width: Int, override val height: Int) : Placeable()

private class Scope(override val layoutDirection: LayoutDirection) : MeasureScope

/** Places at arrange: Raven mirrors every child under right-to-left, so [place] is mirrored first to stay put. */
private class ArrangeScope(private val parentWidth: Int, private val rtl: Boolean) : Placeable.PlacementScope() {
    override fun Placeable.placeRelative(x: Int, y: Int) = arrange(this, x, y)

    override fun Placeable.place(x: Int, y: Int) = arrange(this, if (rtl) parentWidth - x - width else x, y)

    private fun arrange(placeable: Placeable, x: Int, y: Int) {
        val child = (placeable as ChildPlaceable).child
        Rwidget_arrange_child(child, x.toFloat(), y.toFloat(), placeable.width.toFloat(), placeable.height.toFloat())
    }
}

/** Runs the policy of the Layout at [userData]; what it throws goes to the host. */
private inline fun <T> runPolicy(widget: Rid, userData: COpaquePointer?, fallback: T, block: (MeasurePolicy, List<Measurable>, MeasureScope) -> T): T {
    val node = userData?.callbackTarget<RavenNode>() ?: return fallback
    val policy = node.measurePolicy ?: return fallback
    return runPolicy(widget, node, policy, fallback, block)
}

/** Runs [policy] over [widget]'s children; what it throws goes to [node]'s host. */
private inline fun <T> runPolicy(widget: Rid, node: RavenNode?, policy: MeasurePolicy, fallback: T, block: (MeasurePolicy, List<Measurable>, MeasureScope) -> T): T {
    return try {
        val children = List(Rwidget_get_child_count(widget)) { Rwidget_get_child(widget, it) }
        val measurables = children.map { ChildMeasurable(it, Rwidget_get_user_handle(it)?.callbackTarget<RavenNode>()) }
        val direction = if (Rwidget_get_direction(widget) == R_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
        block(policy, measurables, Scope(direction))
    } catch (t: Throwable) {
        // (never thrown on: it would unwind through Raven's C callback)
        node?.host?.reportError(t)
        fallback
    }
}

private val onMeasure = staticCFunction { widget: Rid, width: CPointer<FloatVar>?, height: CPointer<FloatVar>?, userData: COpaquePointer? ->
    val size = runPolicy(widget, userData, 0 to 0) { policy, measurables, scope ->
        val result = with(policy) { scope.measure(measurables, Constraints()) }
        result.width to result.height
    }
    width?.pointed?.value = size.first.toFloat()
    height?.pointed?.value = size.second.toFloat()
}

private val onArrange = staticCFunction { widget: Rid, width: Float, height: Float, userData: COpaquePointer? ->
    runPolicy(widget, userData, Unit) { policy, measurables, scope ->
        val w = width.roundToInt()
        val result = with(policy) { scope.measure(measurables, Constraints.fixed(w, height.roundToInt())) }
        result.placeChildren(ArrangeScope(w, scope.layoutDirection == LayoutDirection.Rtl))
    }
}

/**
 * Measures and places what follows it in the chain by [measure], as Compose's: given the rest as one
 * [Measurable] and the constraints, it returns `layout(width, height) { placeable.place(x, y) }`. A
 * layout layer, Raven's custom widget at its place in the chain, run with [Layout]'s two passes:
 * measured unbounded, then placed with constraints up to the size its parent gave it.
 */
public fun Modifier.layout(measure: MeasureScope.(measurable: Measurable, constraints: Constraints) -> MeasureResult): Modifier =
    this then LayoutLayerElement(measure)

/** [layout] in a chain: a layout layer. */
@InternalComposeRavenApi
public class LayoutLayerElement(internal val measure: MeasureScope.(Measurable, Constraints) -> MeasureResult) : Modifier.Element {
    // A lambda compares by identity: a new one measures again.
    override fun equals(other: Any?): Boolean = other is LayoutLayerElement && other.measure === measure

    override fun hashCode(): Int = measure.hashCode()
}

// The lambda of each layout layer, by its widget: its callbacks find it here.
private val layerPolicies = HashMap<Rid, MeasurePolicy>()

internal fun setLayoutLayer(widget: Rid, element: LayoutLayerElement) {
    layerPolicies[widget] = MeasurePolicy { measurables, constraints ->
        val measurable = measurables.singleOrNull() ?: return@MeasurePolicy layout(0, 0) {}
        element.measure(this, measurable, constraints)
    }
    // Set again, the layer is measured again with the new lambda.
    Rcustom_set_layout_callbacks(widget, onLayerMeasure, onLayerArrange, null)
}

internal fun clearLayoutLayer(widget: Rid) {
    layerPolicies.remove(widget)
}

private fun layerNode(widget: Rid): RavenNode? = Rwidget_get_user_handle(widget)?.callbackTarget<RavenNode>()

private val onLayerMeasure = staticCFunction { widget: Rid, width: CPointer<FloatVar>?, height: CPointer<FloatVar>?, _: COpaquePointer? ->
    val policy = layerPolicies[widget]
    val size = if (policy == null) 0 to 0 else runPolicy(widget, layerNode(widget), policy, 0 to 0) { p, measurables, scope ->
        val result = with(p) { scope.measure(measurables, Constraints()) }
        // a layout at the unbounded constraints' maximum (to fill the parent) asks for nothing: the
        // parent's own sizing (fillMaxSize) decides, and the arrange pass gets the real bound
        (if (result.width >= Constraints.Infinity) 0 else result.width) to (if (result.height >= Constraints.Infinity) 0 else result.height)
    }
    width?.pointed?.value = size.first.toFloat()
    height?.pointed?.value = size.second.toFloat()
}

private val onLayerArrange = staticCFunction { widget: Rid, width: Float, height: Float, _: COpaquePointer? ->
    val policy = layerPolicies[widget]
    if (policy != null) runPolicy(widget, layerNode(widget), policy, Unit) { p, measurables, scope ->
        val w = width.roundToInt()
        // as the parent's constraints would be: up to the size it gave, so the content is measured
        // at its own size again, not stretched to the layer's
        val result = with(p) { scope.measure(measurables, Constraints(maxWidth = w, maxHeight = height.roundToInt())) }
        result.placeChildren(ArrangeScope(w, scope.layoutDirection == LayoutDirection.Rtl))
    }
}
