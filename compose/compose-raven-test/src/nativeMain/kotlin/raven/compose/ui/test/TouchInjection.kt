@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.test

import raven.cinterop.R_FALSE
import raven.cinterop.R_GESTURE_BEGIN
import raven.cinterop.R_GESTURE_END
import raven.cinterop.R_GESTURE_PINCH
import raven.cinterop.R_GESTURE_UPDATE
import raven.cinterop.Rwindow_inject_mouse_move
import raven.cinterop.Rwindow_inject_trackpad_gesture
import raven.cinterop.Rwindow_inject_trackpad_scroll
import raven.cinterop.Rwindow_advance_touch
import raven.cinterop.Rwindow_inject_trackpad_scroll_end
import raven.cinterop.R_PEN_BUTTON_BARREL
import raven.cinterop.R_PEN_DOWN
import raven.cinterop.R_PEN_HOVER
import raven.cinterop.R_PEN_LEAVE
import raven.cinterop.R_PEN_MOVE
import raven.cinterop.R_PEN_UP
import raven.cinterop.R_TOUCH_DOWN
import raven.cinterop.R_TOUCH_MOVE
import raven.cinterop.R_TOUCH_UP
import raven.cinterop.R_TRUE
import raven.cinterop.RPenPhase
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_pen
import raven.cinterop.Rwindow_inject_touch
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.platform.ViewConfiguration

/**
 * Drives fingers over one node, as Compose's `TouchInjectionScope`: positions in logical units (dp)
 * relative to the node's widget, sent to Raven at once (`Rwindow_inject_touch`), so Raven turns them
 * into taps, scrolling, long presses and the mouse as it would the user's. Time passes through
 * [advanceEventTime] and the `delayMillis` of the moves: Raven's touch clock (its long press and its
 * speeds) and the test's `mainClock` alike.
 */
public class TouchInjectionScope internal constructor(private val scope: RavenTestScope, private val widget: Rid) {
    private val window: Rid = Rwidget_get_window(widget)
    private val rect: WidgetRect get() = widgetRect(widget)
    private val fingers = HashMap<Int, Offset>()

    public val width: Float get() = rect.width
    public val height: Float get() = rect.height

    /** The middle of the node. */
    public val center: Offset get() = Offset(width / 2, height / 2)

    /** The timings the gestures go by. */
    public val viewConfiguration: ViewConfiguration get() = ViewConfiguration.Default

    /** Where the finger [pointerId] is, relative to the node, or null when it isn't down. */
    public fun currentPosition(pointerId: Int = 0): Offset? = fingers[pointerId]

    private fun send(pointerId: Int, phase: UInt, position: Offset) {
        val r = rect
        Rwindow_inject_touch(window, pointerId + 1, phase, r.x + position.x, r.y + position.y)
    }

    /** Puts the finger [pointerId] down at [position]. */
    public fun down(pointerId: Int, position: Offset) {
        check(pointerId !in fingers) { "finger $pointerId is already down" }
        fingers[pointerId] = position
        send(pointerId, R_TOUCH_DOWN, position)
    }

    /** Puts the first finger down at [position]. */
    public fun down(position: Offset): Unit = down(0, position)

    /** Moves the finger [pointerId] to [position], after [delayMillis]. */
    public fun moveTo(pointerId: Int, position: Offset, delayMillis: Long = 0) {
        check(pointerId in fingers) { "finger $pointerId is not down" }
        advanceEventTime(delayMillis)
        fingers[pointerId] = position
        send(pointerId, R_TOUCH_MOVE, position)
    }

    /** Moves the first finger to [position], after [delayMillis]. */
    public fun moveTo(position: Offset, delayMillis: Long = 0): Unit = moveTo(0, position, delayMillis)

    /** Moves the finger [pointerId] by [delta], after [delayMillis]. */
    public fun moveBy(pointerId: Int, delta: Offset, delayMillis: Long = 0): Unit = moveTo(pointerId, fingers.getValue(pointerId) + delta, delayMillis)

    /** Moves the first finger by [delta], after [delayMillis]. */
    public fun moveBy(delta: Offset, delayMillis: Long = 0): Unit = moveBy(0, delta, delayMillis)

    /** Lifts the finger [pointerId] where it is. */
    public fun up(pointerId: Int = 0) {
        val position = fingers.remove(pointerId) ?: error("finger $pointerId is not down")
        send(pointerId, R_TOUCH_UP, position)
    }

