@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.input.pointer

import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.RavenNode
import raven.compose.ui.platform.ViewConfiguration
import raven.compose.ui.unit.IntSize
import kotlin.coroutines.Continuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.RestrictsSuspension
import kotlin.coroutines.createCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// Compose's coroutine pointer input (section 7, Gestures), over Raven's one event callback per widget.

/**
 * What a `pointerInput` block runs in, as Compose's `PointerInputScope`: the widget's [size] in
 * logical units, the [viewConfiguration], and [awaitPointerEventScope] to read events.
 */
public interface PointerInputScope {
    /** The widget's size, in logical units (dp). */
    public val size: IntSize

    /** The timings and distances the gestures go by. */
    public val viewConfiguration: ViewConfiguration

    /**
     * Runs [block], which awaits the widget's pointer events one by one. Each event is handed to it
     * inside Raven's event callback, so what it consumes reaches Raven. It returns what [block] returns.
     */
    public suspend fun <R> awaitPointerEventScope(block: suspend AwaitPointerEventScope.() -> R): R
}

/**
 * Where a gesture awaits pointer events, as Compose's `AwaitPointerEventScope`. It is restricted:
 * it can only await events, and time out with [withTimeout] and [withTimeoutOrNull]. There is no
 * `PointerEventPass`: Raven only bubbles events, which is Compose's Main pass.
 */
@RestrictsSuspension
public interface AwaitPointerEventScope {
    /** The widget's size, in logical units (dp). */
    public val size: IntSize

    /** The last event the widget received. */
    public val currentEvent: PointerEvent

    /** The timings and distances the gestures go by. */
    public val viewConfiguration: ViewConfiguration

    /** Suspends until the next pointer event over the widget, or for the widget while it holds the pointer. */
    public suspend fun awaitPointerEvent(): PointerEvent

    /**
     * Runs [block], and gives up on it after [timeMillis], returning null: an `awaitPointerEvent`
     * still waiting then throws [PointerEventTimeoutCancellationException], which this catches.
     * Time follows compose-raven's frame clock, so a test's `mainClock` drives it.
     */
    public suspend fun <T> withTimeoutOrNull(timeMillis: Long, block: suspend AwaitPointerEventScope.() -> T): T?

    /** As [withTimeoutOrNull], but throws [PointerEventTimeoutCancellationException] when the time is up. */
    public suspend fun <T> withTimeout(timeMillis: Long, block: suspend AwaitPointerEventScope.() -> T): T
}

/** Thrown into a gesture's `awaitPointerEvent` when its [AwaitPointerEventScope.withTimeout] runs out. */
public class PointerEventTimeoutCancellationException(time: Long) : CancellationException("Timed out waiting for $time ms")

/**
 * Suspends until a button goes down over the widget and returns its change: one that nothing
 * consumed, unless [requireUnconsumed] is false.
 */
public suspend fun AwaitPointerEventScope.awaitFirstDown(requireUnconsumed: Boolean = true): PointerInputChange {
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.all { if (requireUnconsumed) it.changedToDown() else it.changedToDownIgnoreConsumed() }) return event.changes[0]
    }
}

/**
 * Claims the pointer for the gesture, once it is sure (a drag past the slop, a long press that
 * fired): from now until the last button comes up, the widget alone receives the pointer's events,
 * wherever the pointer goes (`Rwidget_capture_pointer`), and every other gesture that saw the press
 * is handed one last event with everything consumed, so it gives up.
 */
@InternalComposeRavenApi
public fun AwaitPointerEventScope.claimPointer() {
    (this as PointerInputSession.Handler<*>).claimPointer()
}

/** The Modifier element a pointer handler is: either kind is called innermost (last in the chain) first. */
@InternalComposeRavenApi
public interface PointerHandlerElement : Modifier.Element

/** A pointer handler called with each event, as `onPointerEvent` is. */
@InternalComposeRavenApi
public interface PointerEventListenerElement : PointerHandlerElement {
    public fun onPointerEvent(event: PointerEvent)
}

/**
 * A pointer handler that runs a coroutine, as `pointerInput` does. The node keeps its coroutine
 * while an element of the same class with equal [keys] stands in its place in the chain, and
 * restarts it otherwise. The running coroutine keeps the [block] it started with; [PointerInputScope.currentElement]
 * is the element in the chain now.
 */
@InternalComposeRavenApi
public abstract class SuspendingPointerInputElement : PointerHandlerElement {
    public abstract val keys: List<Any?>
    public abstract val block: suspend PointerInputScope.() -> Unit
}

/** The element in the chain now for the coroutine running in this scope: the latest values of the handler that started it. */
@InternalComposeRavenApi
public val PointerInputScope.currentElement: SuspendingPointerInputElement get() = (this as PointerInputSession).element

/** The Raven widget the coroutine running in this scope handles the pointer of: the node's input widget. */
@InternalComposeRavenApi
public val PointerInputScope.widget: raven.cinterop.Rid get() = (this as PointerInputSession).node.inputWidget

private class PointerInputElement(override val keys: List<Any?>, override val block: suspend PointerInputScope.() -> Unit) : SuspendingPointerInputElement()

