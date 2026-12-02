@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.alloc
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.value
import raven.cinterop.RPopupDismissReason
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_POPUP_DISMISS_ESCAPE
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.Rid
import raven.cinterop.Rpopup_close
import raven.cinterop.Rpopup_is_open
import raven.cinterop.Rpopup_open
import raven.cinterop.Rpopup_set_dismiss_callback
import raven.cinterop.Rpopup_set_position
import raven.cinterop.Rwidget_create
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_get_child
import raven.cinterop.Rwidget_get_child_count
import raven.cinterop.Rwidget_get_desired_size
import raven.cinterop.Rwidget_get_direction
import raven.cinterop.Rwidget_get_rect
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwidget_is_focused
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rwindow_get_focused_widget
import raven.cinterop.Rwindow_get_size
import raven.cinterop.Rwidget_get_user_handle
import raven.native.callbackTarget
import raven.compose.ui.unit.IntOffset
import raven.compose.ui.unit.IntRect
import raven.compose.ui.unit.IntSize
import raven.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt

/** How a [Popup] behaves, as Compose's `PopupProperties`. */
@Immutable
public data class PopupProperties(
    /** Whether the popup takes the keyboard focus: its first focusable widget on open, given back on close. */
    val focusable: Boolean = false,
    /** Whether Escape calls `onDismissRequest`. */
    val dismissOnBackPress: Boolean = true,
    /** Whether a click outside calls `onDismissRequest`. The click isn't passed on either way. */
    val dismissOnClickOutside: Boolean = true,
)

/** Where a [Popup] goes, as Compose's `PopupPositionProvider`. Raven then keeps it inside the window. */
public fun interface PopupPositionProvider {
    /** The popup's top-left in the window, from its anchor's bounds (the parent), the window's size, the direction and its size. */
    public fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset
}

/** Compose's `AlignmentOffsetPositionProvider`: aligned inside the anchor by [alignment], then moved by [offset]. */
private data class AlignmentOffsetPositionProvider(val alignment: Alignment, val offset: IntOffset) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val fx = alignment.horizontal.fraction(layoutDirection)
        val fy = alignment.vertical.fraction()
        val x = anchorBounds.left + ((anchorBounds.width - popupContentSize.width) * fx).roundToInt()
        val y = anchorBounds.top + ((anchorBounds.height - popupContentSize.height) * fy).roundToInt()
        val dx = if (layoutDirection == LayoutDirection.Ltr) offset.x else -offset.x
        return IntOffset(x + dx, y + offset.y)
    }
}

private fun Alignment.Horizontal.fraction(direction: LayoutDirection): Float {
    val start = when (align) {
        HAlign.Start, HAlign.Fill -> 0f
        HAlign.Center -> 0.5f
        HAlign.End -> 1f
    }
    return if (direction == LayoutDirection.Rtl) 1f - start else start
}

private fun Alignment.Vertical.fraction(): Float = when (align) {
    VAlign.Top, VAlign.Fill -> 0f
    VAlign.Center -> 0.5f
    VAlign.Bottom -> 1f
}

/**
 * Shows [content] over the window next to its parent, without blocking the rest, as Compose's
 * `Popup`: aligned inside the parent's rectangle by [alignment], then moved by [offset] (in dp).
 * It shows while it is composed and follows its parent. A click outside or Escape calls
 * [onDismissRequest] (as [properties] allow) and the popup stays until the app stops composing it.
 * Its content has a composition of its own, under the window's, and draws its own background.
 */
@Composable
public fun Popup(
    alignment: Alignment = Alignment.TopStart,
    offset: IntOffset = IntOffset(0, 0),
    onDismissRequest: (() -> Unit)? = null,
    properties: PopupProperties = PopupProperties(),
    content: @Composable () -> Unit,
) {
    val provider = remember(alignment, offset) { AlignmentOffsetPositionProvider(alignment, offset) }
    Popup(provider, onDismissRequest, properties, content)
}

/** A [Popup] placed by [popupPositionProvider]. */
@Composable
public fun Popup(
    popupPositionProvider: PopupPositionProvider,
    onDismissRequest: (() -> Unit)? = null,
    properties: PopupProperties = PopupProperties(),
    content: @Composable () -> Unit,
) {
    val host = LocalRavenHost.current
    val parent = rememberCompositionContext()
    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val currentContent by rememberUpdatedState(content)
    val popup = remember(host) { RavenPopup(host, parent) { currentOnDismissRequest?.invoke() } }
    popup.provider = popupPositionProvider
    popup.properties = properties
    // A marker in the parent's place, kept out of its widget, that follows the parent once a frame.
    RavenWidget(PopupAnchorWidget, Modifier, { bind(popup) })
    DisposableEffect(popup) {
        popup.compose { currentContent() }
        onDispose { popup.dispose() }
    }
}

private val PopupAnchorWidget = WidgetDescriptor("Popup", R_WIDGET_OVERLAY, ChildKind.Many, popup = true)

/**
 * A popup's composition, rooted in the panel given to `Rpopup_open`, which the app keeps: the
 * composition is disposed, then the popup closed. As the follower of its marker node, it opens
 * once its parent is laid out, and moves when the parent's rectangle or its size changes.
 */
