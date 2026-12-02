@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.gestures

import raven.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import raven.compose.ui.input.pointer.PointerType
import raven.compose.ui.input.pointer.widget
import raven.cinterop.R_TOUCH_LONG_PRESS_DRAG
import raven.cinterop.Rwidget_set_touch_long_press
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.AwaitPointerEventScope
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.PointerInputChange
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.claimPointer
import kotlin.math.abs
import kotlin.math.sqrt

/** Which way something scrolls or is dragged. */
public enum class Orientation { Vertical, Horizontal }

/**
 * Detects drags of the primary button, as Compose's `detectDragGestures`: once the pointer has
 * moved past the touch slop, the drag claims the pointer, so the widget keeps it wherever it goes
 * and the other gestures that saw the press give up; [onDragStart] is called where it started,
 * [onDrag] with each move's change and amount (the first one past the slop with what is beyond
 * it), then [onDragEnd] on the release, or [onDragCancel] if another gesture took the pointer.
 */
public suspend fun PointerInputScope.detectDragGestures(
    onDragStart: (Offset) -> Unit = { },
    onDragEnd: () -> Unit = { },
    onDragCancel: () -> Unit = { },
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
): Unit = dragGestures(null, onDragStart, onDragEnd, onDragCancel, onDrag)

/** As [detectDragGestures], left and right only: [onHorizontalDrag] gets the horizontal amount. */
public suspend fun PointerInputScope.detectHorizontalDragGestures(
    onDragStart: (Offset) -> Unit = { },
    onDragEnd: () -> Unit = { },
    onDragCancel: () -> Unit = { },
    onHorizontalDrag: (change: PointerInputChange, dragAmount: Float) -> Unit,
): Unit = dragGestures(Orientation.Horizontal, onDragStart, onDragEnd, onDragCancel) { change, amount -> onHorizontalDrag(change, amount.x) }

/** As [detectDragGestures], up and down only: [onVerticalDrag] gets the vertical amount. */
public suspend fun PointerInputScope.detectVerticalDragGestures(
    onDragStart: (Offset) -> Unit = { },
    onDragEnd: () -> Unit = { },
    onDragCancel: () -> Unit = { },
    onVerticalDrag: (change: PointerInputChange, dragAmount: Float) -> Unit,
): Unit = dragGestures(Orientation.Vertical, onDragStart, onDragEnd, onDragCancel) { change, amount -> onVerticalDrag(change, amount.y) }

/** The drag detector along [orientation], or both ways when it is null. */
internal suspend fun PointerInputScope.dragGestures(
    orientation: Orientation?,
    onDragStart: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    awaitEachGesture {
        // A press another gesture (a child's tap) consumed can still become this drag.
        val down = awaitPrimaryDown(requireUnconsumed = false)
        var overSlop = Offset.Zero
        val start = awaitTouchSlop(down, orientation) { change, over ->
            change.consume()
            overSlop = over
        } ?: return@awaitEachGesture
        claimPointer()
        onDragStart(down.position)
        onDrag(start, overSlop)
        if (dragUntilUp(start.position, orientation, onDrag)) onDragEnd() else onDragCancel()
    }
}

/**
 * Waits for the pointer to move past the touch slop from [down] along [orientation], and calls
 * [onSlopReached] with that move and the part of it beyond the slop; returns the move, or null
 * when the press ends first, is taken by another gesture, or the pointer leaves the widget.
 */
internal suspend fun AwaitPointerEventScope.awaitTouchSlop(
    down: PointerInputChange,
    orientation: Orientation?,
    onSlopReached: (PointerInputChange, Offset) -> Unit,
): PointerInputChange? {
    val slop = viewConfiguration.touchSlop
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes[0]
        if (event.type == PointerEventType.Release || !change.pressed) return null
        if (change.isConsumed) return null
        // Raven's Exit has where the pointer went: a fast drag out of a small widget is still a drag
        // when it went past the slop, and claiming the pointer then keeps its moves coming here.
        val total = change.position - down.position
        val beyond = when (orientation) {
            Orientation.Horizontal -> if (abs(total.x) > slop) Offset(total.x - slop * sign(total.x), 0f) else null
            Orientation.Vertical -> if (abs(total.y) > slop) Offset(0f, total.y - slop * sign(total.y)) else null
            null -> {
                val distance = sqrt(total.x * total.x + total.y * total.y)
                if (distance > slop) total - total * (slop / distance) else null
            }
        } ?: if (event.type == PointerEventType.Exit) return null else continue
        onSlopReached(change, beyond)
        if (change.isConsumed) return change
    }
}

/**
 * Detects a drag that starts with a long press, as Compose's `detectDragGesturesAfterLongPress`: with a
 * mouse, the primary button held still for the long-press time (leaving the widget or another gesture
 * consuming the press cancels it); with a finger, Raven's long press, its widget set to
 * `R_TOUCH_LONG_PRESS_DRAG`, so a swipe still scrolls and a tap still clicks. The drag then claims the
 * pointer and hands each move to [onDrag], until the button comes up ([onDragEnd]) or another
 * gesture takes it ([onDragCancel]).
 */
public suspend fun PointerInputScope.detectDragGesturesAfterLongPress(
    onDragStart: (Offset) -> Unit = { },
    onDragEnd: () -> Unit = { },
    onDragCancel: () -> Unit = { },
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
) {
    Rwidget_set_touch_long_press(widget, R_TOUCH_LONG_PRESS_DRAG)
    awaitEachGesture {
        val down = awaitPrimaryDown()
        val held = when {
            currentEvent.longPress -> true
            // A finger's press that isn't its long press: a tap, or a drag Raven made of a swipe.
            down.type == PointerType.Touch -> false
            else -> try {
                withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                false
            } catch (_: PointerEventTimeoutCancellationException) {
                true
            }
        }
        if (!held) return@awaitEachGesture
        claimPointer()
        onDragStart(down.position)
        if (dragUntilUp(down.position, null, onDrag)) onDragEnd() else onDragCancel()
    }
}

/**
 * Hands each move of the claimed pointer to [onDrag], consumed, until the primary button comes up
 * (true) or another gesture takes the pointer (false).
 */
private suspend fun AwaitPointerEventScope.dragUntilUp(
    from: Offset,
    orientation: Orientation?,
    onDrag: (change: PointerInputChange, dragAmount: Offset) -> Unit,
): Boolean {
    // Each step from the last position seen: a drag that started on Raven's Exit then gets the same
    // move again as the claimed widget's, which must not count twice.
    var last = from
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes[0]
        if (event.type == PointerEventType.Release && event.button == PointerButton.Primary) {
            change.consume()
            return true
        }
        if (change.isConsumed) return false
        if (event.type != PointerEventType.Move) continue
        val amount = (change.position - last).along(orientation)
        last = change.position
        if (amount != Offset.Zero) {
            onDrag(change, amount)
            change.consume()
        }
        if (!change.pressed) return true
    }
}

private fun Offset.along(orientation: Orientation?): Offset = when (orientation) {
    Orientation.Horizontal -> Offset(x, 0f)
    Orientation.Vertical -> Offset(0f, y)
    null -> this
}

private fun sign(value: Float): Float = if (value < 0f) -1f else 1f
