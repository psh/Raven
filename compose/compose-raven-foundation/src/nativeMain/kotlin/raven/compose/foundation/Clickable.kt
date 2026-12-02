@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.focus.FocusableElement
import raven.compose.foundation.gestures.NoPressGesture
import raven.compose.foundation.gestures.tapGestures
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.SuspendingPointerInputElement
import raven.compose.ui.input.pointer.currentElement

/**
 * A click handler on the widget's pointer input, over the tap detector: a press of the primary
 * button that nothing consumed, then its release over the widget. With [onDoubleClick], the second
 * click of a double click calls it instead of [onClick]; with [onLongClick], a press held for the
 * long-press time calls it instead. The coroutine restarts only when [enabled] changes, and reads
 * the latest callbacks from the element in the chain.
 */
internal class ClickableElement(
    val enabled: Boolean,
    val onClick: () -> Unit,
    val onDoubleClick: (() -> Unit)? = null,
    val onLongClick: (() -> Unit)? = null,
) : SuspendingPointerInputElement() {
    override val keys: List<Any?> = listOf(enabled)
    override val block: suspend PointerInputScope.() -> Unit = { if (enabled) clicks() }
}

private suspend fun PointerInputScope.clicks() {
    fun element() = currentElement as ClickableElement
    tapGestures(
        onPress = { NoPressGesture },
        onLongPress = { element().onLongClick?.let { longClick -> { _: Offset -> longClick() } } },
        // Raven counts the clicks of a double click: no waiting for a second tap.
        onDoubleTap = { null },
        onTap = { _, clicks ->
            val clickable = element()
            val double = clickable.onDoubleClick
            if (double != null && clicks == 2) double() else clickable.onClick()
        },
    )
}

/**
 * Calls [onClick] when the widget is clicked with the primary button: pressed, then released with
 * the pointer still over it, as Compose's `clickable`. Both are consumed, so the handlers after it
 * and its ancestors' leave them alone; a press another handler consumed first isn't a click, and a
 * release outside the widget, or a drag that takes the pointer, cancels it. While [enabled] is
 * false it does nothing.
 */
public fun Modifier.clickable(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this then ClickableElement(enabled, onClick)

/**
 * As [clickable], with a long click and a double click. A press held for the long-press time calls
 * [onLongClick] and isn't a click. The second click of a double click calls [onDoubleClick]
 * instead of [onClick], from Raven's click count; Raven reports each click as it comes, so the
 * first click of a double click has called [onClick] already.
 */
public fun Modifier.combinedClickable(
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = this then ClickableElement(enabled, onClick, onDoubleClick, onLongClick)

/**
 * Lets the widget take the keyboard focus: from a click, from Tab, or from a `FocusRequester`.
 * Raven has no getter for whether a widget takes the focus by itself, so `focusable(false)`, or
 * dropping `focusable()` from a chain, takes it away even from a widget that takes it by itself (a
 * button, a text field).
 */
public fun Modifier.focusable(enabled: Boolean = true): Modifier = this then FocusableElement(enabled)
