@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.input.pointer

import raven.cinterop.RCursor
import raven.cinterop.R_CURSOR_ARROW
import raven.cinterop.R_CURSOR_CROSSHAIR
import raven.cinterop.R_CURSOR_HAND
import raven.cinterop.R_CURSOR_IBEAM
import raven.cinterop.R_CURSOR_MOVE
import raven.cinterop.R_CURSOR_NONE
import raven.cinterop.R_CURSOR_NOT_ALLOWED
import raven.cinterop.R_CURSOR_RESIZE_H
import raven.cinterop.R_CURSOR_RESIZE_NESW
import raven.cinterop.R_CURSOR_RESIZE_NWSE
import raven.cinterop.R_CURSOR_RESIZE_V
import raven.cinterop.Rid
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.unit.IntSize

/** What the pointer did. */
public enum class PointerEventType {
    /** A button went down. */
    Press,

    /** A button came up. */
    Release,

    /** The pointer moved, pressed or hovering. */
    Move,

    /** The pointer came over the widget. */
    Enter,

    /** The pointer left the widget. */
    Exit,

    /** The wheel turned, or the fingers scrolled on a trackpad. */
    Scroll,
}

/** A mouse button: [Back] and [Forward] are the side buttons. */
public enum class PointerButton { Primary, Secondary, Tertiary, Back, Forward }

/** The mouse buttons held during a pointer event, as Compose Desktop's `PointerButtons`. */
public class PointerButtons internal constructor(private val held: Set<PointerButton>) {
    public val isPrimaryPressed: Boolean get() = PointerButton.Primary in held
    public val isSecondaryPressed: Boolean get() = PointerButton.Secondary in held
    public val isTertiaryPressed: Boolean get() = PointerButton.Tertiary in held
    public val isBackPressed: Boolean get() = PointerButton.Back in held
    public val isForwardPressed: Boolean get() = PointerButton.Forward in held

    /** Whether [button] is held. */
    public fun isPressed(button: PointerButton): Boolean = button in held

    public val areAnyPressed: Boolean get() = held.isNotEmpty()

    override fun equals(other: Any?): Boolean = other is PointerButtons && other.held == held
    override fun hashCode(): Int = held.hashCode()
    override fun toString(): String = "PointerButtons($held)"
}

/** The modifier keys held during a pointer event. [isMetaPressed] is the Super key: Cmd on macOS. */
public data class PointerKeyboardModifiers(
    val isCtrlPressed: Boolean = false,
    val isShiftPressed: Boolean = false,
    val isAltPressed: Boolean = false,
    val isMetaPressed: Boolean = false,
)

/** Which pointer a change is of. The mouse is the only one until touch and pen. */
public data class PointerId(val value: Long)

/** What kind of device a pointer is. */
public enum class PointerType { Unknown, Mouse, Touch, Stylus, Eraser }

// The consumed flag one Raven event's changes share, from the widget it was sent to up through its
// ancestors' nodes.
internal class ConsumedFlag(var consumed: Boolean = false)

/**
 * One pointer in a [PointerEvent], as Compose's `PointerInputChange`. [position] and
 * [previousPosition] are in logical units (dp), relative to the widget the handler is on; hovering
 * is a move with [pressed] false. [scrollDelta] is a Scroll's, in lines, positive down and right.
 * [type] is what moved the pointer (a finger or a pen, which Raven turns into the mouse, too), and
 * [pressure] how hard it presses: 0 to 1 for a pen or a finger, 1 for a mouse. compose-raven adds a
 * pen's [penTilt] and [penRotation], in degrees.
 *
 * Every handler sees the event, consumed or not: a handler that acts on it calls [consume], and
 * the others then leave it alone.
 */
public class PointerInputChange internal constructor(
    public val id: PointerId,
    public val uptimeMillis: Long,
    public val position: Offset,
    public val pressed: Boolean,
    public val previousUptimeMillis: Long,
    public val previousPosition: Offset,
    public val previousPressed: Boolean,
    public val type: PointerType,
    public val scrollDelta: Offset,
    private val flag: ConsumedFlag,
    public val pressure: Float = 1f,
    /** A pen's tilt, in degrees along x and y, -90 to 90; null for anything but a pen. */
    public val penTilt: Offset? = null,
    /** A pen's rotation about its axis, in degrees; null for anything but a pen. */
    public val penRotation: Float? = null,
) {
    /** Whether a handler consumed it. */
    public val isConsumed: Boolean get() = flag.consumed

    /** Marks it used, so the handlers after this one, here and in the ancestors, leave it alone. */
    public fun consume() {
        flag.consumed = true
    }

    /** The same change, with its positions moved by [by]: as a widget [by] further right and down sees it. */
    internal fun translated(by: Offset): PointerInputChange = PointerInputChange(
        id, uptimeMillis, position - by, pressed, previousUptimeMillis, previousPosition - by, previousPressed, type, scrollDelta, flag,
        pressure, penTilt, penRotation,
    )

    override fun toString(): String =
        "PointerInputChange(id=${id.value}, position=$position, pressed=$pressed, previousPressed=$previousPressed, isConsumed=$isConsumed)"
}

/** How far the pointer moved since the change before, consumed or not. */
public fun PointerInputChange.positionChangeIgnoreConsumed(): Offset = position - previousPosition

/** How far the pointer moved since the change before; nothing once consumed. */
public fun PointerInputChange.positionChange(): Offset = if (isConsumed) Offset.Zero else positionChangeIgnoreConsumed()

/** Whether the pointer moved and nothing consumed it. */
public fun PointerInputChange.positionChanged(): Boolean = positionChange() != Offset.Zero

