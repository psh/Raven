@file:OptIn(ExperimentalAtomicApi::class)

package raven.compose.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import raven.compose.ui.unit.LayoutDirection
import raven.cinterop.R_DIRECTION_RTL
import raven.cinterop.Rget_layout_direction
import raven.cinterop.Rlocale_set_changed_callback
import raven.compose.ui.platform.AccessibilityFollower
import raven.compose.ui.platform.systemAccessibilityCalls
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.ObserverHandle
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.CPointerVar
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.alloc
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.value
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import androidx.compose.runtime.withFrameNanos
import raven.compose.ui.input.pointer.PointerDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.posix.getenv
import raven.cinterop.RInitDesc
import raven.cinterop.R_BACKEND_NULL
import raven.cinterop.R_BACKEND_VULKAN
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rwidget_is_valid
import raven.cinterop.Rdraw_frame
import raven.cinterop.Rerror_get_last
import raven.cinterop.Rget_time
import raven.cinterop.Rinit
import raven.cinterop.Rinit_ex
import raven.cinterop.Rquit
import raven.cinterop.Rset_animation_time_step
import raven.cinterop.Rset_frame_callback
import raven.cinterop.Rshutdown
import raven.cinterop.Rwait_frame
import raven.cinterop.Rxml_check_files
import raven.cinterop.Rxml_set_live_reload
import raven.cinterop.Rxml_set_reload_callback
import raven.compose.animation.core.RavenAnimation
import raven.compose.ui.res.defaultResourceRoot
import raven.compose.ui.res.registerEmbeddedResources
import raven.compose.ui.theme.HostTheme
import raven.compose.ui.theme.LocalRavenColors
import raven.native.toRavenString
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.coroutines.resume

/**
 * One run of Raven with Compose on top: [start] initialises Raven and composes the application,
 * [frame] or [waitFrame] produce frames, and [close] shuts everything down in order. `application`
 * drives it with `while (waitFrame())`, and the test harness with frames of its own.
 *
 * The application composition emits no nodes. Each [Window] in it has its own composition, root
 * and Applier, under the one [Recomposer].
 *
 * With [liveReload], Raven reloads the theme files it loaded when they change on disk, unless the
 * `RAVEN_LIVE_RELOAD` environment variable is set, which Raven reads instead. Relative resource
 * paths resolve against [resourceRoot], by default `resources/` beside the executable.
 *
 * [headless] starts Raven with no window system, on the null backend, which draws nothing. With
 * [headlessVulkan] too, it draws on Vulkan, so a window can be captured (`Rwindow_save_preview`),
 * and [start] fails where there is no usable Vulkan driver. [uiScale] is Raven's UI scale from the
 * start (`RInitDesc.ui_scale`); 0 leaves it to Raven.
 *
 * Every function but [reportError] must be called on the thread that called [start], which becomes
 * Raven's UI thread.
 */
