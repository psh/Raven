@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.gestures

import raven.compose.ui.input.pointer.PointerType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.AwaitPointerEventScope
import raven.compose.ui.input.pointer.PointerButton
import raven.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import raven.compose.ui.input.pointer.PointerEventType
import raven.compose.ui.input.pointer.PointerInputChange
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.awaitFirstDown
import raven.compose.ui.input.pointer.claimPointer
import raven.compose.ui.input.pointer.isOutOfBounds

/** Thrown into [PressGestureScope.awaitRelease] when the press ends without a release over the widget. */
public class GestureCancellationException(message: String? = null) : CancellationException(message)

/** What `onPress` of [detectTapGestures] runs in: it can wait for the press to end. */
public interface PressGestureScope {
    /** Suspends until the press is released; throws [GestureCancellationException] if it is cancelled instead. */
    public suspend fun awaitRelease()

    /** Suspends until the press ends: true when it was released, false when it was cancelled. */
    public suspend fun tryAwaitRelease(): Boolean
}

private class PressGestureScopeImpl : PressGestureScope {
    private var ended = CompletableDeferred<Boolean>()

    fun reset() {
        ended = CompletableDeferred()
    }

    fun release() {
        ended.complete(true)
    }

    fun cancel() {
        ended.complete(false)
    }

    override suspend fun awaitRelease() {
        if (!tryAwaitRelease()) throw GestureCancellationException("The press gesture was cancelled.")
    }

    override suspend fun tryAwaitRelease(): Boolean = ended.await()
}

/**
 * Runs [block] for each gesture, as Compose's `awaitEachGesture`: once it returns, or is cancelled
 * by a gesture of its own, the pointer's buttons are waited out before the next one starts.
 */
public suspend fun PointerInputScope.awaitEachGesture(block: suspend AwaitPointerEventScope.() -> Unit) {
    val context = currentCoroutineContext()
    awaitPointerEventScope {
        while (context.isActive) {
            try {
                block()
                awaitAllPointersUp()
            } catch (e: CancellationException) {
                if (context.isActive) awaitAllPointersUp() else throw e
            }
        }
    }
}

/** Suspends until no button is held. */
public suspend fun AwaitPointerEventScope.awaitAllPointersUp() {
    while (currentEvent.changes.any { it.pressed }) awaitPointerEvent()
}

/**
 * Suspends until the primary button comes up over the widget and returns its change, or returns
 * null when the press is cancelled: consumed by another gesture, the pointer leaving the widget
 * (its release will land elsewhere), or a move outside it.
 */
public suspend fun AwaitPointerEventScope.waitForUpOrCancellation(): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes[0]
        if (event.type == PointerEventType.Release && event.button == PointerButton.Primary) return if (change.isConsumed) null else change
        if (event.type == PointerEventType.Exit || change.isConsumed || (event.type == PointerEventType.Move && change.isOutOfBounds(size))) return null
    }
}

/** Suspends until the primary button goes down with nothing having consumed it. */
internal suspend fun AwaitPointerEventScope.awaitPrimaryDown(requireUnconsumed: Boolean = true): PointerInputChange {
    while (true) {
        val down = awaitFirstDown(requireUnconsumed)
        if (currentEvent.button == PointerButton.Primary) return down
    }
}

