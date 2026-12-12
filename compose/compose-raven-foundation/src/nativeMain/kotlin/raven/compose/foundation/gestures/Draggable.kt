@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.gestures

import raven.compose.foundation.interaction.DragInteraction
import raven.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.SuspendingPointerInputElement
import raven.compose.ui.input.pointer.currentElement

/** How urgent a change of a state is, as Compose's `MutatePriority`: one of a lower priority can't interrupt one running. */
public enum class MutatePriority { Default, UserInput, PreventUserInput }

/** What a [DraggableState.drag] block drags with. */
public interface DragScope {
    /** Moves by [pixels], in logical units, along the drag's orientation. */
    public fun dragBy(pixels: Float)
}

/** The state of a [draggable], as Compose's `DraggableState`: where its deltas go. */
public interface DraggableState {
    /** Hands [delta] on at once, outside any [drag]. */
    public fun dispatchRawDelta(delta: Float)

    /**
     * Runs [block], which drags with [DragScope.dragBy]. It cancels a drag running at the same or a
     * lower [dragPriority], and is refused (cancelled) while one of a higher priority runs. The user
     * drags at [MutatePriority.UserInput].
     */
    public suspend fun drag(dragPriority: MutatePriority = MutatePriority.Default, block: suspend DragScope.() -> Unit)
}

/** A [DraggableState] that hands every delta to [onDelta]. */
public fun DraggableState(onDelta: (Float) -> Unit): DraggableState = DefaultDraggableState(onDelta)

/** A [DraggableState] remembered across recompositions, calling the latest [onDelta]. */
@Composable
public fun rememberDraggableState(onDelta: (Float) -> Unit): DraggableState {
    val latest by rememberUpdatedState(onDelta)
    return remember { DraggableState { latest(it) } }
}

private class DefaultDraggableState(private val onDelta: (Float) -> Unit) : DraggableState {
    private val scope = object : DragScope {
        override fun dragBy(pixels: Float) = onDelta(pixels)
    }
    private val mutex = Mutex()
    private var running: Pair<MutatePriority, Job>? = null

    override fun dispatchRawDelta(delta: Float) = onDelta(delta)

    override suspend fun drag(dragPriority: MutatePriority, block: suspend DragScope.() -> Unit) {
        val job = checkNotNull(currentCoroutineContext()[Job]) { "drag needs a Job" }
        running?.let { (priority, other) ->
            if (dragPriority < priority) throw CancellationException("a drag of a higher priority is running")
            other.cancel()
        }
        running = dragPriority to job
        try {
            mutex.withLock { scope.block() }
        } finally {
            if (running?.second === job) running = null
        }
    }
}

/**
 * Drags along [orientation] with the primary button, as Compose's `draggable`: past the touch slop
 * the drag claims the pointer, and each move's amount (in logical units, negated with
 * [reverseDirection]) goes to [state] in a drag at [MutatePriority.UserInput]. [onDragStarted] runs
 * as it starts, with where the press was, and [onDragStopped] as it ends, with a velocity of 0:
 * compose-raven tracks none. A drag is emitted into [interactionSource] as a [DragInteraction]. While
 * [enabled] is false it does nothing.
 */
public fun Modifier.draggable(
    state: DraggableState,
    orientation: Orientation,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onDragStarted: suspend CoroutineScope.(startedPosition: Offset) -> Unit = { },
    onDragStopped: suspend CoroutineScope.(velocity: Float) -> Unit = { },
    reverseDirection: Boolean = false,
): Modifier = this then DraggableElement(state, orientation, enabled, onDragStarted, onDragStopped, reverseDirection, interactionSource)

private class DraggableElement(
    val state: DraggableState,
    val orientation: Orientation,
    val enabled: Boolean,
    val onDragStarted: suspend CoroutineScope.(Offset) -> Unit,
    val onDragStopped: suspend CoroutineScope.(Float) -> Unit,
    val reverseDirection: Boolean,
    val interactionSource: MutableInteractionSource? = null,
) : SuspendingPointerInputElement() {
    override val keys: List<Any?> = listOf(state, orientation, enabled, reverseDirection, interactionSource)
    override val block: suspend PointerInputScope.() -> Unit = { if (enabled) drags() }
}

/** The drags of the [DraggableElement] in the chain now: its callbacks read when they are due. */
private suspend fun PointerInputScope.drags(): Unit = coroutineScope {
    var deltas: Channel<Float>? = null
    // the drag under way, as the interaction source was told of it
    var start: DragInteraction.Start? = null
    fun element() = currentElement as DraggableElement
    fun stop() {
        deltas?.close()
        deltas = null
        start?.let { element().interactionSource?.tryEmit(DragInteraction.Stop(it)) }
        start = null
        val stopped = element().onDragStopped
        launch(start = CoroutineStart.UNDISPATCHED) { stopped(0f) }
    }
    dragGestures(
        orientation = element().orientation,
        onDragStart = { position ->
            val channel = Channel<Float>(Channel.UNLIMITED)
            deltas = channel
            element().interactionSource?.let { source -> start = DragInteraction.Start().also(source::tryEmit) }
            val started = element().onDragStarted
            launch(start = CoroutineStart.UNDISPATCHED) { started(position) }
            launch(start = CoroutineStart.UNDISPATCHED) {
                element().state.drag(MutatePriority.UserInput) { for (delta in channel) dragBy(delta) }
            }
        },
        onDragEnd = { stop() },
        onDragCancel = { stop() },
        onDrag = { _, amount ->
            val element = element()
            val delta = if (element.orientation == Orientation.Horizontal) amount.x else amount.y
            deltas?.trySend(if (element.reverseDirection) -delta else delta)
        },
    )
}
