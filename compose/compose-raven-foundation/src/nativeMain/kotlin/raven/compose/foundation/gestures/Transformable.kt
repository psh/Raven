@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.gestures

import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.pointed
import kotlinx.cinterop.staticCFunction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import raven.cinterop.RGestureEvent
import raven.cinterop.R_FALSE
import raven.cinterop.R_GESTURE_BEGIN
import raven.cinterop.R_GESTURE_END
import raven.cinterop.R_GESTURE_PINCH
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_LIST_VIEW
import raven.cinterop.R_WIDGET_MAP_VIEW
import raven.cinterop.R_WIDGET_NODE_GRAPH
import raven.cinterop.R_WIDGET_PDF_VIEW
import raven.cinterop.R_WIDGET_PLOT
import raven.cinterop.R_WIDGET_SCROLL_BOX
import raven.cinterop.R_WIDGET_TABLE
import raven.cinterop.R_WIDGET_TEXT_EDITOR
import raven.cinterop.R_WIDGET_TILE_VIEW
import raven.cinterop.R_WIDGET_TIMELINE
import raven.cinterop.R_WIDGET_TREE_VIEW
import raven.cinterop.R_WIDGET_VECTOR_MAP
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_parent
import raven.cinterop.Rwidget_get_type
import raven.cinterop.Rwidget_set_gesture_callback
import raven.compose.animation.core.Animatable
import raven.compose.animation.core.AnimationSpec
import raven.compose.animation.core.spring
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.WidgetAttachedElement
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerEvent
import raven.compose.ui.input.pointer.PointerEventListenerElement
import raven.compose.ui.input.pointer.PointerEventType
import kotlin.math.abs
import kotlin.math.pow

/** What a [TransformableState.transform] block changes the transformation with. */
public interface TransformScope {
    /** Zooms by [zoomChange] (a factor), pans by [panChange] (logical units) and rotates by [rotationChange] (degrees, clockwise). */
    public fun transformBy(zoomChange: Float = 1f, panChange: Offset = Offset.Zero, rotationChange: Float = 0f)
}

/** The state of a [transformable], as Compose's `TransformableState`: where its changes go. */
public interface TransformableState {
    /**
     * Runs [block], which transforms with [TransformScope.transformBy]. It cancels a transformation
     * running at the same or a lower [transformPriority], and is refused while a higher one runs.
     * The user's gestures transform at [MutatePriority.UserInput].
     */
    public suspend fun transform(transformPriority: MutatePriority = MutatePriority.Default, block: suspend TransformScope.() -> Unit)

    /** Whether a gesture or a [transform] block is transforming now. */
    public val isTransformInProgress: Boolean
}

/** A [TransformableState] handing every change to [onTransformation]. */
public fun TransformableState(onTransformation: (zoomChange: Float, panChange: Offset, rotationChange: Float) -> Unit): TransformableState =
    DefaultTransformableState(onTransformation)

/** A [TransformableState] remembered across recompositions, calling the latest [onTransformation]. */
@Composable
public fun rememberTransformableState(onTransformation: (zoomChange: Float, panChange: Offset, rotationChange: Float) -> Unit): TransformableState {
    val latest by rememberUpdatedState(onTransformation)
    return remember { TransformableState { zoom, pan, rotation -> latest(zoom, pan, rotation) } }
}

/** Zooms by [zoomFactor] at once. */
public suspend fun TransformableState.zoomBy(zoomFactor: Float): Unit = transform { transformBy(zoomChange = zoomFactor) }

/** Pans by [offset] at once. */
public suspend fun TransformableState.panBy(offset: Offset): Unit = transform { transformBy(panChange = offset) }

/** Rotates by [degrees] at once. */
public suspend fun TransformableState.rotateBy(degrees: Float): Unit = transform { transformBy(rotationChange = degrees) }

/** Zooms by [zoomFactor] along [animationSpec]. */
public suspend fun TransformableState.animateZoomBy(zoomFactor: Float, animationSpec: AnimationSpec<Float> = spring()) {
    require(zoomFactor > 0f) { "a zoom factor is above 0, not $zoomFactor" }
    animateChange(1f, zoomFactor, animationSpec) { previous, now -> transformBy(zoomChange = now / previous) }
}

