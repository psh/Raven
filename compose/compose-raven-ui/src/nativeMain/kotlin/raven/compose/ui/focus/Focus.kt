@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.focus

import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_focus
import raven.cinterop.Rwidget_is_focused
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.R_FOCUS_NEXT
import raven.cinterop.R_FOCUS_PREVIOUS
import raven.cinterop.Rwindow_clear_focus
import raven.cinterop.Rwindow_move_focus
import raven.compose.ui.InputElement
import raven.compose.ui.InputEvent
import raven.compose.ui.InputKind
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.warnOnce

// Keyboard focus is Raven's: these ask for it, follow it and clear it. Tab traversal is Raven's own.

/**
 * Whether the widget may take the keyboard focus, as `Modifier.focusable` gives it. The last one in
 * the chain wins.
 */
@InternalComposeRavenApi
public data class FocusableElement(val enabled: Boolean) : Modifier.Element

/**
 * Moves the keyboard focus to a widget from code: give the widget `Modifier.focusRequester(it)`,
 * then call [requestFocus], in an event handler or a `LaunchedEffect`. The widget must be able to
 * take the focus (a text field, a button, or `Modifier.focusable()`); Raven ignores the request
 * otherwise.
 */
public class FocusRequester {
    public companion object {
        /** For [FocusProperties.enter] and [FocusProperties.exit]: the move as it would be. Ignored by Raven. */
        public val Default: FocusRequester = FocusRequester()

        /** For [FocusProperties.enter] and [FocusProperties.exit]: no move. Ignored by Raven. */
        public val Cancel: FocusRequester = FocusRequester()
    }

    // The widgets of the nodes whose chains hold this requester, in the order they took it.
    private val widgets = mutableListOf<Rid>()

    internal fun attach(widget: Rid) {
        widgets += widget
    }

    internal fun detach(widget: Rid) {
        widgets -= widget
    }

    /**
     * Gives the keyboard focus to the first widget of this requester that takes it. Throws when no
     * widget in the composition has it, as Compose does.
     */
    public fun requestFocus() {
        check(widgets.isNotEmpty()) { "FocusRequester is not initialized: no composable has Modifier.focusRequester with it" }
        for (widget in widgets) {
            if (Rwidget_is_valid(widget) != R_TRUE) continue
            Rwidget_focus(widget)
            if (Rwidget_is_focused(widget) == R_TRUE) return
        }
    }
}

/** A [FocusRequester] in a chain. Every one in the chain applies. */
internal data class FocusRequesterElement(val requester: FocusRequester) : Modifier.Element

/** Lets [focusRequester] move the keyboard focus to this widget. */
public fun Modifier.focusRequester(focusRequester: FocusRequester): Modifier = this then FocusRequesterElement(focusRequester)

/** Whether a widget has the keyboard focus. */
public interface FocusState {
    public val isFocused: Boolean
}

private data class RavenFocusState(override val isFocused: Boolean) : FocusState

/** A handler of the widget's focus changes. It never consumes them. */
internal data class OnFocusChangedElement(val onFocusChanged: (FocusState) -> Unit) : InputElement {
    override fun onInput(event: InputEvent): Boolean {
        when (event.kind) {
            InputKind.FocusGained -> onFocusChanged(RavenFocusState(isFocused = true))
            InputKind.FocusLost -> onFocusChanged(RavenFocusState(isFocused = false))
            else -> {}
        }
        return false
    }
}

/**
 * Calls [onFocusChanged] each time the widget takes or loses the keyboard focus. Raven tells only
 * the widget itself, so a parent isn't told when a child's focus changes, and nothing is called
 * for the state the widget starts in.
 */
public fun Modifier.onFocusChanged(onFocusChanged: (FocusState) -> Unit): Modifier = this then OnFocusChangedElement(onFocusChanged)

/**
 * What Compose's `focusProperties` sets. Only [canFocus] is Raven's (`Rwidget_set_focusable`): the
 * links to other widgets ([next], [previous], [up], [down], [start], [end], [enter], [exit]) are
 * taken and ignored with a warning, as Raven's Tab order is the widgets' order.
 */
