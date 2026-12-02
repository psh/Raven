@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.input.nestedscroll

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.set
import kotlinx.cinterop.staticCFunction
import raven.cinterop.RScrollHookPhase
import raven.cinterop.RScrollSource
import raven.cinterop.R_SCROLL_HOOK_PRE
import raven.cinterop.R_SCROLL_SOURCE_GLIDE
import raven.cinterop.Rid
import raven.cinterop.Rscroll_box_set_scroll_hook
import raven.cinterop.Rwidget_get_user_handle
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.RavenNode
import raven.compose.ui.geometry.Offset
import raven.native.callbackTarget

/** What scrolled, as Compose's `NestedScrollSource`. */
public class NestedScrollSource private constructor(private val name: String) {
    override fun toString(): String = name

    public companion object {
        /** The user: the wheel, a trackpad, a finger dragging. */
        public val UserInput: NestedScrollSource = NestedScrollSource("UserInput")

        /** Something else moving the content: the glide after a fling. */
        public val SideEffect: NestedScrollSource = NestedScrollSource("SideEffect")
    }
}

/**
 * Takes part in the scrolling of a scrollable inside it, as Compose's `NestedScrollConnection`.
 * Deltas are as in Compose: in dp, negative when the content scrolls towards its end (the wheel
 * turned down, a finger moving up). Each returns what it took.
 */
public interface NestedScrollConnection {
    /** Before the scrollable applies [available]: what this takes of it, which the scrollable doesn't get. */
    public fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = Offset.Zero

    /** After it: [consumed] by the scrollable and those below, [available] left at the end of its range. */
    public fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = Offset.Zero
}

/** A connection in a Modifier chain, for the scrollables inside the widget. */
internal class NestedScrollElement(val connection: NestedScrollConnection) : Modifier.Element

/**
 * Has [connection] take part in the scrolling of the `VerticalScroll`, `HorizontalScroll`,
 * `LazyColumn` and `LazyRow` inside the widget (or the widget itself), as Compose's `nestedScroll`:
 * before each scroll of the user, outermost first, and after it, innermost first. Scrollbar drags,
 * keys and `scrollTo` aren't offered, nor are `ListView` and `TreeView`, which scroll inside their
 * own widgets.
 */
public fun Modifier.nestedScroll(connection: NestedScrollConnection): Modifier = this then NestedScrollElement(connection)

/** Has [box], a scroll box whose node is made through the binding layer, offer its scrolling to the connections around it. */
@InternalComposeRavenApi
public fun installNestedScroll(box: Rid) {
    Rscroll_box_set_scroll_hook(box, onScrollHook, Rwidget_get_user_handle(box))
}

@InternalComposeRavenApi
public fun uninstallNestedScroll(box: Rid) {
    Rscroll_box_set_scroll_hook(box, null, null)
}

private val onScrollHook = staticCFunction {
        _: Rid, phase: RScrollHookPhase, source: RScrollSource, availableX: Float, availableY: Float,
        consumedX: CPointer<FloatVar>?, consumedY: CPointer<FloatVar>?, userData: COpaquePointer? ->
    val node = userData?.callbackTarget<RavenNode>() ?: return@staticCFunction
    try {
        val taken = node.nestedScroll(
            pre = phase == R_SCROLL_HOOK_PRE,
            source = if (source == R_SCROLL_SOURCE_GLIDE) NestedScrollSource.SideEffect else NestedScrollSource.UserInput,
            // Raven's are changes of the offset; Compose's deltas go the other way.
            available = Offset(0f - availableX, 0f - availableY),
        )
        consumedX!![0] = 0f - taken.x
        consumedY!![0] = 0f - taken.y
    } catch (t: Throwable) {
        node.host?.reportError(t)
    }
}