    /** Lets [durationMillis] pass: Raven's touch clock, then whole frames of the test's clock. */
    public fun advanceEventTime(durationMillis: Long) {
        if (durationMillis <= 0) return
        Rwindow_advance_touch(window, durationMillis / 1000.0)
        scope.mainClock.advanceTimeBy(durationMillis)
    }
}

/** A tap at [position]: down and up at once. */
public fun TouchInjectionScope.click(position: Offset = center) {
    down(position)
    up()
}

/** A finger resting at [position] past the long-press time, then lifted. */
public fun TouchInjectionScope.longClick(position: Offset = center, durationMillis: Long = viewConfiguration.longPressTimeoutMillis + 200) {
    down(position)
    advanceEventTime(durationMillis)
    up()
}

/** A finger from [start] to [end] in [durationMillis], in steps of a frame, then lifted. */
public fun TouchInjectionScope.swipe(start: Offset, end: Offset, durationMillis: Long = 200) {
    down(start)
    val steps = (durationMillis / FRAME_MILLIS).coerceAtLeast(1)
    for (i in 1..steps) moveTo(start + (end - start) * (i.toFloat() / steps), FRAME_MILLIS)
    up()
}

/**
 * A long press at [start], then a drag to [end] and the lift: what drags under Raven's
 * `R_TOUCH_LONG_PRESS_DRAG` (a tree's items, a text field's selection, an app's drag source).
 */
public fun TouchInjectionScope.longPressAndDrag(start: Offset, end: Offset, durationMillis: Long = 200) {
    down(start)
    advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
    val steps = (durationMillis / FRAME_MILLIS).coerceAtLeast(1)
    for (i in 1..steps) moveTo(start + (end - start) * (i.toFloat() / steps), FRAME_MILLIS)
    up()
}

/** Two fingers from [start0] and [start1] to [end0] and [end1] in [durationMillis]: a pinch, a spread or a turn. */
public fun TouchInjectionScope.pinch(start0: Offset, end0: Offset, start1: Offset, end1: Offset, durationMillis: Long = 400) {
    down(0, start0)
    down(1, start1)
    val steps = (durationMillis / FRAME_MILLIS).coerceAtLeast(1)
    for (i in 1..steps) {
        val t = i.toFloat() / steps
        moveTo(0, start0 + (end0 - start0) * t, FRAME_MILLIS)
        moveTo(1, start1 + (end1 - start1) * t)
    }
    up(1)
    up(0)
}

/**
 * Drives a pen over one node: down with a pressure and a tilt, moves, up, hovering near the screen,
 * and its eraser end. Positions as [TouchInjectionScope]'s, sent through `Rwindow_inject_pen`.
 */
public class PenInjectionScope internal constructor(private val scope: RavenTestScope, private val widget: Rid) {
    private val window: Rid = Rwidget_get_window(widget)
    private val rect: WidgetRect get() = widgetRect(widget)
    private var touching = false
    private var erasing = false
    private var barrel = false

    public val center: Offset get() = Offset(rect.width / 2, rect.height / 2)

    /** Where the pen is, relative to the node. */
    public var currentPosition: Offset = center
        private set

    private fun send(phase: RPenPhase, position: Offset, pressure: Float, tilt: Offset) {
        currentPosition = position
        val r = rect
        Rwindow_inject_pen(
            window, phase, r.x + position.x, r.y + position.y, pressure, tilt.x, tilt.y,
            if (barrel) R_PEN_BUTTON_BARREL.toUInt() else 0u, if (erasing) R_TRUE else R_FALSE,
        )
    }

    /** Moves the pen near the screen without touching it, to [position]. */
    public fun hover(position: Offset) {
        check(!touching) { "the pen is down: moveTo moves it" }
        send(R_PEN_HOVER, position, 0f, Offset.Zero)
    }

    /** Puts the tip down at [position] with [pressure] (0 to 1) and [tilt] in degrees; [barrelButton] held makes it the secondary button. */
    public fun down(position: Offset, pressure: Float = 1f, tilt: Offset = Offset.Zero, barrelButton: Boolean = false) {
        barrel = barrelButton
        touching = true
        send(R_PEN_DOWN, position, pressure, tilt)
    }

    /** Moves the tip, touching, to [position] with [pressure] and [tilt]. */
    public fun moveTo(position: Offset, pressure: Float = 1f, tilt: Offset = Offset.Zero, delayMillis: Long = 0) {
        check(touching) { "the pen is not down: hover moves it near the screen" }
        if (delayMillis > 0) {
            Rwindow_advance_touch(window, delayMillis / 1000.0)
            scope.mainClock.advanceTimeBy(delayMillis)
        }
        send(R_PEN_MOVE, position, pressure, tilt)
    }

