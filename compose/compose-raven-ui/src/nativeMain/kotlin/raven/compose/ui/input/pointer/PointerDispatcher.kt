@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.input.pointer

import raven.cinterop.R_POINTER_ERASER
import raven.cinterop.R_POINTER_PEN
import raven.cinterop.R_POINTER_TOUCH
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.pointed
import raven.cinterop.REvent
import raven.cinterop.R_EVENT_MOUSE_DOWN
import raven.cinterop.R_EVENT_MOUSE_ENTER
import raven.cinterop.R_EVENT_MOUSE_LEAVE
import raven.cinterop.R_EVENT_MOUSE_MOVE
import raven.cinterop.R_EVENT_MOUSE_UP
import raven.cinterop.R_EVENT_MOUSE_WHEEL
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_MOD_ALT
import raven.cinterop.R_MOD_CTRL
import raven.cinterop.R_MOD_SHIFT
import raven.cinterop.R_MOD_SUPER
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_MOUSE_MIDDLE
import raven.cinterop.R_MOUSE_RIGHT
import raven.cinterop.R_MOUSE_X1
import raven.cinterop.R_MOUSE_X2
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_capture_pointer
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwindow_is_mouse_button_down
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenNode
import raven.compose.ui.geometry.Offset

/**
 * The host's pointer dispatcher. Raven calls a widget's event callback, then its ancestors' as the
 * event bubbles, each with the same `REvent`: this builds the [PointerEvent] once per Raven event,
 * so every node it reaches shares one consumed flag, and hands each node the event in its own
 * coordinates. It also knows the gestures that saw the press, for [claim].
 */
internal class PointerDispatcher(private val nowMillis: () -> Long) {
    // The Raven event being delivered: its address, type and target, and the widget that received it last.
    private var deliveryEvent: Long = 0L
    private var deliveryType = 0u
    private var deliveryTarget: Rid = R_INVALID_ID
    private var lastReceiver: Rid = R_INVALID_ID
    private var current: PointerEvent? = null

    private var lastUptime = 0L

    // The gestures that saw the pointer pressed since its first button went down.
    private val participants = LinkedHashSet<PointerInputSession>()

    /** The event [raw] in [node]'s coordinates; null for one that isn't a pointer's. */
    fun eventFor(raw: CPointer<REvent>, node: RavenNode): PointerEvent? {
        val r = raw.pointed
        if (r.type.toPointerEventType() == null) return null
        if (!continuesDelivery(raw.rawValue.toLong(), r.type, r.target, node.inputWidget)) {
            deliveryEvent = raw.rawValue.toLong()
            deliveryType = r.type
            deliveryTarget = r.target
            current = build(raw)
        }
        lastReceiver = node.inputWidget
        val event = current!!
        // (r.x, r.y) is in the window, (local_x, local_y) in the widget receiving it now.
        return event.translated(Offset(r.x - r.local_x, r.y - r.local_y))
    }

    /** Whether [widget] receiving the event at [address] is that event bubbling up to an ancestor of the widget that had it last. */
    private fun continuesDelivery(address: Long, type: UInt, target: Rid, widget: Rid): Boolean {
        if (current == null || address != deliveryEvent || type != deliveryType || target != deliveryTarget) return false
        var walk = Rwidget_get_parent(lastReceiver)
        while (walk != R_INVALID_ID) {
            if (walk == widget) return true
            walk = Rwidget_get_parent(walk)
        }
        return false
    }

