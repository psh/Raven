@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.focus.FocusableElement
import raven.compose.ui.input.pointer.AwaitPointerEventScope
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.SuspendingPointerInputElement
import raven.compose.ui.input.pointer.awaitFirstDown
import raven.compose.ui.input.pointer.changedToUp
import raven.compose.ui.input.pointer.currentElement
import raven.compose.ui.input.pointer.isOutOfBounds

/**
 * A click handler on the widget's pointer input: a press of the primary button that nothing
 * consumed, then its release over the widget. With [onDoubleClick], the second click of a double
 * click calls it instead of [onClick]. The coroutine restarts only when [enabled] changes, and
 * reads the latest callbacks from the element in the chain.
 */
internal class ClickableElement(
    val enabled: Boolean,
    val onClick: () -> Unit,
    val onDoubleClick: (() -> Unit)? = null,
) : SuspendingPointerInputElement() {
    override val keys: List<Any?> = listOf(enabled)
    override val block: suspend PointerInputScope.() -> Unit = { if (enabled) awaitPointerEventScope { clicks { currentElement as ClickableElement } } }
}

/** Clicks for as long as the gesture lives: each one calls [element]'s callbacks at the time. */
private suspend fun AwaitPointerEventScope.clicks(element: () -> ClickableElement) {
    while (true) {
        val down = awaitFirstDown()
        if (currentEvent.button != PointerButton.Primary) continue
        down.consume()
        val clicks = currentEvent.clicks
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes[0]
            // Taken by another gesture, or left: the release will land elsewhere.
            if (event.type == PointerEventType.Exit || (change.isConsumed && event.type != PointerEventType.Release)) break
            if (event.type == PointerEventType.Release && event.button == PointerButton.Primary) {
                if (change.changedToUp() && !change.isOutOfBounds(size)) {
                    change.consume()
                    val clickable = element()
                    val double = clickable.onDoubleClick
                    if (double != null && clicks == 2) double() else clickable.onClick()
                }
                break
            }
        }
    }
}

/**
 * Calls [onClick] when the widget is clicked with the primary button: pressed, then released with
 * the pointer still over it, as Compose's `clickable`. Both are consumed, so the handlers after it
 * and its ancestors' leave them alone; a press another handler consumed first isn't a click, and a
 * release outside the widget cancels it. While [enabled] is false it does nothing.
 */
public fun Modifier.clickable(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this then ClickableElement(enabled, onClick)

/**
 * As [clickable], and the second click of a double click calls [onDoubleClick] instead of
 * [onClick], from Raven's click count. Raven reports each click as it comes, so the first click of
 * a double click has called [onClick] already.
 */
public fun Modifier.combinedClickable(
    enabled: Boolean = true,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = this then ClickableElement(enabled, onClick, onDoubleClick)

/**
 * Lets the widget take the keyboard focus: from a click, from Tab, or from a `FocusRequester`.
 * Raven has no getter for whether a widget takes the focus by itself, so `focusable(false)`, or
 * dropping `focusable()` from a chain, takes it away even from a widget that takes it by itself (a
 * button, a text field).
 */
public fun Modifier.focusable(enabled: Boolean = true): Modifier = this then FocusableElement(enabled)
