@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import raven.compose.ui.graphics.RectangleShape
import raven.compose.ui.graphics.Shape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import raven.compose.foundation.gestures.NoPressGesture
import raven.compose.foundation.gestures.tapGestures
import raven.compose.foundation.interaction.HoverInteraction
import raven.compose.foundation.interaction.MutableInteractionSource
import raven.compose.foundation.interaction.collectIsHoveredAsState
import raven.compose.foundation.interaction.collectIsPressedAsState
import raven.compose.foundation.interaction.emitInteractions
import raven.compose.ui.IndicationShadeElement
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.composed
import raven.compose.ui.focus.FocusableElement
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.SuspendingPointerInputElement
import raven.compose.ui.input.pointer.currentElement
import raven.compose.ui.layoutWarningSink
import raven.compose.ui.semantics.Role
import raven.compose.ui.semantics.semantics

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
 *
 * It shows [LocalIndication]'s indication, by default the theme's hover and press shades over what
 * follows it in the chain (spec section 6, Interaction and semantics). [role] is the widget's
 * accessible role. Raven's press action has no label, so [onClickLabel] is taken and ignored.
 */
public fun Modifier.clickable(enabled: Boolean = true, onClickLabel: String? = null, role: Role? = null, onClick: () -> Unit): Modifier =
    clickableWith(null, UseLocalIndication, enabled, role, onClick, null, null)

/**
 * As [clickable], emitting its hovers, presses and focus into [interactionSource] (one is made when
 * null), and showing [indication]: null shows none.
 */
public fun Modifier.clickable(
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = clickableWith(interactionSource, indication, enabled, role, onClick, null, null)

/**
 * As [clickable], with a long click and a double click. A press held for the long-press time calls
 * [onLongClick] and isn't a click. The second click of a double click calls [onDoubleClick]
 * instead of [onClick], from Raven's click count; Raven reports each click as it comes, so the
 * first click of a double click has called [onClick] already. The labels are taken and ignored.
 */
public fun Modifier.combinedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = clickableWith(null, UseLocalIndication, enabled, role, onClick, onDoubleClick, onLongClick)

/** As [combinedClickable], emitting into [interactionSource] and showing [indication], as [clickable]'s. */
public fun Modifier.combinedClickable(
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = clickableWith(interactionSource, indication, enabled, role, onClick, onDoubleClick, onLongClick)

/** "The indication `LocalIndication` gives", for the overloads that take none. */
private object UseLocalIndication : Indication

private fun Modifier.clickableWith(
    interactionSource: MutableInteractionSource?,
    indication: Indication?,
    enabled: Boolean,
    role: Role?,
    onClick: () -> Unit,
    onDoubleClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    indicationShape: Shape = RectangleShape,
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val shown = if (indication === UseLocalIndication) LocalIndication.current else indication
    var modifier: Modifier = Modifier
    if (shown === RavenIndication) {
        val hovered by source.collectIsHoveredAsState()
        val pressed by source.collectIsPressedAsState()
        modifier = modifier then IndicationShadeElement(if (!enabled) 0 else if (pressed) 2 else if (hovered) 1 else 0, indicationShape)
    } else if (shown != null) {
        layoutWarningSink("clickable: an Indication of the app's own (${shown::class.simpleName}) isn't drawn; compose-raven draws its own or none")
    }
    modifier = modifier.emitInteractions(if (enabled) source else null)
    if (role != null) modifier = modifier.semantics { this.role = role }
    modifier then ClickableElement(enabled, onClick, onDoubleClick, onLongClick)
}

/**
 * A clickable whose default indication has [shape]'s corners: a clickable `Surface`'s, so its hover
 * and press shade follows the Surface's shape.
 */
internal fun Modifier.clickableShaped(
    interactionSource: MutableInteractionSource?,
    enabled: Boolean,
    role: Role?,
    shape: Shape,
    onClick: () -> Unit,
): Modifier = clickableWith(interactionSource, UseLocalIndication, enabled, role, onClick, null, null, shape)

/**
 * Lets the widget take the keyboard focus: from a click, from Tab, or from a `FocusRequester`.
 * `focusable(false)` takes it away even from a widget that takes it by itself (a button, a text
 * field); dropping `focusable()` from a chain gives the widget its own back.
 */
public fun Modifier.focusable(enabled: Boolean = true, interactionSource: MutableInteractionSource? = null): Modifier =
    if (interactionSource == null) this then FocusableElement(enabled)
    else this then FocusableElement(enabled) then composed { Modifier.emitInteractions(if (enabled) interactionSource else null, hover = false, press = false) }

/**
 * Emits the pointer coming over the widget and leaving it into [interactionSource] as
 * [HoverInteraction]s, as Compose's `hoverable`; while [enabled] is false, nothing.
 */
public fun Modifier.hoverable(interactionSource: MutableInteractionSource, enabled: Boolean = true): Modifier =
    this then composed { Modifier.emitInteractions(if (enabled) interactionSource else null, press = false, focus = false) }