    private fun build(raw: CPointer<REvent>): PointerEvent {
        val r = raw.pointed
        val type = r.type.toPointerEventType()!!
        val position = Offset(r.x, r.y)
        val held = PointerButton.entries.filterTo(LinkedHashSet()) { Rwindow_is_mouse_button_down(r.window, it.ravenButton()) == R_TRUE }
        val button = if (type == PointerEventType.Press || type == PointerEventType.Release) r.button.toPointerButton() else null
        val pressed = held.isNotEmpty()
        val previousPressed = when (type) {
            PointerEventType.Press -> (held - setOfNotNull(button)).isNotEmpty()
            PointerEventType.Release -> true
            else -> pressed
        }
        if (type == PointerEventType.Press && !previousPressed) participants.clear()
        val previousPosition = if (type == PointerEventType.Move) Offset(r.x - r.delta_x, r.y - r.delta_y) else position
        val uptime = nowMillis()
        // Raven's wheel is positive up and left, Compose's scroll delta positive down and right
        // (subtracted from 0, so an axis that didn't scroll is 0, not -0).
        val scroll = if (type == PointerEventType.Scroll) Offset(0f - r.wheel_x, 0f - r.wheel_y) else Offset.Zero
        // What Raven turned into the mouse: a finger, a pen or its eraser (Raven's change 29).
        val pointerType = when (r.pointer_type) {
            R_POINTER_TOUCH -> PointerType.Touch
            R_POINTER_PEN -> PointerType.Stylus
            R_POINTER_ERASER -> PointerType.Eraser
            else -> PointerType.Mouse
        }
        val pen = pointerType == PointerType.Stylus || pointerType == PointerType.Eraser
        val change = PointerInputChange(
            id = MOUSE, uptimeMillis = uptime, position = position, pressed = pressed,
            previousUptimeMillis = lastUptime, previousPosition = previousPosition, previousPressed = previousPressed,
            type = pointerType, scrollDelta = scroll, flag = ConsumedFlag(),
            pressure = r.pressure, penTilt = if (pen) Offset(r.tilt_x, r.tilt_y) else null, penRotation = if (pen) r.rotation else null,
        )
        lastUptime = uptime
        val modifiers = PointerKeyboardModifiers(
            isCtrlPressed = r.modifiers and R_MOD_CTRL != 0u,
            isShiftPressed = r.modifiers and R_MOD_SHIFT != 0u,
            isAltPressed = r.modifiers and R_MOD_ALT != 0u,
            isMetaPressed = r.modifiers and R_MOD_SUPER != 0u,
        )
        return PointerEvent(listOf(change), type, PointerButtons(held), modifiers, button, r.clicks, r.window, position, r.long_press != 0)
    }

    /** Records that [session] received [event], which it takes part in while the pointer is pressed. */
    fun received(session: PointerInputSession, event: PointerEvent) {
        if (event.changes.any { it.pressed || it.previousPressed }) participants += session
    }

    /**
     * [session], on [node], claims the pointer: its widget captures it, and every other gesture that
     * saw the press receives the event being delivered once more, all consumed, so it gives up.
     */
    fun claim(node: RavenNode, session: PointerInputSession) {
        Rwidget_capture_pointer(node.inputWidget)
        val event = current
        val others = participants.filter { it !== session }
        participants.retainAll { it === session }
        if (event == null) return
        val consumed = event.consumedCopy()
        others.forEach { it.offer(consumed.translated(it.windowOffset), final = true) }
    }

    /** Forgets [session], which left its node. */
    fun forget(session: PointerInputSession) {
        participants -= session
    }

    private companion object {
        val MOUSE = PointerId(0)
    }
}

private fun UInt.toPointerEventType(): PointerEventType? = when (this) {
    R_EVENT_MOUSE_DOWN -> PointerEventType.Press
    R_EVENT_MOUSE_UP -> PointerEventType.Release
    R_EVENT_MOUSE_MOVE -> PointerEventType.Move
    R_EVENT_MOUSE_ENTER -> PointerEventType.Enter
    R_EVENT_MOUSE_LEAVE -> PointerEventType.Exit
    R_EVENT_MOUSE_WHEEL -> PointerEventType.Scroll
    else -> null
}

private fun UInt.toPointerButton(): PointerButton? = when (this) {
    R_MOUSE_LEFT -> PointerButton.Primary
    R_MOUSE_RIGHT -> PointerButton.Secondary
    R_MOUSE_MIDDLE -> PointerButton.Tertiary
    R_MOUSE_X1 -> PointerButton.Back
    R_MOUSE_X2 -> PointerButton.Forward
    else -> null
}

private fun PointerButton.ravenButton(): UInt = when (this) {
    PointerButton.Primary -> R_MOUSE_LEFT
    PointerButton.Secondary -> R_MOUSE_RIGHT
    PointerButton.Tertiary -> R_MOUSE_MIDDLE
    PointerButton.Back -> R_MOUSE_X1
    PointerButton.Forward -> R_MOUSE_X2
}
