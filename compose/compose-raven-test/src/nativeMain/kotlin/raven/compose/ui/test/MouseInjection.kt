@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.test

import raven.cinterop.RMouseButton
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_MOUSE_MIDDLE
import raven.cinterop.R_MOUSE_RIGHT
import raven.cinterop.R_MOUSE_X1
import raven.cinterop.R_MOUSE_X2
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.cinterop.Rwindow_inject_mouse_wheel
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.platform.ViewConfiguration

/** A mouse button, for [MouseInjectionScope]: [Back] and [Forward] are the side buttons. */
public enum class MouseButton(internal val raven: RMouseButton) {
    Primary(R_MOUSE_LEFT),
    Secondary(R_MOUSE_RIGHT),
    Tertiary(R_MOUSE_MIDDLE),
    Back(R_MOUSE_X1),
    Forward(R_MOUSE_X2),
}

/** Which way a [MouseInjectionScope.scroll] turns the wheel. */
public enum class ScrollWheel { Vertical, Horizontal }

/**
 * Drives the mouse over one node, as Compose's `MouseInjectionScope`: positions are in logical
 * units (dp), relative to the node's widget, and each call goes to Raven at once
 * (`Rwindow_inject_mouse_*`), so the widget under the pointer receives it as the user's would.
 * Time passes only through [advanceEventTime] and the `delayMillis` of the moves, as frames of the
 * test's `mainClock`.
 */
public class MouseInjectionScope internal constructor(private val scope: RavenTestScope, private val widget: Rid) {
    private val window: Rid = Rwidget_get_window(widget)

    /** The node's widget, in its window, now. */
    private val rect: WidgetRect get() = widgetRect(widget)

    public val width: Float get() = rect.width
    public val height: Float get() = rect.height

    /** The middle of the node. */
    public val center: Offset get() = Offset(width / 2, height / 2)

    /** The timings the gestures go by. */
    public val viewConfiguration: ViewConfiguration get() = ViewConfiguration.Default

    /** Where the pointer is, relative to the node. */
    public var currentPosition: Offset = center
        private set

    /** Moves the pointer to [position] in the node, after [delayMillis] of the test's clock. */
    public fun moveTo(position: Offset, delayMillis: Long = 0) {
        advanceEventTime(delayMillis)
        val r = rect
        currentPosition = position
        Rwindow_inject_mouse_move(window, r.x + position.x, r.y + position.y)
    }

    /** Moves the pointer by [delta], after [delayMillis] of the test's clock. */
    public fun moveBy(delta: Offset, delayMillis: Long = 0): Unit = moveTo(currentPosition + delta, delayMillis)

    /** Presses [button] where the pointer is. */
    public fun press(button: MouseButton = MouseButton.Primary) {
        Rwindow_inject_mouse_button(window, button.raven, R_TRUE)
    }

    /** Releases [button] where the pointer is. */
    public fun release(button: MouseButton = MouseButton.Primary) {
        Rwindow_inject_mouse_button(window, button.raven, R_FALSE)
    }

    /** Moves the pointer out of the window, so it leaves every widget. */
    public fun exit() {
        Rwindow_inject_mouse_move(window, -10f, -10f)
    }

    /** Turns the wheel by [delta] lines where the pointer is: positive scrolls down, or right. */
    public fun scroll(delta: Float, scrollWheel: ScrollWheel = ScrollWheel.Vertical) {
        // Raven's wheel is positive up and left.
        if (scrollWheel == ScrollWheel.Vertical) Rwindow_inject_mouse_wheel(window, 0f, -delta) else Rwindow_inject_mouse_wheel(window, -delta, 0f)
    }

    /** Lets [durationMillis] of the test's clock pass: whole frames, so timeouts and animations move on. */
    public fun advanceEventTime(durationMillis: Long) {
        if (durationMillis > 0) scope.mainClock.advanceTimeBy(durationMillis)
    }
}

/** Moves to [position] and clicks the primary button. */
public fun MouseInjectionScope.click(position: Offset = center) {
    moveTo(position)
    press()
    release()
}

/** Moves to [position] and clicks the secondary button. */
public fun MouseInjectionScope.rightClick(position: Offset = center) {
    moveTo(position)
    press(MouseButton.Secondary)
    release(MouseButton.Secondary)
}

/**
 * Moves to [position] and clicks twice, 50 ms of the test's clock apart: past the shortest double
 * tap, and well inside Raven's double-click time.
 */
public fun MouseInjectionScope.doubleClick(position: Offset = center) {
    click(position)
    advanceEventTime(viewConfiguration.doubleTapMinTimeMillis + 10)
    press()
    release()
}

/** Moves to [position] and holds the primary button past the long-press time before releasing it. */
public fun MouseInjectionScope.longClick(position: Offset = center) {
    moveTo(position)
    press()
    advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
    release()
}