/** Pans by [offset] along [animationSpec]. */
public suspend fun TransformableState.animatePanBy(offset: Offset, animationSpec: AnimationSpec<Float> = spring()): Unit =
    animateChange(0f, 1f, animationSpec) { previous, now -> transformBy(panChange = offset * (now - previous)) }

/** Rotates by [degrees] along [animationSpec]. */
public suspend fun TransformableState.animateRotateBy(degrees: Float, animationSpec: AnimationSpec<Float> = spring()): Unit =
    animateChange(0f, degrees, animationSpec) { previous, now -> transformBy(rotationChange = now - previous) }

/** Animates a value from [from] to [to] inside a [TransformableState.transform], handing each frame's step to [step]. */
private suspend fun TransformableState.animateChange(from: Float, to: Float, spec: AnimationSpec<Float>, step: TransformScope.(previous: Float, now: Float) -> Unit) {
    transform {
        coroutineScope {
            val animatable = Animatable(from)
            val running = launch { animatable.animateTo(to, spec) }
            var previous = from
            while (true) {
                withFrameNanos { }
                val now = animatable.value
                if (now != previous) step(previous, now)
                previous = now
                if (!running.isActive) break
            }
        }
    }
}

/** Stops the transformation running, unless it is of a higher [terminationPriority]. */
public suspend fun TransformableState.stopTransformation(terminationPriority: MutatePriority = MutatePriority.Default): Unit =
    transform(terminationPriority) { }

private class DefaultTransformableState(
    private val onTransformation: (zoomChange: Float, panChange: Offset, rotationChange: Float) -> Unit,
) : TransformableState {
    private val scope = object : TransformScope {
        override fun transformBy(zoomChange: Float, panChange: Offset, rotationChange: Float) = onTransformation(zoomChange, panChange, rotationChange)
    }
    private val mutex = Mutex()
    private var running: Pair<MutatePriority, Job>? = null
    private var blocks by mutableStateOf(0)
    var gesturing by mutableStateOf(false)

    override val isTransformInProgress: Boolean get() = gesturing || blocks > 0

    /** A change of the user's gesture: it stops a transformation of a lower priority running. */
    fun gesture(zoomChange: Float, panChange: Offset, rotationChange: Float) {
        running?.let { (priority, job) -> if (priority <= MutatePriority.UserInput) job.cancel() }
        onTransformation(zoomChange, panChange, rotationChange)
    }

    override suspend fun transform(transformPriority: MutatePriority, block: suspend TransformScope.() -> Unit) {
        val job = checkNotNull(currentCoroutineContext()[Job]) { "transform needs a Job" }
        running?.let { (priority, other) ->
            if (transformPriority < priority) throw CancellationException("a transformation of a higher priority is running")
            other.cancel()
        }
        running = transformPriority to job
        blocks++
        try {
            mutex.withLock { scope.block() }
        } finally {
            blocks--
            if (running?.second === job) running = null
        }
    }
}

/**
 * Zooms, pans and rotates with two fingers, as Compose's `transformable`: Raven's gesture (a touch
 * pinch, or a trackpad's pinch and turn) and Ctrl with the wheel zoom [state]. With
 * [lockRotationOnZoomPan], a gesture that zooms or pans first doesn't rotate. A gesture that begins
 * over a Raven widget inside that zooms or scrolls by itself (a map, a node graph, a timeline, a
 * plot, a PDF, the lists, a scroll box, a text editor) is left to it.
 */
public fun Modifier.transformable(state: TransformableState, lockRotationOnZoomPan: Boolean = false, enabled: Boolean = true): Modifier =
    this then TransformableGestureElement(state, lockRotationOnZoomPan, enabled) then TransformableWheelElement(state, enabled)