/**
 * Runs [block] in the widget's [PointerInputScope] to handle its pointer events, as Compose's
 * `pointerInput`: it starts with the widget (Compose's with the first event), runs on the UI thread, starts again when [key1]
 * changes, and is cancelled when the widget leaves the composition. A [block] that reads values
 * that change should take them as keys.
 */
public fun Modifier.pointerInput(key1: Any?, block: suspend PointerInputScope.() -> Unit): Modifier =
    this then PointerInputElement(listOf(key1), block)

/** As `pointerInput(key1)`, restarted when either key changes. */
public fun Modifier.pointerInput(key1: Any?, key2: Any?, block: suspend PointerInputScope.() -> Unit): Modifier =
    this then PointerInputElement(listOf(key1, key2), block)

/** As `pointerInput(key1)`, restarted when any of [keys] changes. */
public fun Modifier.pointerInput(vararg keys: Any?, block: suspend PointerInputScope.() -> Unit): Modifier =
    this then PointerInputElement(keys.toList(), block)

/**
 * The coroutine of one [SuspendingPointerInputElement] on a node. Its awaiting handlers are resumed
 * directly, inside Raven's callback: their coroutines have no dispatcher of their own, as in
 * Compose, so what they consume is known before the callback returns.
 */
internal class PointerInputSession(internal val node: RavenNode, var element: SuspendingPointerInputElement) : PointerInputScope {
    private val host = checkNotNull(node.host) { "pointerInput needs a node made through the binding layer" }
    private var job: Job? = null
    private val handlers = ArrayList<Handler<*>>()
    private var lastEvent: PointerEvent? = null

    /** What to add to a window position to have it in this node's widget, as of the last event it received. */
    var windowOffset: raven.compose.ui.geometry.Offset = raven.compose.ui.geometry.Offset.Zero
        private set

    override val size: IntSize get() = node.widgetSize(node.inputWidget)
    override val viewConfiguration: ViewConfiguration get() = ViewConfiguration.Default

    /**
     * Starts the coroutine now, with the node, rather than on the first event as Compose does: a block
     * then sets up its widget before any input (a long-press drag sets Raven's touch long press, which
     * a finger resting sends no event before).
     */
    fun start() {
        if (job == null) job = host.pointerScope.launch(start = CoroutineStart.UNDISPATCHED) { element.block(this@PointerInputSession) }
    }

    /** Hands [event] to the waiting handlers, starting the coroutine on the first event unless [final]. */
    fun offer(event: PointerEvent, final: Boolean = false) {
        lastEvent = event
        windowOffset = event.windowPosition - (event.changes.firstOrNull()?.position ?: event.windowPosition)
        if (job == null) {
            if (final) return
            job = host.pointerScope.launch(start = CoroutineStart.UNDISPATCHED) { element.block(this@PointerInputSession) }
        }
        // A handler can end, or start another, while it is resumed.
        for (handler in handlers.toList()) handler.offer(event)
    }

    fun cancel() {
        job?.cancel()
        job = null
        handlers.toList().forEach { it.cancel(CancellationException("the pointer handler left the chain")) }
        handlers.clear()
    }

    override suspend fun <R> awaitPointerEventScope(block: suspend AwaitPointerEventScope.() -> R): R =
        suspendCancellableCoroutine { continuation ->
            val handler = Handler(continuation)
            handlers += handler
            block.createCoroutine(handler, handler).resume(Unit)
            continuation.invokeOnCancellation { handler.cancel(it) }
        }

    /** One `awaitPointerEventScope` block: a restricted coroutine, resumed in place by [offer]. */
    inner class Handler<R>(private val completion: CancellableContinuation<R>) : AwaitPointerEventScope, Continuation<R> {
        private var awaiter: CancellableContinuation<PointerEvent>? = null

        override val context: CoroutineContext = EmptyCoroutineContext
        override val size: IntSize get() = this@PointerInputSession.size
        override val viewConfiguration: ViewConfiguration get() = this@PointerInputSession.viewConfiguration
        override val currentEvent: PointerEvent get() = checkNotNull(lastEvent) { "no pointer event yet" }

        fun offer(event: PointerEvent) {
            val waiting = awaiter ?: return
            awaiter = null
            waiting.resume(event)
        }

        fun cancel(cause: Throwable?) {
            val waiting = awaiter ?: return
            awaiter = null
            waiting.cancel(cause)
        }

        fun claimPointer() {
            host.pointer.claim(node, this@PointerInputSession)
        }

        override fun resumeWith(result: Result<R>) {
            handlers -= this
            completion.resumeWith(result)
        }

        override suspend fun awaitPointerEvent(): PointerEvent = suspendCancellableCoroutine { awaiter = it }

        override suspend fun <T> withTimeoutOrNull(timeMillis: Long, block: suspend AwaitPointerEventScope.() -> T): T? = try {
            withTimeout(timeMillis, block)
        } catch (_: PointerEventTimeoutCancellationException) {
            null
        }

        override suspend fun <T> withTimeout(timeMillis: Long, block: suspend AwaitPointerEventScope.() -> T): T {
            val deadline = host.nowMillis() + timeMillis
            val timer = host.pointerScope.launch {
                host.awaitTime(deadline)
                val waiting = awaiter ?: return@launch
                awaiter = null
                waiting.resumeWithException(PointerEventTimeoutCancellationException(timeMillis))
            }
            try {
                return block()
            } finally {
                timer.cancel()
            }
        }
    }
}
