@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.input.pointer

import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import raven.cinterop.RTouchMode
import raven.cinterop.RTouchSettings
import raven.cinterop.R_FALSE
import raven.cinterop.R_TOUCH_MODE_AUTO
import raven.cinterop.R_TOUCH_MODE_MOUSE
import raven.cinterop.R_TOUCH_MODE_NONE
import raven.cinterop.R_TOUCH_MODE_SCROLL
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Ris_ui_thread
import raven.cinterop.Rtouch_get_default_settings
import raven.cinterop.Rtouch_set_settings
import raven.cinterop.Rwidget_set_pen_mouse
import raven.cinterop.Rwidget_set_touch_gestures
import raven.cinterop.Rwidget_set_touch_mode
import raven.cinterop.Rwindow_set_touch_settings
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.WidgetAttachedElement
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.dp

/** What a finger does on a widget and what it contains ([Modifier.touchBehavior]). */
public enum class TouchMode(internal val raven: RTouchMode) {
    /** As the widget's parent says; at the top, a finger scrolls what scrolls under it and is a mouse elsewhere. */
    Auto(R_TOUCH_MODE_AUTO),

    /** A finger moving always scrolls what contains the widget, even over a control that drags. */
    Scroll(R_TOUCH_MODE_SCROLL),

    /** A finger is a mouse: pressing presses at once, moving drags, nothing scrolls. */
    Mouse(R_TOUCH_MODE_MOUSE),

    /** Fingers are ignored, except by a `pointerInput` that reads touches: a surface for the pen. */
    None(R_TOUCH_MODE_NONE),
}

/** What a [Modifier.touchBehavior] sets on its widget, and puts back to Raven's defaults when it leaves the chain. */
private data class TouchBehaviorElement(val mode: TouchMode, val gestures: Boolean, val penAsMouse: Boolean) : WidgetAttachedElement {
    override fun attach(widget: Rid) = set(widget, mode, gestures, penAsMouse)

    override fun detach(widget: Rid) = set(widget, TouchMode.Auto, gestures = true, penAsMouse = true)

    private fun set(widget: Rid, mode: TouchMode, gestures: Boolean, penAsMouse: Boolean) {
        Rwidget_set_touch_mode(widget, mode.raven)
        Rwidget_set_touch_gestures(widget, if (gestures) R_TRUE else R_FALSE)
        Rwidget_set_pen_mouse(widget, if (penAsMouse) R_TRUE else R_FALSE)
    }
}

/**
 * How fingers, two-finger gestures and the pen act on the widget and what it contains: [mode] is
 * what a finger does; without [twoFingerGestures], two fingers on the screen or a trackpad neither
 * zoom nor pan it; without [penAsMouse], the pen doesn't act as a mouse there, and only a
 * `pointerInput` sees it (a drawing surface). The defaults are Raven's.
 */
public fun Modifier.touchBehavior(
    mode: TouchMode = TouchMode.Auto,
    twoFingerGestures: Boolean = true,
    penAsMouse: Boolean = true,
): Modifier = this then TouchBehaviorElement(mode, twoFingerGestures, penAsMouse)

/**
 * How Raven treats fingers, pens and the trackpad, for the app ([setTouchSettings]) or a window
 * (`Window(touchSettings)`). The defaults are Raven's.
 *
 * - [mouseEmulation]: one finger drives the widgets as the mouse does: a tap clicks, a drag drags.
 * - [slop]: how far a finger moves before a press becomes a drag or a scroll.
 * - [longPressSeconds]: how long a finger rests before the press is a right click; 0 turns it off.
 * - [inertia]: flicked content keeps going and slows down, by [deceleration] (units a second, a second).
 * - [gestures]: two fingers pinch to zoom and pan.
 * - [penAsMouse]: the pen drives the widgets as the mouse does, its barrel button the right one.
 * - [pressureCurve]: the pen's pressure is raised to this power: below 1 softer, above 1 harder;
 *   [pressureThreshold] is what the tip needs to press.
 * - [palmRejection]: fingers are ignored while a pen is near the screen, and half a second after.
 * - [trackpadGestures]: a trackpad's pinch and rotation zoom what zooms.
 * - [swipeNavigation]: three or more fingers swiped [swipeDistance] across a trackpad go back or forward.
 * - [minTouchSize]: the smallest height of what a finger presses (buttons, fields, rows, the box of
 *   a check box); null is the system's (48 on Android, 44 on iOS, none elsewhere), 0 none.
 */
public data class TouchSettings(
    val mouseEmulation: Boolean = true,
    val slop: Dp = 8.dp,
    val longPressSeconds: Float = 0.5f,
    val inertia: Boolean = true,
    val deceleration: Float = 2400f,
    val gestures: Boolean = true,
    val penAsMouse: Boolean = true,
    val pressureCurve: Float = 1f,
    val pressureThreshold: Float = 0f,
    val palmRejection: Boolean = true,
    val trackpadGestures: Boolean = true,
    val swipeNavigation: Boolean = true,
    val swipeDistance: Dp = 120.dp,
    val minTouchSize: Dp? = null,
) {
    init {
        require(slop.value >= 0f && longPressSeconds >= 0f && deceleration > 0f && swipeDistance.value > 0f) {
            "TouchSettings: distances and times are not negative, and the deceleration and swipe distance are above 0"
        }
        require(pressureCurve > 0f && pressureThreshold in 0f..1f) { "TouchSettings: a pressure curve above 0, a threshold from 0 to 1" }
        require(minTouchSize == null || minTouchSize.value >= 0f) { "TouchSettings: minTouchSize is not negative" }
    }

    /** Fills Raven's settings: the system's defaults first, for [minTouchSize] null. */
    internal fun fill(settings: RTouchSettings) {
        Rtouch_get_default_settings(settings.ptr)
        settings.mouse_emulation = mouseEmulation.toRaven()
        settings.slop = slop.value
        settings.long_press = longPressSeconds
        settings.inertia = inertia.toRaven()
        settings.deceleration = deceleration
        settings.gestures = gestures.toRaven()
        settings.pen_mouse_emulation = penAsMouse.toRaven()
        settings.pressure_curve = pressureCurve
        settings.pressure_threshold = pressureThreshold
        settings.palm_rejection = palmRejection.toRaven()
        settings.trackpad_gestures = trackpadGestures.toRaven()
        settings.swipe_navigation = swipeNavigation.toRaven()
        settings.swipe_distance = swipeDistance.value
        if (minTouchSize != null) settings.min_touch_size = minTouchSize.value
    }

    private fun Boolean.toRaven() = if (this) R_TRUE else R_FALSE
}

/**
 * The app's touch settings, for every window without its own (`Window(touchSettings)`); null puts
 * back Raven's defaults. Raven's own setting, for the whole app: call it on Raven's UI thread, from
 * a handler or an effect.
 */
public fun setTouchSettings(settings: TouchSettings?) {
    check(Ris_ui_thread() == R_TRUE) { "setTouchSettings is valid only on Raven's UI thread" }
    if (settings == null) {
        Rtouch_set_settings(null)
        return
    }
    memScoped {
        val raven = alloc<RTouchSettings>()
        settings.fill(raven)
        Rtouch_set_settings(raven.ptr)
    }
}

/** Gives [window] its own [settings], or makes it follow the app's again (null). */
internal fun setWindowTouchSettings(window: Rid, settings: TouchSettings?) {
    if (settings == null) {
        Rwindow_set_touch_settings(window, null)
        return
    }
    memScoped {
        val raven = alloc<RTouchSettings>()
        settings.fill(raven)
        Rwindow_set_touch_settings(window, raven.ptr)
    }
}