/** Ctrl with the wheel: a zoom, doubling for about eleven lines. */
private data class TransformableWheelElement(val state: TransformableState, val enabled: Boolean) : PointerEventListenerElement {
    override fun onPointerEvent(event: PointerEvent) {
        if (!enabled || event.type != PointerEventType.Scroll || !event.keyboardModifiers.isCtrlPressed) return
        val change = event.changes.firstOrNull() ?: return
        if (change.isConsumed) return
        // Compose Desktop's 2^(delta / 545) of pixels, Raven's line being 48 units; up zooms in.
        val zoom = 2f.pow(-change.scrollDelta.y * LINE_UNITS / 545f)
        (state as? DefaultTransformableState)?.gesture(zoom, Offset.Zero, 0f) ?: return
        change.consume()
    }
}

/** Raven's gesture on the widget: taken at its beginning unless a widget inside handles it itself. */
private data class TransformableGestureElement(val state: TransformableState, val lockRotationOnZoomPan: Boolean, val enabled: Boolean) : WidgetAttachedElement {
    override fun attach(widget: Rid) {
        val handler = GestureHandler(widget, this)
        handlers.put(widget, handler)?.dispose()
        Rwidget_set_gesture_callback(widget, onGesture, handler.ref.asCPointer())
    }

    override fun detach(widget: Rid) {
        Rwidget_set_gesture_callback(widget, null, null)
        handlers.remove(widget)?.dispose()
    }
}

private val handlers = HashMap<Rid, GestureHandler>()

private class GestureHandler(val widget: Rid, val element: TransformableGestureElement) {
    val ref = StableRef.create(this)
    private var taken = false
    // Under lockRotationOnZoomPan: whether the gesture zoomed or panned first (then it doesn't rotate), or rotated first.
    private var locked: Boolean? = null

    fun dispose() = ref.dispose()

    fun onGesture(event: RGestureEvent): Boolean {
        val state = element.state as? DefaultTransformableState ?: return false
        if (event.phase == R_GESTURE_BEGIN) {
            taken = element.enabled && event.kind == R_GESTURE_PINCH && !handledInside(event.target)
            locked = null
            if (taken) state.gesturing = true
            return taken
        }
        if (!taken) return false
        if (event.phase == R_GESTURE_END) {
            taken = false
            state.gesturing = false
            return true
        }
        var rotation = event.rotation_delta
        val zoom = event.scale_delta
        val pan = Offset(event.pan_x, event.pan_y)
        if (element.lockRotationOnZoomPan) {
            if (locked == null && (abs(zoom - 1f) > 0.01f || pan != Offset.Zero)) locked = true
            if (locked == null && abs(rotation) > 1f) locked = false
            if (locked != false) rotation = 0f
        }
        state.gesture(zoom, pan, rotation)
        return true
    }

    /** Whether [target], or a widget between it and this one, zooms or scrolls by itself. */
    private fun handledInside(target: Rid): Boolean {
        var walk = target
        while (walk != R_INVALID_ID && walk != widget) {
            if (Rwidget_get_type(walk) in SelfTransforming) return true
            walk = Rwidget_get_parent(walk)
        }
        return false
    }
}

/** The Raven widgets that zoom or scroll under two fingers by themselves. */
private val SelfTransforming = setOf(
    R_WIDGET_MAP_VIEW, R_WIDGET_VECTOR_MAP, R_WIDGET_NODE_GRAPH, R_WIDGET_TIMELINE, R_WIDGET_PLOT, R_WIDGET_PDF_VIEW,
    R_WIDGET_LIST_VIEW, R_WIDGET_TREE_VIEW, R_WIDGET_TILE_VIEW, R_WIDGET_TABLE, R_WIDGET_SCROLL_BOX, R_WIDGET_TEXT_EDITOR,
)

private const val LINE_UNITS = 48f

private val onGesture = staticCFunction { _: Rid, event: CPointer<RGestureEvent>?, userData: COpaquePointer? ->
    val handler = userData?.asStableRef<GestureHandler>()?.get()
    if (handler != null && event != null && handler.onGesture(event.pointed)) R_TRUE else R_FALSE
}
