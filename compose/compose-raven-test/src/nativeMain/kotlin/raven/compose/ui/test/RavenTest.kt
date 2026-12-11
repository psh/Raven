package raven.compose.ui.test

import raven.compose.animation.core.RavenAnimation
import raven.cinterop.Rwidget_get_window
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import raven.compose.ui.ApplicationScope
import androidx.compose.runtime.Composable
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toCValues
import kotlinx.cinterop.toKString
import raven.cinterop.RError
import raven.cinterop.RMemoryStats
import raven.cinterop.RSeverity
import raven.cinterop.R_SEVERITY_ERROR
import raven.cinterop.R_SEVERITY_FATAL
import raven.cinterop.R_TRUE
import raven.cinterop.Rerror_set_callback
import raven.cinterop.Rid
import raven.cinterop.Rmemory_get_stats
import raven.cinterop.Rwindow_inject_drop
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenHost
import raven.compose.ui.RavenNode
import raven.compose.ui.Window
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyShortcut
import raven.native.CallbackRegistry
import kotlin.math.ceil
import kotlin.test.assertEquals
import kotlin.test.fail

/**
 * Runs [block] against a fresh headless Raven, with a fixed animation time step and live reload
 * off, so nothing reacts to the disk by itself, then shuts it down. The test fails if Raven
 * reported an error or the host recorded one, and, with [checkLeaks], if anything leaked: a block
 * Raven still holds, or a widget whose composable was never released, named in the failure.
 */
public fun runRavenTest(checkLeaks: Boolean = true, block: RavenTestScope.() -> Unit) {
    ravenErrors.clear()
    Rerror_set_callback(collectRavenError)
    val host = RavenHost(headless = true, animationTimeStep = ANIMATION_TIME_STEP, liveReload = false)
    try {
        try {
            RavenTestScope(host).block()
        } finally {
            host.close()
        }
        host.error?.let { throw it }
    } finally {
        Rerror_set_callback(null)
    }
    assertEquals(emptyList(), ravenErrors.toList(), "errors reported by Raven")
    if (!checkLeaks) return
    assertEquals(0uL, ravenBlocksHeld(), "blocks Raven still holds after Rshutdown")
    val leaked = CallbackRegistry.liveTargets
    if (leaked.isNotEmpty()) fail("widgets left after Rshutdown, of ${leaked.joinToString { describe(it) }}")
}

/** A leaked target, as the composable that made it: its name, and its test tag if it has one. */
private fun describe(target: Any): String =
    if (target is RavenNode) target.name + (target.testTag?.let { " (tag \"$it\")" } ?: "") else target.toString()

