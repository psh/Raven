@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.input.key

import raven.compose.ui.InputElement
import raven.compose.ui.InputEvent
import raven.compose.ui.InputKind
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier

/** Whether a key went down or came up. */
public enum class KeyEventType { KeyDown, KeyUp }

/**
 * A key going down or up, with the modifier keys held at the time. [isMetaPressed] is the Super
 * key: Cmd on macOS. [isRepeat] is a key down that the keyboard's auto-repeat sent.
 */
public data class KeyEvent(
    val key: Key,
    val type: KeyEventType,
    val isCtrlPressed: Boolean = false,
    val isShiftPressed: Boolean = false,
    val isAltPressed: Boolean = false,
    val isMetaPressed: Boolean = false,
    val isRepeat: Boolean = false,
)

/** A handler of the keys that reach the widget. */
internal data class OnKeyEventElement(val onKeyEvent: (KeyEvent) -> Boolean) : InputElement {
    override fun onInput(event: InputEvent): Boolean = event.toKeyEvent()?.let(onKeyEvent) ?: false
}

/**
 * Calls [onKeyEvent] with each key that reaches the widget: the keys of the focused widget, which
 * bubble up to its ancestors until one consumes them. Returning true consumes the key, so nothing
 * above sees it and Raven does nothing more with it. The widget's own handling comes after, so
 * consuming a key a text field would type keeps it out of the field. [onPreviewKeyEvent] sees a key
 * before any of these.
 */
public fun Modifier.onKeyEvent(onKeyEvent: (KeyEvent) -> Boolean): Modifier = this then OnKeyEventElement(onKeyEvent)

/** An [onPreviewKeyEvent] handler in a chain: called by the window's event hook, not as the widget's input. */
internal data class OnPreviewKeyEventElement(val onPreviewKeyEvent: (KeyEvent) -> Boolean) : Modifier.Element

/**
 * Calls [onPreviewKeyEvent] with each key going to the focused widget, before it and before Raven
 * does anything with it (a text field typing, Tab moving the focus, a shortcut), as Compose's:
 * the handlers from the window's root down to the focused widget, the outer first; returning true
 * consumes the key, so nothing else sees it. Nothing is called while no widget has the focus.
 */
public fun Modifier.onPreviewKeyEvent(onPreviewKeyEvent: (KeyEvent) -> Boolean): Modifier = this then OnPreviewKeyEventElement(onPreviewKeyEvent)

/** The [KeyEvent] of a key down or up; null for any other event. */
internal fun InputEvent.toKeyEvent(): KeyEvent? {
    val type = when (kind) {
        InputKind.KeyDown -> KeyEventType.KeyDown
        InputKind.KeyUp -> KeyEventType.KeyUp
        else -> return null
    }
    return KeyEvent(Key.of(key), type, isCtrlPressed, isShiftPressed, isAltPressed, isMetaPressed, isRepeat)
}