public class FocusProperties internal constructor() {
    /** false: the widget never takes the keyboard focus, from Tab, a click or a [FocusRequester]. */
    public var canFocus: Boolean = true

    internal var linked = false

    public var next: FocusRequester? = null
        set(value) { field = value; linked = true }
    public var previous: FocusRequester? = null
        set(value) { field = value; linked = true }
    public var up: FocusRequester? = null
        set(value) { field = value; linked = true }
    public var down: FocusRequester? = null
        set(value) { field = value; linked = true }
    public var start: FocusRequester? = null
        set(value) { field = value; linked = true }
    public var end: FocusRequester? = null
        set(value) { field = value; linked = true }
    public var enter: (FocusDirection) -> FocusRequester = { FocusRequester.Default }
        set(value) { field = value; linked = true }
    public var exit: (FocusDirection) -> FocusRequester = { FocusRequester.Default }
        set(value) { field = value; linked = true }
}

/** [focusProperties] in a chain: whether the widget may take the focus. */
@InternalComposeRavenApi
public data class FocusPropertiesElement(val canFocus: Boolean) : Modifier.Element

/**
 * Sets the widget's focus properties, as Compose's: `focusProperties { canFocus = false }` keeps
 * the keyboard focus off it, winning over `focusable` and the widget's own; taken away, the widget
 * takes the focus as it did. The links to other widgets are ignored, with a warning.
 */
public fun Modifier.focusProperties(scope: FocusProperties.() -> Unit): Modifier {
    val properties = FocusProperties().apply(scope)
    if (properties.linked) warnOnce("focusProperties: Raven's Tab order is the widgets' order, so next, previous, up, down, start, end, enter and exit are ignored")
    return this then FocusPropertiesElement(properties.canFocus)
}

/**
 * Which way the focus moves, as Compose's. Raven moves it in Tab's order: [Next] and [Previous]
 * move it; the others, a move on the screen or in and out of a group, are values only.
 */
public value class FocusDirection private constructor(private val value: Int) {
    override fun toString(): String = when (value) {
        1 -> "Next"
        2 -> "Previous"
        3 -> "Left"
        4 -> "Right"
        5 -> "Up"
        6 -> "Down"
        7 -> "Enter"
        else -> "Exit"
    }

    public companion object {
        public val Next: FocusDirection = FocusDirection(1)
        public val Previous: FocusDirection = FocusDirection(2)
        public val Left: FocusDirection = FocusDirection(3)
        public val Right: FocusDirection = FocusDirection(4)
        public val Up: FocusDirection = FocusDirection(5)
        public val Down: FocusDirection = FocusDirection(6)
        public val Enter: FocusDirection = FocusDirection(7)
        public val Exit: FocusDirection = FocusDirection(8)
    }
}

/** What the window's keyboard focus can be told: `LocalFocusManager.current`. */
public interface FocusManager {
    /**
     * Moves the keyboard focus as Tab ([FocusDirection.Next]) or Shift+Tab
     * ([FocusDirection.Previous]) does, wrapping, inside an open dialog; false when nothing took
     * it. The other directions move nothing and return false, with a warning: Raven has no
     * geometric or group moves.
     */
    public fun moveFocus(focusDirection: FocusDirection): Boolean

    /**
     * Leaves the window with no focused widget: the widget that had the focus loses it, and keys go
     * to the window (`Window(onKeyEvent)`) until something takes the focus again. [force] is
     * Compose's, and changes nothing: Raven always clears it.
     */
    public fun clearFocus(force: Boolean = false)
}

/** The [FocusManager] of one Raven window. */
internal class WindowFocusManager(private val window: Rid) : FocusManager {
    override fun clearFocus(force: Boolean) = Rwindow_clear_focus(window)

    override fun moveFocus(focusDirection: FocusDirection): Boolean = when (focusDirection) {
        FocusDirection.Next -> Rwindow_move_focus(window, R_FOCUS_NEXT) == R_TRUE
        FocusDirection.Previous -> Rwindow_move_focus(window, R_FOCUS_PREVIOUS) == R_TRUE
        else -> {
            warnOnce("moveFocus($focusDirection): Raven moves the focus only in Tab's order, Next and Previous")
            false
        }
    }
}
