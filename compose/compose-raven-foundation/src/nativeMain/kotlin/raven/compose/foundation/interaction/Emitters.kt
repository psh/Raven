@file:OptIn(raven.compose.ui.InternalComposeRavenApi::class)

package raven.compose.foundation.interaction

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import raven.compose.ui.InputElement
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.InputEvent
import raven.compose.ui.InputKind
import raven.compose.ui.Modifier
import raven.compose.ui.input.pointer.PointerEvent
import raven.compose.ui.input.pointer.PointerEventListenerElement
import raven.compose.ui.input.pointer.PointerEventType

/**
 * One composable's hovers, presses and focus as it emits them into [source]: remembered with the
 * composable, so an interaction begun before a recomposition ends after it.
 */
internal class InteractionTracker(val source: MutableInteractionSource) {
    var enter: HoverInteraction.Enter? = null
    var pressed: PressInteraction.Press? = null
    var inside = false
    var focus: FocusInteraction.Focus? = null

    /** Ends what is under way, for a composable leaving or changing source. */
    fun end() {
        enter?.let { source.tryEmit(HoverInteraction.Exit(it)) }
        pressed?.let { source.tryEmit(PressInteraction.Cancel(it)) }
        focus?.let { source.tryEmit(FocusInteraction.Unfocus(it)) }
        enter = null
        pressed = null
        focus = null
    }
}

/**
 * What a composable's hovers and presses are, emitted from its widget's pointer events, which it
 * watches without consuming: an Enter and an Exit; a press of the primary button, released over the
 * widget, or cancelled when the pointer leaves it or a drag takes the pointer (a move another
 * handler consumed).
 */
internal class PointerInteractionsElement(val tracker: InteractionTracker, val hover: Boolean, val press: Boolean) : PointerEventListenerElement {
    override fun onPointerEvent(event: PointerEvent) {
        val t = tracker
        when (event.type) {
            PointerEventType.Enter -> {
                t.inside = true
                if (hover && t.enter == null) t.enter = HoverInteraction.Enter().also(t.source::tryEmit)
            }
            PointerEventType.Exit -> {
                t.inside = false
                // leaving while pressed cancels the press, as Compose's tap detection does past the bounds
                t.pressed?.let { t.source.tryEmit(PressInteraction.Cancel(it)) }
                t.pressed = null
                t.enter?.let { t.source.tryEmit(HoverInteraction.Exit(it)) }
                t.enter = null
            }
            PointerEventType.Press -> if (press && t.pressed == null && (event.button == null || event.button == PointerButton.Primary)) {
                t.inside = true
                t.pressed = PressInteraction.Press(event.changes.firstOrNull()?.position ?: Offset.Zero).also(t.source::tryEmit)
            }
            PointerEventType.Release -> t.pressed?.let {
                t.source.tryEmit(if (t.inside) PressInteraction.Release(it) else PressInteraction.Cancel(it))
                t.pressed = null
            }
            PointerEventType.Move -> t.pressed?.let {
                if (event.changes.any { change -> change.isConsumed }) {
                    t.source.tryEmit(PressInteraction.Cancel(it))
                    t.pressed = null
                }
            }
            else -> Unit
        }
    }

    override fun equals(other: Any?): Boolean = other is PointerInteractionsElement && other.tracker === tracker && other.hover == hover && other.press == press

    override fun hashCode(): Int = tracker.hashCode()
}

/** The focus coming and going, emitted as a [FocusInteraction]. */
internal class FocusInteractionsElement(val tracker: InteractionTracker) : InputElement {
    override fun onInput(event: InputEvent): Boolean {
        val t = tracker
        when (event.kind) {
            InputKind.FocusGained -> if (t.focus == null) t.focus = FocusInteraction.Focus().also(t.source::tryEmit)
            InputKind.FocusLost -> {
                t.focus?.let { t.source.tryEmit(FocusInteraction.Unfocus(it)) }
                t.focus = null
            }
            else -> Unit
        }
        return false
    }

    override fun equals(other: Any?): Boolean = other is FocusInteractionsElement && other.tracker === tracker

    override fun hashCode(): Int = tracker.hashCode()
}

/**
 * [source]'s hovers, presses and focus, from the widget: what a composable given an
 * `interactionSource` adds to its modifier. What is under way ends when the composable leaves or
 * takes another source.
 */
@Composable
internal fun Modifier.emitInteractions(source: MutableInteractionSource?, hover: Boolean = true, press: Boolean = true, focus: Boolean = true): Modifier {
    if (source == null) return this
    val tracker = remember(source) { InteractionTracker(source) }
    DisposableEffect(tracker) { onDispose { tracker.end() } }
    var modifier = this
    if (hover || press) modifier = modifier then PointerInteractionsElement(tracker, hover, press)
    if (focus) modifier = modifier then FocusInteractionsElement(tracker)
    return modifier
}