    /** Lifts the tip where it is. */
    public fun up() {
        check(touching) { "the pen is not down" }
        touching = false
        send(R_PEN_UP, currentPosition, 0f, Offset.Zero)
        barrel = false
    }

    /** Takes the pen out of reach. */
    public fun leave() {
        send(R_PEN_LEAVE, currentPosition, 0f, Offset.Zero)
    }

    /** Runs [block] with the pen's eraser end. */
    public fun eraser(block: PenInjectionScope.() -> Unit) {
        erasing = true
        try {
            block()
        } finally {
            erasing = false
        }
    }
}

/** A stroke from [start] to [end] in [steps] moves at [pressure]. */
public fun PenInjectionScope.stroke(start: Offset, end: Offset, pressure: Float = 1f, tilt: Offset = Offset.Zero, steps: Int = 4) {
    down(start, pressure, tilt)
    for (i in 1..steps) moveTo(start + (end - start) * (i.toFloat() / steps), pressure, tilt)
    up()
}

/**
 * Drives a trackpad's two-finger gestures over one node, as the system recognizes them
 * (`Rwindow_inject_trackpad_gesture`): a pinch, a turn and a pan, at the node's [center] by default.
 */
public class TrackpadInjectionScope internal constructor(private val scope: RavenTestScope, private val widget: Rid) {
    private val window: Rid = Rwidget_get_window(widget)
    private val rect: WidgetRect get() = widgetRect(widget)

    public val center: Offset get() = Offset(rect.width / 2, rect.height / 2)

    private fun gesture(at: Offset, steps: Int, update: (Int) -> Triple<Float, Float, Offset>) {
        val r = rect
        val x = r.x + at.x
        val y = r.y + at.y
        Rwindow_inject_trackpad_gesture(window, R_GESTURE_PINCH, R_GESTURE_BEGIN, x, y, 1f, 0f, 0f, 0f, 2)
        for (i in 0 until steps) {
            val (scale, rotation, pan) = update(i)
            Rwindow_inject_trackpad_gesture(window, R_GESTURE_PINCH, R_GESTURE_UPDATE, x, y, scale, rotation, pan.x, pan.y, 2)
        }
        Rwindow_inject_trackpad_gesture(window, R_GESTURE_PINCH, R_GESTURE_END, x, y, 1f, 0f, 0f, 0f, 2)
    }

    /** Pinches by [scale] in all (2 spreads the fingers to twice as far apart), in [steps]. */
    public fun pinch(scale: Float, at: Offset = center, steps: Int = 4) {
        val each = kotlin.math.exp(kotlin.math.ln(scale) / steps)
        gesture(at, steps) { Triple(each, 0f, Offset.Zero) }
    }

    /** Turns the fingers by [degrees] in all, clockwise, in [steps]. */
    public fun rotate(degrees: Float, at: Offset = center, steps: Int = 4): Unit = gesture(at, steps) { Triple(1f, degrees / steps, Offset.Zero) }

    /** Moves the fingers together by [offset] in all, in [steps]. */
    public fun pan(offset: Offset, at: Offset = center, steps: Int = 4): Unit = gesture(at, steps) { Triple(1f, 0f, offset * (1f / steps)) }

    /**
     * Two fingers scrolling by [delta] in all, in [steps] over [durationMillis] of Raven's touch
     * clock (which sets a flick's speed), with the pointer at [at]
     * (`Rwindow_inject_trackpad_scroll`): the content follows the fingers, so a negative y shows
     * what is further down. Raven sends it as a precise wheel. With [lift], the fingers then leave
     * the trackpad (`Rwindow_inject_trackpad_scroll_end`), as on a system that leaves the inertia
     * to the app (Wayland): flicked content keeps going, where the touch settings have inertia.
     */
    public fun scroll(delta: Offset, at: Offset = center, steps: Int = 4, durationMillis: Long = 100, lift: Boolean = true) {
        require(steps > 0 && durationMillis >= 0) { "scroll: at least one step, and a duration not negative" }
        val r = rect
        Rwindow_inject_mouse_move(window, r.x + at.x, r.y + at.y)
        repeat(steps) {
            // Raven's touch clock, which a flick's speed is measured on, advanced between the steps.
            if (it > 0) Rwindow_advance_touch(window, durationMillis / 1000.0 / steps)
            Rwindow_inject_trackpad_scroll(window, delta.x / steps, delta.y / steps)
        }
        if (lift) Rwindow_inject_trackpad_scroll_end(window)
    }
}

private const val FRAME_MILLIS = 16L