/** What a test does to the UI it hosts: [runRavenTest]'s receiver. */
public class RavenTestScope internal constructor(
    /** The host the test runs: for compose-raven's own tests, which reach into Raven. */
    @property:InternalComposeRavenApi public val host: RavenHost,
) : WindowActions() {
    // What the content's exitApplication() ends: every window, the test going on.
    internal val application = TestApplication()

    /**
     * The errors Raven reported so far, which the test's end then no longer counts: for a test that
     * expects some (a document that can't be read).
     */
    @InternalComposeRavenApi
    public fun takeRavenErrors(): List<String> = ravenErrors.toList().also { ravenErrors.clear() }

    /** Hosts [content] in a single window, then waits until it is idle. */
    public fun setContent(content: @Composable () -> Unit) {
        setApplicationContent { Window(onCloseRequest = {}, title = "Test", content = content) }
    }

    /**
     * Hosts [content] as `application { }` does, then waits until it is idle: the content makes
     * its own `Window`s, with their titles, islands, key handling and app-wide theme, as the app's
     * `main` does. The finders search every window, its island, its dialogs and its popups. The
     * content's `exitApplication()` closes every window, and the test goes on:
     * [assertApplicationExited] checks it.
     */
    public fun setApplicationContent(content: @Composable ApplicationScope.() -> Unit) {
        host.start { if (!application.exited) application.content() }
        waitForIdle()
    }

    /**
     * Draws frames until no recomposition, snapshot apply or dispatched task is pending. Frame
     * awaiters don't count, so a running animation never stalls it, and infinite animations hold
     * while it waits.
     */
    public fun waitForIdle() {
        // Infinite animations hold meanwhile, as Compose's test rule holds them, or a composition
        // reading one would never settle.
        RavenAnimation.holdInfiniteAnimations = true
        try {
            repeat(MAX_IDLE_FRAMES) {
                if (host.isIdle()) return
                frame()
            }
            fail("not idle after $MAX_IDLE_FRAMES frames")
        } finally {
            RavenAnimation.holdInfiniteAnimations = false
        }
    }

    /**
     * Reloads the files Raven loaded (theme files) that changed on disk, as live reload would, and
     * returns how many changed. Live reload is off in tests, so this is the only way they reload.
     */
    public fun checkFiles(): Int = host.checkFiles()

    /**
     * Draws one frame. Throws what ended the host, if a failure asked Raven to quit. The frame moves
     * compose-raven's animations on unless [MainTestClock.autoAdvance] is off.
     */
    public fun frame(): Unit = frame(advance = mainClock.autoAdvance)

    internal fun frame(advance: Boolean) {
        host.holdsFrameTime = !advance
        if (advance) framesDrawn++
        // Raven stops running once no window is left: a test whose application exited goes on.
        if (!host.frame()) {
            host.error?.let { throw it }
            if (host.windowRoots.isNotEmpty()) throw AssertionError("Raven quit")
        }
    }

    /** How many frames have moved the clock on, each one animation time step later than the one before. */
    internal var framesDrawn = 0
        private set

    /**
     * The test's clock: time passes only as frames are drawn, one fixed animation time step a frame,
     * for Raven's animations and compose-raven's alike. [waitForIdle] draws frames too, so it moves
     * the clock on, and an animation whose value the composition reads recomposes every frame, so
     * waiting for idle runs it to its end; turn [MainTestClock.autoAdvance] off to look at it mid-way.
     */
    public val mainClock: MainTestClock = MainTestClock(this)

    override val test: RavenTestScope get() = this

    override fun searchRoots(): List<RavenNode> = host.allRoots

    override fun targetWindow(): Rid = reported { host.singleWindow() }

    override fun owns(root: RavenNode): Boolean = true

    /** How many windows are open now, once the UI is idle. */
    public fun windowCount(): Int {
        waitForIdle()
        return host.windowRoots.size
    }

    /** Fails unless [expected] windows are open. */
    public fun assertWindowCount(expected: Int) {
        val count = windowCount()
        if (count != expected) fail("$count windows are open, expected $expected")
    }

    /** The open window titled [title] (an app's `Window`, or a dock panel's floating window): its finders and actions, limited to it. */
    public fun onWindow(title: String): WindowInteraction =
        WindowInteraction(this, "titled \"$title\"") { ravenWindows().filter { windowTitle(it) == title } }

    /** The window at [index] of those open, in the order they opened: its finders and actions, limited to it. */
    public fun onWindow(index: Int): WindowInteraction =
        WindowInteraction(this, "at $index") { listOfNotNull(host.windowRoots.getOrNull(index)?.let { Rwidget_get_window(it.widget) }) }

    /** Fails unless the application exited (its content called `exitApplication()`), its windows closed. */
    public fun assertApplicationExited() {
        val count = windowCount()
        if (!application.exited) fail("the application didn't exit")
        if (count != 0) fail("the application exited with $count windows still open")
    }

    /** The menus open in [window] now, bottom to top. */
    @InternalComposeRavenApi
    public fun openMenus(window: Rid = reported { host.singleWindow() }): List<Rid> = raven.compose.ui.test.openMenus(window)

    /** The nodes of every open window, its island and its dialogs that [matches] accepts, content nodes left out. */
    @InternalComposeRavenApi
    public fun findNodes(matches: (RavenNode) -> Boolean): List<RavenNode> = host.findNodes(matches)
}

/** A test's application: its `exitApplication()` stops composing the content, which closes every window. */
internal class TestApplication : ApplicationScope {
    var exited by mutableStateOf(false)
        private set

    override fun exitApplication() {
        exited = true
    }
}

/** The clock of a [RavenTestScope], which advances as it draws frames. */
public class MainTestClock internal constructor(private val scope: RavenTestScope) {
    /** The time of the last frame drawn, in milliseconds since the test started. */
    public val currentTime: Long get() = (scope.framesDrawn * ANIMATION_TIME_STEP * 1000).toLong()

    /**
     * Whether every frame moves compose-raven's animations on, [waitForIdle][RavenTestScope.waitForIdle]'s
     * included; true by default. Off, only [advanceTimeByFrame] and [advanceTimeBy] do, and waiting
     * for idle recomposes with the animations held where they are. Raven's own animations go on.
     */
    public var autoAdvance: Boolean = true

    /** Draws one frame, one time step on. */
    public fun advanceTimeByFrame(): Unit = scope.frame(advance = true)

    /** Draws frames until at least [milliseconds] have passed: a whole number of time steps. */
    public fun advanceTimeBy(milliseconds: Long) {
        require(milliseconds >= 0) { "time only goes forward, not by $milliseconds ms" }
        val frames = ceil(milliseconds / (ANIMATION_TIME_STEP * 1000) - 1e-9).toInt()
        repeat(frames) { scope.frame(advance = true) }
    }
}

/** One frame at 60 Hz. */
private const val ANIMATION_TIME_STEP = 1.0 / 60

private const val MAX_IDLE_FRAMES = 100

private val ravenErrors = mutableListOf<String>()

private val collectRavenError = staticCFunction { _: RError, severity: RSeverity, detail: CPointer<ByteVar>? ->
    if (severity == R_SEVERITY_ERROR || severity == R_SEVERITY_FATAL) ravenErrors += detail?.toKString() ?: "?"
}

private fun ravenBlocksHeld(): ULong = memScoped {
    val stats = alloc<RMemoryStats>()
    Rmemory_get_stats(stats.ptr)
    stats.allocation_count
}