/** Whether the pointer moved, consumed or not. */
public fun PointerInputChange.positionChangedIgnoreConsumed(): Boolean = positionChangeIgnoreConsumed() != Offset.Zero

/** Whether this is the pointer going down, consumed or not. */
public fun PointerInputChange.changedToDownIgnoreConsumed(): Boolean = !previousPressed && pressed

/** Whether this is the pointer going down, and nothing consumed it. */
public fun PointerInputChange.changedToDown(): Boolean = !isConsumed && changedToDownIgnoreConsumed()

/** Whether this is the pointer coming up, consumed or not. */
public fun PointerInputChange.changedToUpIgnoreConsumed(): Boolean = previousPressed && !pressed

/** Whether this is the pointer coming up, and nothing consumed it. */
public fun PointerInputChange.changedToUp(): Boolean = !isConsumed && changedToUpIgnoreConsumed()

/** Whether the change lies outside a widget of [size]. */
public fun PointerInputChange.isOutOfBounds(size: IntSize): Boolean =
    position.x < 0f || position.y < 0f || position.x > size.width || position.y > size.height

/**
 * What the pointer did, as Compose's `PointerEvent`: its [changes] (one, the mouse, until touch and
 * pen), its [type], the [buttons] held, the [keyboardModifiers], and Compose Desktop's [button]: the
 * button that went down or up, null for other events.
 */
public class PointerEvent internal constructor(
    public val changes: List<PointerInputChange>,
    public val type: PointerEventType,
    public val buttons: PointerButtons,
    public val keyboardModifiers: PointerKeyboardModifiers,
    public val button: PointerButton?,
    /** Raven's click count of a press or a release: 2 for the second click of a double click. */
    @property:InternalComposeRavenApi public val clicks: Int,
    /** The window the event is in, and the position in it, in logical units. */
    @property:InternalComposeRavenApi public val window: Rid,
    @property:InternalComposeRavenApi public val windowPosition: Offset,
    /** A press that is a finger's long press, under Raven's `R_TOUCH_LONG_PRESS_DRAG`. */
    @property:InternalComposeRavenApi public val longPress: Boolean = false,
) {
    /** The same event, its positions moved by [by]. */
    internal fun translated(by: Offset): PointerEvent =
        PointerEvent(changes.map { it.translated(by) }, type, buttons, keyboardModifiers, button, clicks, window, windowPosition, longPress)

    /** The same event, every change consumed: what a gesture the pointer was claimed from sees last. */
    internal fun consumedCopy(): PointerEvent {
        val flag = ConsumedFlag(consumed = true)
        val changes = changes.map {
            PointerInputChange(
                it.id, it.uptimeMillis, it.position, it.pressed, it.previousUptimeMillis, it.previousPosition, it.previousPressed, it.type,
                it.scrollDelta, flag, it.pressure, it.penTilt, it.penRotation,
            )
        }
        return PointerEvent(changes, type, buttons, keyboardModifiers, button, clicks, window, windowPosition, longPress)
    }

    override fun toString(): String = "PointerEvent($type, ${changes.firstOrNull()?.position}, $button)"
}

/** A handler of one [type] of pointer event. */
internal class OnPointerEventElement(val type: PointerEventType, val onEvent: (PointerEvent) -> Unit) : PointerEventListenerElement {
    override fun onPointerEvent(event: PointerEvent) {
        if (event.type == type) onEvent(event)
    }
}

/**
 * Calls [onEvent] with each pointer event of [eventType] over the widget, as Compose Desktop's
 * `onPointerEvent`. Press, Release, Move and Scroll bubble up from the widget under the pointer
 * through the nodes that handle the pointer; Enter and Exit come to each widget the pointer comes
 * over or leaves. Every handler sees the event: [onEvent] calls `consume()` on its changes to tell
 * the others it acted on it.
 */
public fun Modifier.onPointerEvent(eventType: PointerEventType, onEvent: (PointerEvent) -> Unit): Modifier =
    this then OnPointerEventElement(eventType, onEvent)

/** The pointer shown over a widget: one of Raven's cursors. */
public enum class PointerIcon(internal val cursor: RCursor) {
    /** The arrow. */
    Default(R_CURSOR_ARROW),

    /** The text beam. */
    Text(R_CURSOR_IBEAM),

    /** The pointing hand of a link. */
    Hand(R_CURSOR_HAND),
    Crosshair(R_CURSOR_CROSSHAIR),
    ResizeHorizontal(R_CURSOR_RESIZE_H),
    ResizeVertical(R_CURSOR_RESIZE_V),

    /** Resizing from the top-left or bottom-right corner. */
    ResizeNwse(R_CURSOR_RESIZE_NWSE),

    /** Resizing from the top-right or bottom-left corner. */
    ResizeNesw(R_CURSOR_RESIZE_NESW),
    Move(R_CURSOR_MOVE),
    NotAllowed(R_CURSOR_NOT_ALLOWED),

    /** No pointer at all, on Windows; the arrow elsewhere. */
    None(R_CURSOR_NONE),
}

/** The pointer icon of a widget. The last one in the chain wins. */
internal data class PointerHoverIconElement(val icon: PointerIcon) : Modifier.Element

/**
 * Shows [icon] while the pointer is over the widget, or over a descendant without an icon of its
 * own (a text field shows its text beam). Without it, the widget shows its parent's. Raven has no
 * getter for a widget's own cursor, so dropping it from a chain leaves a widget that had one of its
 * own (a text field's beam) with its parent's.
 */
public fun Modifier.pointerHoverIcon(icon: PointerIcon): Modifier = this then PointerHoverIconElement(icon)