internal class RavenPopup(
    private val host: RavenHost,
    parent: CompositionContext,
    private val dismiss: () -> Unit,
) : WidgetFollower {
    val root = RavenNode(Rwidget_create(R_WIDGET_OVERLAY), ChildKind.Many)
    private val composition = Composition(RavenApplier(root, host::onChangesApplied), parent)
    private val selfRef = StableRef.create(this)
    var provider: PopupPositionProvider = AlignmentOffsetPositionProvider(Alignment.TopStart, IntOffset(0, 0))
    var properties: PopupProperties = PopupProperties()
    private var marker: RavenNode? = null
    private var position: IntOffset? = null
    private var focusBack: Rid = R_INVALID_ID
    private var disposed = false

    fun compose(content: @Composable () -> Unit) {
        composition.setContent(content)
        host.popups += this
    }

    override fun attach(widget: Rid) {
        marker = Rwidget_get_user_handle(widget)?.callbackTarget<RavenNode>()
    }

    /** The window and where the popup should be now; null before its parent is in a window. */
    private fun target(): Pair<Rid, IntOffset>? {
        val anchorNode = marker?.parent ?: return null
        val anchor = (if (anchorNode.isContentNode) anchorNode.parent ?: anchorNode else anchorNode).widget
        if (Rwidget_is_valid(anchor) != R_TRUE) return null
        val window = Rwidget_get_window(anchor)
        if (window == R_INVALID_ID) return null
        return window to memScoped {
            val x = alloc<FloatVar>()
            val y = alloc<FloatVar>()
            val w = alloc<FloatVar>()
            val h = alloc<FloatVar>()
            Rwidget_get_rect(anchor, x.ptr, y.ptr, w.ptr, h.ptr)
            val bounds = IntRect(x.value.roundToInt(), y.value.roundToInt(), (x.value + w.value).roundToInt(), (y.value + h.value).roundToInt())
            Rwidget_get_desired_size(root.widget, w.ptr, h.ptr)
            val size = IntSize(w.value.roundToInt(), h.value.roundToInt())
            val direction = if (Rwidget_get_direction(anchor) == R_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
            val ww = alloc<IntVar>()
            val wh = alloc<IntVar>()
            Rwindow_get_size(window, ww.ptr, wh.ptr)
            provider.calculatePosition(bounds, IntSize(ww.value, wh.value), direction, size)
        }
    }

    override fun follow(widget: Rid) {
        if (disposed) return
        val (window, target) = target() ?: return
        if (Rpopup_is_open(root.widget) != R_TRUE) {
            // Not open yet, or Raven closed it without asking while it is still composed: open again.
            focusBack = Rwindow_get_focused_widget(window)
            Rpopup_open(window, root.widget, target.x.toFloat(), target.y.toFloat(), null, null)
            Rpopup_set_dismiss_callback(root.widget, onPopupDismiss, selfRef.asCPointer())
            position = target
            if (properties.focusable) focusFirst(root.widget)
        } else if (target != position) {
            Rpopup_set_position(root.widget, target.x.toFloat(), target.y.toFloat())
            position = target
        }
    }

    /** Not where it should be yet (its parent moved, its size or provider changed): the host waits for the next frame's [follow]. */
    override fun isSettling(widget: Rid): Boolean {
        if (disposed) return false
        val (_, target) = target() ?: return false
        return Rpopup_is_open(root.widget) != R_TRUE || target != position
    }

    override fun detach(widget: Rid) {
        marker = null
    }

    fun dispose() {
        if (disposed) return
        disposed = true
        host.popups -= this
        composition.dispose()
        if (Rwidget_is_valid(root.widget) == R_TRUE) {
            if (Rpopup_is_open(root.widget) == R_TRUE) Rpopup_close(root.widget, 0)
            root.onRelease()
        }
        if (properties.focusable && focusBack != R_INVALID_ID && Rwidget_is_valid(focusBack) == R_TRUE) Rwidget_focus(focusBack)
        selfRef.dispose()
    }

    /** A click outside or Escape: the app decides, as [properties] allow, so Raven keeps the popup. */
    fun onDismiss(reason: RPopupDismissReason): Int {
        val allowed = if (reason == R_POPUP_DISMISS_ESCAPE) properties.dismissOnBackPress else properties.dismissOnClickOutside
        if (allowed) {
            try {
                dismiss()
            } catch (t: Throwable) {
                host.reportError(t)
            }
        }
        return R_FALSE
    }
}

/** Gives the focus to the first widget under [widget], depth first, that takes it. */
private fun focusFirst(widget: Rid): Boolean {
    Rwidget_focus(widget)
    if (Rwidget_is_focused(widget) == R_TRUE) return true
    for (i in 0 until Rwidget_get_child_count(widget)) {
        if (focusFirst(Rwidget_get_child(widget, i))) return true
    }
    return false
}

private val onPopupDismiss = staticCFunction { _: Rid, reason: RPopupDismissReason, userData: COpaquePointer? ->
    userData!!.asStableRef<RavenPopup>().get().onDismiss(reason)
}