@InternalComposeRavenApi
public class RavenHost(
    private val headless: Boolean = false,
    private val headlessVulkan: Boolean = false,
    private val uiScale: Float = 0f,
    private val followSystemAccessibility: Boolean = true,
    private val animationTimeStep: Double = 0.0,
    private val liveReload: Boolean = false,
    resourceRoot: String? = null,
) {
    private enum class State { New, Started, Closed }

    private var state = State.New
    private val firstError = AtomicReference<Throwable?>(null)

    internal val dispatcher: RavenDispatcher = RavenDispatcher(::reportError)
    private val clock = BroadcastFrameClock { dispatcher.wakeUp() }
    private val job = Job()
    private val scope = CoroutineScope(
        dispatcher + clock + job + CoroutineExceptionHandler { _, t -> reportError(t) },
    )
    private val recomposer = Recomposer(scope.coroutineContext)

    /**
     * Where `pointerInput` coroutines run: the host's dispatcher and frame clock, under a supervisor,
     * so a gesture that fails reports its error without cancelling the composition.
     */
    internal val pointerScope: CoroutineScope = CoroutineScope(scope.coroutineContext + SupervisorJob(job))

    /** Builds each pointer event once, as it bubbles through the nodes. */
    internal val pointer: PointerDispatcher = PointerDispatcher(::nowMillis)

    /**
     * The time a pointer event happens at, in milliseconds: the frame clock's under a fixed
     * animation time step (a test's `mainClock`), Raven's clock otherwise.
     */
    internal fun nowMillis(): Long =
        if (animationTimeStep > 0.0) frameTimeNanos / 1_000_000 else (Rget_time() * 1000).toLong()

    /** Suspends until the frame clock reaches [deadlineMillis], a [nowMillis] time. */
    internal suspend fun awaitTime(deadlineMillis: Long) {
        while (nowMillis() < deadlineMillis) withFrameNanos { }
    }
    private val applyPending = AtomicInt(0)
    private var writeObserver: ObserverHandle? = null
    private var composition: Composition? = null
    private var selfRef: StableRef<RavenHost>? = null

    /** The first throwable reported by a coroutine, a callback or composition, if any. */
    public val error: Throwable? get() = firstError.load()

    /** The epoch this host's Raven handles belong to. */
    public var epoch: Int = HostEpoch.current
        private set

    /** Where relative resource paths resolve: `painterResource`, fonts. */
    public val resourceRoot: String = resourceRoot ?: defaultResourceRoot()

    /** Caches of Raven handles, cleared when the host closes. */
    internal val caches: HostCaches = HostCaches()

    /** The app theme, as `RavenTheme` set it and Raven has it. */
    internal val theme: HostTheme = HostTheme()

    /** Advances each time a window's composition has applied a batch of changes. */
    internal var applyGeneration: Long = 0L
        private set

    // Controlled values the user changed, waiting for the app's response to be composed.
    private val markedInputs = LinkedHashSet<ComposedValue<*>>()

    /** The nodes whose widgets a [WidgetFollower] follows once a frame. */
    internal val followedNodes: MutableSet<RavenNode> = LinkedHashSet()

    /** Nodes with `onSizeChanged` or `onGloballyPositioned`: read once a frame, after Raven's layout. */
    internal val positionedNodes: MutableSet<RavenNode> = LinkedHashSet()

    /** Nodes whose semantics follow their descendants (merged, cleared, live regions): read once a frame. */
    internal val semanticNodes: MutableSet<RavenNode> = LinkedHashSet()

    /** The followers of the scroll layers (`verticalScroll`), by their scroll box: read once a frame, as a node's. */
    internal val followedLayers: MutableMap<raven.cinterop.Rid, WidgetFollower> = LinkedHashMap()

    /** The nodes with a `graphicsLayer`, whose block is run once a frame. */
    internal val layerNodes: MutableSet<RavenNode> = LinkedHashSet()

    /** The widgets whose shape has a corner that is a percentage of their size, given again as it changes. */
    internal val sizedCorners: MutableMap<raven.cinterop.Rid, raven.compose.ui.graphics.SizedCorners> = LinkedHashMap()

    /** The shapes each canvas drew through SVG, kept between its paints, freed when its widget goes. */
    internal val svgShapes: MutableMap<raven.cinterop.Rid, raven.compose.ui.graphics.drawscope.SvgShapeCache> = LinkedHashMap()

    /** How many shapes drawn through SVG are kept, over every canvas: for tests. */
    @InternalComposeRavenApi
    public val svgShapeCount: Int get() = svgShapes.values.sumOf { it.size }

    /** The accessibility settings, which it follows from Raven and, unless told not to, from the system. */
    internal val accessibility: AccessibilityFollower = AccessibilityFollower(
        followSystemAccessibility && (!headless || systemAccessibilityCalls.followsWhenHeadless),
    )

    // Whether one of the windows was the active one at the last frame; none is before the first.
    private var appWasActive = true

    /** The windows open now, in the order they opened. */
    internal val windows: MutableList<RavenWindow> = mutableListOf()

    /** The root node of each open window, for test finders. */
    public val windowRoots: List<RavenNode> get() = windows.map { it.root }

    /** The dialogs open now, in the order they opened. */
    internal val dialogs: MutableList<RavenDialog> = mutableListOf()

    /** The root node of each open dialog and `Popup`, for test finders and the UI tools. */
    public val dialogRoots: List<RavenNode> get() = dialogs.map { it.root } + popups.map { it.root }

    /** The root node of each `Popup` composed now, in the order they were composed: the last of [dialogRoots]. */
    public val popupRoots: List<RavenNode> get() = popups.map { it.root }

    /** The `Popup`s composed now, whose roots [dialogRoots] includes for the finders. */
    internal val popups: MutableList<RavenPopup> = mutableListOf()

    /** The root node of each open window's island, for test finders. */
    public val islandRoots: List<RavenNode> get() = windows.mapNotNull { it.islandRoot }

    /** Starts Raven on the calling thread and composes [content]. */
    public fun start(content: @Composable () -> Unit) {
        check(state == State.New) { "a RavenHost starts once" }
        initRaven()
        state = State.Started
        epoch = HostEpoch.current
        if (animationTimeStep > 0.0) Rset_animation_time_step(animationTimeStep)
        accessibility.start()
        SystemThemeState.start()
        RavenAnimation.followRaven()
        RavenUiScale.start()
        if (getenv("RAVEN_LIVE_RELOAD") == null) Rxml_set_live_reload(if (liveReload) R_TRUE else R_FALSE)
        running = this
        registerEmbeddedResources()
        theme.refresh()

        selfRef = StableRef.create(this).also {
            Rset_frame_callback(onFrame, it.asCPointer())
            Rxml_set_reload_callback(onReload, it.asCPointer())
            Rlocale_set_changed_callback(onLocaleChanged, it.asCPointer())
        }
        // Raven forgets the strings when it shuts down: those Res registered are loaded again.
        raven.compose.ui.res.StringTables.loadAll()
        RavenLocale.refresh()
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
        writeObserver = Snapshot.registerGlobalWriteObserver {
            // One apply per burst of writes, from any thread: the posted task wakes Raven's loop.
            if (applyPending.compareAndSet(0, 1)) {
                dispatcher.dispatch(scope.coroutineContext, Runnable {
                    applyPending.store(0)
                    Snapshot.sendApplyNotifications()
                })
            }
        }
        // Kept before composing, so close() disposes what a failed first composition created.
        val composition = Composition(ApplicationApplier(), recomposer).also { composition = it }
        composition.setContent {
            CompositionLocalProvider(LocalRavenHost provides this, LocalRavenColors provides theme.colors, content = content)
        }
    }

    /**
     * Looks at the files Raven loaded now, even with live reload off, and reloads those that
     * changed: how a test reloads a theme file. Returns how many changed.
     */
    public fun checkFiles(): Int = Rxml_check_files()

    /** Draws one frame without waiting. False once Raven was asked to quit. */
    public fun frame(): Boolean = Rdraw_frame() == R_TRUE

    /** Waits for something to do, then draws one frame. False once Raven was asked to quit. */
    public fun waitFrame(): Boolean = Rwait_frame(-1.0) == R_TRUE

    /**
     * Whether nothing is left to do but wait: no dispatched task, no snapshot apply, no
     * recomposition pending and no scroll box gliding (whose state follows it). Frame awaiters
     * (animations, `withFrameNanos` loops) don't count.
     */
    public fun isIdle(): Boolean =
        markedInputs.isEmpty() && !hasPendingRecomposition() && followedNodes.none { it.follower?.isSettling(it.widget) == true } &&
            followedLayers.none { (box, follower) -> follower.isSettling(box) } && positionedNodes.none { it.positionPending() }

    /**
     * Suspends until a frame ends with the host [idle][isIdle] and returns true, or returns false
     * once [maxFrames] frames have ended without. For a live app's tools, which can't draw frames
     * the way the test harness does: frames are drawn by the app's loop, woken while anything
     * waits. Each frame is judged as the next one starts, once it has been laid out and painted and
     * what arrived since (input, posted tasks, timers) is pending, and only frames that started
     * after the call count. UI thread only.
     */
    public suspend fun awaitIdle(maxFrames: Int = 120): Boolean {
        require(maxFrames > 0) { "awaitIdle waits for at least one frame, not $maxFrames" }
        return suspendCancellableCoroutine { continuation ->
            // Called inside a frame callback, the next frame's start ends this one; else the frame
            // to come has to end first.
            idleWaiters += IdleWaiter(continuation, maxFrames, firstCheck = framesStarted + if (inFrame) 1 else 2)
            dispatcher.wakeUp()
        }
    }

    private class IdleWaiter(val continuation: CancellableContinuation<Boolean>, var framesLeft: Int, val firstCheck: Long)

    // Those suspended in awaitIdle, in the order they started waiting.
    private val idleWaiters = ArrayList<IdleWaiter>()
    private var framesStarted = 0L
    private var inFrame = false

    /** As a frame starts: resumes those waiting for idle, and wakes the loop for the rest. */
    private fun resumeIdleWaiters() {
        if (idleWaiters.isEmpty()) return
        val idle = isIdle()
        val iterator = idleWaiters.iterator()
        while (iterator.hasNext()) {
            val waiter = iterator.next()
            // (a cancelled waiter is only dropped, here, so cancelling from any thread is safe)
            if (!waiter.continuation.isActive) {
                iterator.remove()
            } else if (framesStarted >= waiter.firstCheck && (idle || --waiter.framesLeft <= 0)) {
                iterator.remove()
                waiter.continuation.resume(idle)
            }
        }
        if (idleWaiters.isNotEmpty()) dispatcher.wakeUp()
    }

    private fun hasPendingRecomposition(): Boolean {
        if (dispatcher.hasQueuedTasks || applyPending.load() != 0) return true
        // Paused, the frame clock hides its awaiters from hasPendingWork.
        recomposer.pauseCompositionFrameClock()
        val pending = recomposer.hasPendingWork
        recomposer.resumeCompositionFrameClock()
        return pending || dispatcher.hasQueuedTasks
    }

    /**
     * Records [t] if it is the first error, and asks Raven to quit. Thread-safe. The host still
     * shuts down normally, and the caller rethrows [error] after [close].
     */
    public fun reportError(t: Throwable) {
        firstError.compareAndSet(null, t)
        Rquit(1)
    }

    internal fun onChangesApplied() {
        applyGeneration++
    }

    /** Marks a user change to [input], to check once the app's response has been composed. */
    internal fun markUserChange(input: ComposedValue<*>) {
        input.markedAt = applyGeneration
        markedInputs += input
    }

    /**
     * Shows the composed value again in each marked input whose user change the app has answered:
     * a batch was applied since the mark, or nothing is left to recompose, so the app ignored it.
     * Running animations never hold the check back, since frame awaiters aren't pending work.
     */
    private fun checkMarkedInputs() {
        if (markedInputs.isEmpty()) return
        val answered = !hasPendingRecomposition()
        val iterator = markedInputs.iterator()
        while (iterator.hasNext()) {
            val input = iterator.next()
            if (answered || applyGeneration > input.markedAt) {
                iterator.remove()
                input.showComposed()
            }
        }
    }

    /**
     * Disposes the compositions (each window's before the window itself), stops the Recomposer,
     * clears the caches and advances the epoch, then shuts Raven down.
     */
    public fun close() {
        if (state != State.Started) {
            if (state == State.New) dispatcher.release()
            state = State.Closed
            return
        }
        state = State.Closed
        // (their coroutines can't resume once the dispatcher closes)
        idleWaiters.clear()
        try {
            composition?.dispose()
        } catch (t: Throwable) {
            reportError(t)
        }
        recomposer.cancel()
        scope.cancel()
        // Cancelled coroutines finish on the dispatcher: the Recomposer unregisters its observers.
        dispatcher.drain()
        writeObserver?.dispose()
        markedInputs.clear()
        followedNodes.clear()
        followedLayers.clear()
        semanticNodes.clear()
        positionedNodes.clear()
        layerNodes.clear()
        sizedCorners.clear()
        svgShapes.clear()
        caches.clear()
        HostEpoch.advance()
        dispatcher.close()
        Rset_frame_callback(null, null)
        Rxml_set_reload_callback(null, null)
        Rlocale_set_changed_callback(null, null)
        SystemThemeState.stop()
        running = null
        Rshutdown()
        dispatcher.release()
        selfRef?.dispose()
    }

    private fun initRaven() {
        val ok = if (headless) {
            memScoped {
                val desc = alloc<RInitDesc>().apply {
                    backend = if (headlessVulkan) R_BACKEND_VULKAN else R_BACKEND_NULL
                    app_name = null
                    worker_threads = -1
                    disable_render_thread = R_FALSE
                    disable_vsync = R_FALSE
                    enable_validation = R_FALSE
                    headless = R_TRUE
                    ui_scale = uiScale
                }
                Rinit_ex(desc.ptr)
            }
        } else {
            Rinit(R_BACKEND_VULKAN)
        }
        if (ok != R_TRUE) {
            val detail = memScoped {
                val text = alloc<CPointerVar<ByteVar>>()
                Rerror_get_last(text.ptr, null)
                text.value.toRavenString()
            }
            error("Raven failed to start: $detail")
        }
    }

    internal fun sendFrame() {
        framesStarted++
        inFrame = true
        try {
            // Before anything is drained: what arrived since the last frame still counts as pending.
            resumeIdleWaiters()
            // Raven reports no moves and no changes of placement: each window reads them here.
            windows.forEach { it.followRaven() }
            // Nor the app's activation. Just activated, the user may be back from the system's
            // settings: they are read again, before what follows them is read below.
            val active = windows.any { it.isActive }
            if (active && !appWasActive) accessibility.onAppActivated()
            appWasActive = active
            // Nor a change of its animation settings, which follow the system's reduced motion.
            RavenAnimation.followRaven()
            // Nor the accessibility settings, nor the UI scale, which a preview changes for a while.
            accessibility.frame()
            RavenUiScale.followRaven()
            // Nor a text editor's cursor: each follower reads what it follows here, before recomposing.
            followedNodes.forEach { node -> node.follower?.follow(node.widget) }
            followedLayers.toList().forEach { (box, follower) -> follower.follow(box) }
            // What was dispatched since the frame's tasks ran, a timer's state write say, joins this frame.
            dispatcher.drain()
            // Recomposes and applies, inside the frame callback, so layout and paint follow.
            clock.sendFrame(nextFrameTimeNanos())
            // What needs the new widgets laid out settles before Raven lays out and paints.
            followedNodes.toList().forEach { node -> node.follower?.settle(node.widget) }
            followedLayers.toList().forEach { (box, follower) -> follower.settle(box) }
            semanticNodes.toList().forEach { it.refreshSemantics() }
            // Where the last frame laid each node out that asks, told to the callbacks just composed
            // (so a density they read is this frame's); what they change shows next frame.
            positionedNodes.toList().forEach { it.reportPosition() }
            // The frame awaiters it resumed (animations, withFrameNanos loops) take their step now,
            // instead of leaving work queued after every frame.
            dispatcher.drain()
            // The graphics layers read the values of this frame, without recomposing.
            layerNodes.toList().forEach { it.applyDrawing() }
            // A corner that is a percentage follows the size the last layout gave.
            sizedCorners.entries.removeAll { !it.value.apply() }
            // A canvas gone takes its shapes with it.
            svgShapes.entries.removeAll { (widget, shapes) -> (Rwidget_is_valid(widget) != R_TRUE).also { if (it) shapes.close() } }
            checkMarkedInputs()
        } catch (t: Throwable) {
            reportError(t)
        } finally {
            inFrame = false
        }
    }

    /**
     * While true, the frame clock gives each frame the time of the one before, so compose-raven's
     * animations hold still while frames still recompose: a test's `mainClock.autoAdvance = false`.
     * Raven's own animations go on.
     */
    public var holdsFrameTime: Boolean = false

    // The frame clock's time with a fixed animation time step: it advances by the step each frame,
    // as Raven's animations do, so compose-raven's animations are as deterministic as Raven's.
    private var frameTimeNanos = 0L

    private fun nextFrameTimeNanos(): Long {
        if (holdsFrameTime && frameTimeNanos != 0L) return frameTimeNanos
        frameTimeNanos = if (animationTimeStep <= 0.0) (Rget_time() * 1e9).toLong() else frameTimeNanos + (animationTimeStep * 1e9).toLong()
        return frameTimeNanos
    }

    /** The windows' direction, as Raven has it: from the language under `Auto`, or the app's. */
    internal var layoutDirection: LayoutDirection by mutableStateOf(LayoutDirection.Ltr)
        private set

    /** Reads the windows' direction again: the language or `RavenLocale.layoutDirection` changed. */
    internal fun refreshLayoutDirection() {
        val now = if (Rget_layout_direction() == R_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr
        if (now != layoutDirection) layoutDirection = now
    }

    /** Raven reloaded a file: a theme file can have been renamed, or the app theme's colours changed. */
    internal fun onReload() {
        try {
            theme.refresh()
        } catch (t: Throwable) {
            reportError(t)
        }
    }

    internal companion object {
        /** The host Raven runs under now, if any, for what is valid only while it runs. */
        var running: RavenHost? = null
            private set
    }
}

/**
 * Raven's handles carry only an 8-bit generation and `Rinit` resets every pool, so a handle from
 * an earlier Raven can name a different, valid object. The epoch advances each time a host shuts
 * down, and every handle kept outside a node keeps the epoch it was made in.
 */
internal object HostEpoch {
    private val epoch = AtomicInt(0)

    val current: Int get() = epoch.load()

    fun advance() {
        epoch.incrementAndFetch()
    }

    /** Throws if a handle made in [handleEpoch] belongs to a Raven that has shut down. */
    fun checkCurrent(handleEpoch: Int) {
        check(handleEpoch == current) { "a Raven handle from an earlier run of Raven (epoch $handleEpoch, now $current)" }
    }
}

/**
 * The caches of Raven handles a host keeps (fonts, images, effects in later phases). They belong
 * to the host, never to a process-wide object, because `Rinit` reuses handles.
 */
internal class HostCaches {
    private val entries = mutableMapOf<Any, Any>()

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> getOrPut(key: Any, create: () -> T): T = entries.getOrPut(key, create) as T

    fun clear() = entries.clear()
}

/**
 * The host Raven runs under now, if any: for a Raven callback that isn't tied to a composition (a
 * notification's), to report its handler's failures.
 */
@InternalComposeRavenApi
public val runningRavenHost: RavenHost? get() = RavenHost.running

/** The host of the composition, for windows, anything that keeps Raven handles, and compose-raven-mcp's tools. */
@InternalComposeRavenApi
public val LocalRavenHost: ProvidableCompositionLocal<RavenHost> = staticCompositionLocalOf { error("no RavenHost") }

/** The application composition holds windows, which emit no nodes into it. */
private class ApplicationApplier : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) = error("put content in a Window")
    override fun insertBottomUp(index: Int, instance: Unit) = error("put content in a Window")
    override fun remove(index: Int, count: Int) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
}

@OptIn(InternalComposeRavenApi::class)
private val onFrame = staticCFunction { _: Double, userData: COpaquePointer? ->
    userData!!.asStableRef<RavenHost>().get().sendFrame()
}

@OptIn(InternalComposeRavenApi::class)
private val onReload = staticCFunction { _: CPointer<ByteVar>?, _: Int, userData: COpaquePointer? ->
    userData!!.asStableRef<RavenHost>().get().onReload()
}

@OptIn(InternalComposeRavenApi::class)
private val onLocaleChanged = staticCFunction { _: CPointer<ByteVar>?, userData: COpaquePointer? ->
    val host = userData!!.asStableRef<RavenHost>().get()
    try {
        RavenLocale.refresh()
    } catch (t: Throwable) {
        host.reportError(t)
    }
}