/** Consumes every event until no button is held. */
private suspend fun AwaitPointerEventScope.consumeUntilUp() {
    do {
        val event = awaitPointerEvent()
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}

/**
 * Detects taps of the primary button, as Compose's `detectTapGestures`. [onPress] runs as the
 * button goes down, and can wait for the press to end; [onTap] is called when it comes up over
 * the widget. With [onDoubleTap], a tap waits [doubleTapTimeoutMillis][raven.compose.ui.platform.ViewConfiguration.doubleTapTimeoutMillis]
 * for a second one first, and calls [onDoubleTap] instead when it comes. With [onLongPress], a
 * press held for [longPressTimeoutMillis][raven.compose.ui.platform.ViewConfiguration.longPressTimeoutMillis]
 * calls it, claims the pointer, and isn't a tap. A press another gesture consumed, or that leaves
 * the widget, is cancelled. Positions are relative to the widget, in logical units.
 */
public suspend fun PointerInputScope.detectTapGestures(
    onDoubleTap: ((Offset) -> Unit)? = null,
    onLongPress: ((Offset) -> Unit)? = null,
    onPress: suspend PressGestureScope.(Offset) -> Unit = NoPressGesture,
    onTap: ((Offset) -> Unit)? = null,
): Unit = tapGestures(
    onPress = { onPress },
    onLongPress = { onLongPress },
    onDoubleTap = { onDoubleTap },
    onTap = { position, _ -> onTap?.invoke(position) },
)

internal val NoPressGesture: suspend PressGestureScope.(Offset) -> Unit = { }

/**
 * The tap detector, each callback read again when it is due (so a `clickable` calls the latest),
 * and [onTap] given Raven's click count of the release: 2 for the second click of a double click.
 */
internal suspend fun PointerInputScope.tapGestures(
    onPress: () -> (suspend PressGestureScope.(Offset) -> Unit),
    onLongPress: () -> ((Offset) -> Unit)?,
    onDoubleTap: () -> ((Offset) -> Unit)?,
    onTap: (Offset, clicks: Int) -> Unit,
): Unit = coroutineScope {
    val pressScope = PressGestureScopeImpl()
    awaitEachGesture {
        // A finger resting is Raven's right click (a touch long press): onLongPress takes it, no context menu opening.
        val first = awaitFirstDown()
        val longPress = onLongPress()
        if (currentEvent.button == PointerButton.Secondary && first.type == PointerType.Touch && longPress != null) {
            longPress(first.position)
            first.consume()
            consumeUntilUp()
            return@awaitEachGesture
        }
        if (currentEvent.button != PointerButton.Primary) return@awaitEachGesture
        val down = first
        down.consume()
        val clicks = currentEvent.clicks
        pressScope.reset()
        val press = onPress()
        if (press !== NoPressGesture) launch(start = CoroutineStart.UNDISPATCHED) { pressScope.press(down.position) }
        val up = awaitUpOrLongPress(down, onLongPress(), pressScope) ?: return@awaitEachGesture
        val doubleTap = onDoubleTap()
        if (doubleTap == null) {
            onTap(up.position, clicks)
            return@awaitEachGesture
        }
        val secondDown = awaitSecondDown(up)
        if (secondDown == null) {
            onTap(up.position, clicks)
            return@awaitEachGesture
        }
        secondDown.consume()
        pressScope.reset()
        if (press !== NoPressGesture) launch(start = CoroutineStart.UNDISPATCHED) { pressScope.press(secondDown.position) }
        val secondUp = awaitUpOrLongPress(secondDown, onLongPress(), pressScope)
        if (secondUp != null) doubleTap(secondUp.position) else onTap(up.position, clicks)
    }
}

/**
 * Waits for the release of the press [down] began and returns it, consumed; or returns null when
 * the press is cancelled, or held long enough to be a long press (which is called).
 */
private suspend fun AwaitPointerEventScope.awaitUpOrLongPress(
    down: PointerInputChange,
    onLongPress: ((Offset) -> Unit)?,
    pressScope: PressGestureScopeImpl,
): PointerInputChange? {
    try {
        val up = if (onLongPress == null) {
            waitForUpOrCancellation()
        } else {
            withTimeout(viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
        }
        if (up == null) {
            pressScope.cancel()
        } else {
            up.consume()
            pressScope.release()
        }
        return up
    } catch (_: PointerEventTimeoutCancellationException) {
        onLongPress!!(down.position)
        claimPointer()
        consumeUntilUp()
        pressScope.release()
        return null
    }
}

/** Waits up to the double-tap time for a second press after [firstUp]: too soon isn't one. */
private suspend fun AwaitPointerEventScope.awaitSecondDown(firstUp: PointerInputChange): PointerInputChange? =
    withTimeoutOrNull(viewConfiguration.doubleTapTimeoutMillis) {
        val earliest = firstUp.uptimeMillis + viewConfiguration.doubleTapMinTimeMillis
        var change: PointerInputChange
        do {
            change = awaitPrimaryDown()
        } while (change.uptimeMillis < earliest)
        change
    }
