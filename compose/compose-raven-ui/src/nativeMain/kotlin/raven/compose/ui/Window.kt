@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import raven.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import raven.compose.ui.unit.IntSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.alloc
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.get
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.pointed
import kotlinx.cinterop.refTo
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import raven.cinterop.RBackdrop
import raven.cinterop.RDropEvent
import raven.cinterop.RFrameStats
import raven.cinterop.RNativeWindow
import raven.cinterop.R_BACKDROP_ACRYLIC
import raven.cinterop.R_BACKDROP_BLUR
import raven.cinterop.R_BACKDROP_MICA
import raven.cinterop.R_BACKDROP_NONE
import raven.cinterop.R_BACKDROP_TRANSPARENT
import raven.cinterop.R_DROP_DROPPED
import raven.cinterop.R_FALSE
import raven.cinterop.R_INVALID_ID
import raven.cinterop.R_TRUE
import raven.cinterop.R_WIDGET_OVERLAY
import raven.cinterop.R_WINDOW_BORDERLESS
import raven.cinterop.R_WINDOW_CUSTOM_HEADER
import raven.cinterop.R_WINDOW_DEFAULT
import raven.cinterop.R_WINDOW_HIDDEN
import raven.cinterop.R_WINDOW_MAXIMIZED
import raven.cinterop.R_WINDOW_NO_RESIZE
import raven.cinterop.R_WINDOW_TRANSPARENT
import raven.cinterop.Rid
import raven.cinterop.Rwidget_create
import raven.cinterop.Rwidget_destroy
import raven.cinterop.Rwindow_create
import raven.cinterop.Rwindow_destroy
import raven.cinterop.Rwindow_get_backdrop
import raven.cinterop.Rwindow_get_frame_stats
import raven.cinterop.Rwindow_get_native_handle
import raven.cinterop.Rwindow_get_position
import raven.cinterop.Rwindow_get_size
import raven.cinterop.Rwindow_is_active
import raven.cinterop.Rwindow_is_maximized
import raven.cinterop.Rwindow_is_minimized
import raven.cinterop.Rwindow_maximize
import raven.cinterop.Rwindow_minimize
import raven.cinterop.Rwindow_restore
import raven.cinterop.Rwindow_set_backdrop
import raven.cinterop.RPictureInPictureCorner
import raven.cinterop.R_PIP_BOTTOM_LEFT
import raven.cinterop.R_PIP_BOTTOM_RIGHT
import raven.cinterop.R_PIP_TOP_LEFT
import raven.cinterop.R_PIP_TOP_RIGHT
import raven.cinterop.RWindowEdge
import raven.cinterop.R_EDGE_LEFT
import raven.cinterop.R_EDGE_RIGHT
import raven.cinterop.R_EDGE_TOP
import raven.cinterop.R_EDGE_BOTTOM
import raven.cinterop.R_EDGE_TOP_LEFT
import raven.cinterop.R_EDGE_TOP_RIGHT
import raven.cinterop.R_EDGE_BOTTOM_LEFT
import raven.cinterop.R_EDGE_BOTTOM_RIGHT
import raven.cinterop.Rwindow_set_topmost
import raven.cinterop.Rwindow_set_owner
import raven.cinterop.Rwindow_begin_move
import raven.cinterop.Rwindow_begin_resize
import raven.cinterop.Rwindow_set_tab_navigation
import raven.cinterop.Rwindow_set_background
import raven.cinterop.Rwindow_set_theme
import raven.cinterop.Rwindow_set_picture_in_picture_layout
import raven.cinterop.Rwindow_set_inspector
import raven.cinterop.Rwindow_is_inspector_shown
import raven.cinterop.Rdrag_cancel
import raven.compose.ui.input.pointer.TouchSettings
import raven.compose.ui.input.pointer.setWindowTouchSettings
import raven.cinterop.Rwindow_set_clear_color
import raven.cinterop.Rwindow_set_close_callback
import raven.cinterop.Rwindow_set_content
import raven.cinterop.Rwindow_set_drop_callback
import raven.cinterop.Rwindow_set_icon
import raven.cinterop.Rwindow_set_taskbar_progress
import raven.cinterop.RTaskbarProgress
import raven.cinterop.R_TASKBAR_PROGRESS_ERROR
import raven.cinterop.R_TASKBAR_PROGRESS_INDETERMINATE
import raven.cinterop.R_TASKBAR_PROGRESS_NONE
import raven.cinterop.R_TASKBAR_PROGRESS_NORMAL
import raven.cinterop.R_TASKBAR_PROGRESS_PAUSED
import raven.cinterop.Rwindow_set_island
import raven.cinterop.Rwindow_set_min_size
import raven.cinterop.Rwindow_set_opacity
import raven.cinterop.Rwindow_set_position
import raven.cinterop.Rwindow_set_resize_callback
import raven.cinterop.Rwindow_set_size
import raven.cinterop.Rwindow_set_title
import raven.cinterop.Rwindow_set_remember
import raven.cinterop.Rwindow_show
import raven.cinterop.Rwindow_hide
import raven.cinterop.Rwindow_focus
import raven.cinterop.Rwindow_center
import raven.cinterop.Rwindow_request_attention
import raven.cinterop.Rwindow_set_picture_in_picture
import raven.cinterop.Rwindow_is_picture_in_picture
import raven.compose.ui.graphics.Color
import raven.compose.ui.graphics.isSpecified
import raven.compose.ui.graphics.painter.Painter
import raven.compose.ui.graphics.painter.Pixels
import raven.compose.ui.graphics.toRaven
import raven.compose.ui.focus.WindowFocusManager
import raven.compose.ui.input.key.KeyEvent
import raven.compose.ui.platform.FrameStats
import raven.compose.ui.platform.LocalFocusManager
import raven.compose.ui.platform.LocalUriHandler
import raven.compose.ui.platform.LocalClipboard
import raven.compose.ui.platform.LocalClipboardManager
import raven.compose.ui.platform.RavenClipboard
import raven.compose.ui.platform.LocalDensity
import raven.compose.ui.platform.LocalWindowInfo
import raven.compose.ui.platform.LocalWindowController
import raven.compose.ui.platform.WindowEdge
import raven.compose.ui.platform.LocalAccessibilitySettings
import raven.compose.ui.platform.WindowController
import raven.compose.ui.platform.WindowDensity
import raven.compose.ui.platform.RavenClipboardManager
import raven.compose.ui.platform.RavenUriHandler
import raven.compose.ui.platform.WindowInfo
import raven.compose.ui.theme.LocalThemePlacement
import raven.compose.ui.theme.ThemePlacement
import raven.compose.ui.unit.Dp
import raven.compose.ui.unit.DpSize
import raven.compose.ui.unit.dp
import raven.compose.ui.unit.isSpecified
import kotlin.math.roundToInt

/**
 * A window of the [application], with [content] in its own composition. It emits no node into its
 * parent.
 *
 * Closing is controlled: the close button calls [onCloseRequest] and leaves the window open, and
 * the window closes when it leaves the composition.
 *
 * [state] holds the window's size, position and placement, and follows what the user does to the
 * window. While [visible] is false the window is hidden, its composition kept; its lifecycle is
 * CREATED, as a minimised window's. `LocalWindowController` brings it to the front or asks the
 * user to look at it. [title], [minimumSize] (`null` keeps Raven's), [background] (`Unspecified` keeps the
 * theme's) and [opacity] (0 to 1, the frame included) follow the composition. [customHeader] (the
 * content draws the title bar, with a `HeaderBar`), [transparent] (what is behind the window shows
 * where nothing opaque is drawn: see [WindowBackdrop]), [undecorated] (no frame) and [resizable]
 * are fixed when the window opens, and a change logs a warning.
 *
 * [onExternalDrop] takes the files or the text other applications drop on the window where no
 * widget takes them. While it is set the window accepts drops, and Raven shows that it can; while
 * it is `null` the window refuses them. It is called only for the drop itself.
 *
 * [island], usually an `Island`, floats at the top of the window, in the middle, above the
 * content, in a composition of its own; its top padding is its distance from the top edge.
 *
 * The content has the window's `LocalLifecycleOwner` and `LocalSavedStateRegistryOwner`: the
 * lifecycle is RESUMED while the window is shown and active, STARTED while it is shown but another
 * window is active, CREATED while it is minimised, and DESTROYED once it has left the composition.
 *
 * [onPreviewKeyEvent] sees every key of the window first, before any widget, the `onPreviewKeyEvent`
 * modifiers next; returning true consumes it.
 * [onKeyEvent] sees the keys nothing in the window consumed: those the focused widget and its
 * ancestors left, and every key while nothing has the focus. Returning true consumes the key.
 *
 * [icon] is the window's icon in the title bar and task bar, on Windows and X11; `null` is the
 * default. A window icon is pixels, read again from the image file, so it is a `painterResource`.
 *
 * The window has a `NavigationEventDispatcher` ([LocalNavigationEventDispatcher]), which
 * Navigation 3's `NavDisplay` takes its back from. With [backKeys], the mouse's Back button and
 * Cmd+[ or Alt+Left that nothing else consumed go back through it.
 *
 * [taskbarProgress] is a progress bar on the app's icon, in the taskbar (Windows), the Dock (macOS)
 * or the launcher (Linux); null shows none. The Dock and the launchers have one icon for the whole
 * app, which shows the last window's that set one.
 *
 * [alwaysOnTop] keeps the window above the others (a splash screen, a tool). [theme] draws the whole
 * window in a theme of its own, by name, its menus, lists, dialogs and island included, while the
 * other windows keep the app's; null is the app's. [backgroundImage] is drawn behind the content,
 * scaled to cover the window: what a glass theme's glass looks through (its whole texture, the
 * painter's part left aside). Without [tabMovesFocus], Tab no longer moves the focus, for an app
 * that uses it as a key. A window composed inside another's content and [ownedByParent] belongs to
 * it: it stays above it, has no taskbar button of its own and is minimised with it, where the
 * window system does that. [pictureInPictureLayout] is the size and corner the window takes in
 * [WindowPlacement.PictureInPicture]. [touchSettings] are the window's own for fingers, pens and
 * the trackpad; null follows the app's (`setTouchSettings`). Refusals of the window system are
 * warnings.
 *
 * With a [remember] key, the window comes back at the next launch as the user left it: its size,
 * place and monitor, maximised or not (Raven's remembered state, one file per app; see
 * [RememberedState]). What was saved under the key goes into [state] as the window opens, in place
 * of the size, position and placement it was given, which are a first launch's. Several windows
 * take different keys; null (the default) remembers nothing.
 */
@Composable
public fun Window(
    onCloseRequest: () -> Unit,
    state: WindowState = rememberWindowState(),
    visible: Boolean = true,
    title: String = "Untitled",
    customHeader: Boolean = false,
    transparent: Boolean = false,
    undecorated: Boolean = false,
    resizable: Boolean = true,
    minimumSize: DpSize? = null,
    background: Color = Color.Unspecified,
    opacity: Float = 1f,
    onExternalDrop: ((DragData) -> Unit)? = null,
    island: (@Composable () -> Unit)? = null,
    onKeyEvent: ((KeyEvent) -> Boolean)? = null,
    onPreviewKeyEvent: ((KeyEvent) -> Boolean)? = null,
    icon: Painter? = null,
    backKeys: Boolean = true,
    taskbarProgress: TaskbarProgress? = null,
    alwaysOnTop: Boolean = false,
    theme: String? = null,
    backgroundImage: Painter? = null,
    tabMovesFocus: Boolean = true,
    ownedByParent: Boolean = false,
    pictureInPictureLayout: PictureInPictureLayout = PictureInPictureLayout.Default,
    touchSettings: TouchSettings? = null,
    remember: String? = null,
    content: @Composable () -> Unit,
) {
    val host = LocalRavenHost.current
    val parentWindow = LocalOwnerWindow.current
    val parent = rememberCompositionContext()
    val currentOnCloseRequest by rememberUpdatedState(onCloseRequest)
    val currentContent by rememberUpdatedState(content)
    val currentIsland by rememberUpdatedState(island)
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)
    val currentOnPreviewKeyEvent by rememberUpdatedState(onPreviewKeyEvent)
    // Read here, the state recomposes the Window when the app or the user changes it.
    val settings = WindowSettings(
        title, WindowFlags(customHeader, transparent, undecorated, resizable), minimumSize, background, opacity,
        onExternalDrop, state.size, state.position, state.placement, state.isMinimized,
        hasIsland = island != null, visible = visible, rememberKey = remember,
    )
    val opened = remember { OpenedWindow() }
    DisposableEffect(Unit) {
        val window = RavenWindow(host, parent, state, settings, island = { currentIsland?.invoke() }) { currentOnCloseRequest() }
        window.onKeyEvent = { event -> currentOnKeyEvent?.invoke(event) ?: false }
        window.onPreviewKeyEvent = { event -> currentOnPreviewKeyEvent?.invoke(event) ?: false }
        window.setContent { currentContent() }
        opened.window = window
        onDispose {
            opened.window = null
            window.dispose()
        }
    }
    SideEffect { opened.window?.update(state, settings) }
    SideEffect {
        opened.window?.setIcon(icon)
        opened.window?.backKeys = backKeys
        opened.window?.setTaskbarProgress(taskbarProgress)
        opened.window?.setExtras(
            WindowExtras(alwaysOnTop, theme, backgroundImage, tabMovesFocus, if (ownedByParent) parentWindow else null, ownedByParent, pictureInPictureLayout, touchSettings),
        )
    }
}

/**
 * The size and corner of a window in picture in picture (`Rwindow_set_picture_in_picture_layout`):
 * [size] in logical units, unspecified for 320 wide in the proportions the content has, kept as the
 * user resizes it; [corner] of the screen's work area.
 */
public data class PictureInPictureLayout(
    val size: DpSize = DpSize.Unspecified,
    val corner: PictureInPictureCorner = PictureInPictureCorner.BottomEnd,
) {
    public companion object {
        /** Raven's: 320 wide, at the bottom right. */
        public val Default: PictureInPictureLayout = PictureInPictureLayout()
    }
}

/** Where a window in picture in picture goes. */
public enum class PictureInPictureCorner(internal val raven: RPictureInPictureCorner) {
    BottomEnd(R_PIP_BOTTOM_RIGHT),
    BottomStart(R_PIP_BOTTOM_LEFT),
    TopEnd(R_PIP_TOP_RIGHT),
    TopStart(R_PIP_TOP_LEFT),
}

/** What a [Window] gives Raven after it opens, each when it changes. */
internal data class WindowExtras(
    val alwaysOnTop: Boolean,
    val theme: String?,
    val backgroundImage: Painter?,
    val tabMovesFocus: Boolean,
    val owner: RavenWindow?,
    val ownedByParent: Boolean,
    val pictureInPictureLayout: PictureInPictureLayout,
    val touchSettings: TouchSettings? = null,
)

/** The window the content is in, for a window composed in it with `ownedByParent`; null outside one. */
internal val LocalOwnerWindow = staticCompositionLocalOf<RavenWindow?> { null }

/** A progress bar on the app's icon in the taskbar, the Dock or the launcher: [Window]'s `taskbarProgress`. */
public sealed interface TaskbarProgress {
    /** Going on, [value] from 0 to 1 done. */
    public data class Normal(val value: Float) : TaskbarProgress

    /** Going on, with no measure of how far. */
    public data object Indeterminate : TaskbarProgress

    /** Stopped for now at [value], 0 to 1. */
    public data class Paused(val value: Float) : TaskbarProgress

    /** Stopped by a failure at [value], 0 to 1. */
    public data class Error(val value: Float) : TaskbarProgress
}

private fun TaskbarProgress?.toRaven(): Pair<RTaskbarProgress, Float> = when (this) {
    null -> R_TASKBAR_PROGRESS_NONE to 0f
    is TaskbarProgress.Normal -> R_TASKBAR_PROGRESS_NORMAL to value.coerceIn(0f, 1f)
    TaskbarProgress.Indeterminate -> R_TASKBAR_PROGRESS_INDETERMINATE to 0f
    is TaskbarProgress.Paused -> R_TASKBAR_PROGRESS_PAUSED to value.coerceIn(0f, 1f)
    is TaskbarProgress.Error -> R_TASKBAR_PROGRESS_ERROR to value.coerceIn(0f, 1f)
}

/** What a [Window] composed: its parameters, and the values of its state it read. */
internal data class WindowSettings(
    val title: String,
    val flags: WindowFlags,
    val minimumSize: DpSize?,
    val background: Color,
    val opacity: Float,
    val onExternalDrop: ((DragData) -> Unit)?,
    val size: DpSize,
    val position: WindowPosition,
    val placement: WindowPlacement,
    val isMinimized: Boolean,
    val hasIsland: Boolean = false,
    val visible: Boolean = true,
    /** `Window(remember)`: the key Raven remembers the window under, null for none. */
    val rememberKey: String? = null,
)

/** The parameters Raven takes only when it creates a window. */
internal data class WindowFlags(
    val customHeader: Boolean = false,
    val transparent: Boolean = false,
    val undecorated: Boolean = false,
    val resizable: Boolean = true,
) {
    /** Raven's flags for these, and for a window that opens [maximized]. */
    fun toRaven(maximized: Boolean): UInt {
        var flags = R_WINDOW_DEFAULT
        if (customHeader) flags = flags or R_WINDOW_CUSTOM_HEADER
        if (transparent) flags = flags or R_WINDOW_TRANSPARENT
        if (undecorated) flags = flags or R_WINDOW_BORDERLESS
        if (!resizable) flags = flags or R_WINDOW_NO_RESIZE
        if (maximized) flags = flags or R_WINDOW_MAXIMIZED
        return flags
    }

    /** The names of the parameters that differ in [other]. */
    fun changedIn(other: WindowFlags): List<String> = listOfNotNull(
        "customHeader".takeIf { customHeader != other.customHeader },
        "transparent".takeIf { transparent != other.transparent },
        "undecorated".takeIf { undecorated != other.undecorated },
        "resizable".takeIf { resizable != other.resizable },
    )
}

private class OpenedWindow {
    var window: RavenWindow? = null
}

/** The window a composable is in, for [WindowBackdrop]. */
internal val LocalRavenWindow = staticCompositionLocalOf<RavenWindow> { error("put it in a Window") }

/** The `NavigationEventDispatcher` of the window the composable is in; null outside a window. */
public val LocalNavigationEventDispatcher: ProvidableCompositionLocal<NavigationEventDispatcher?> = staticCompositionLocalOf { null }

/** Whether the window the composable is in draws its own title bar (`customHeader`), for a `HeaderBar`. */
@InternalComposeRavenApi
@Composable
public fun windowHasCustomHeader(): Boolean = LocalRavenWindow.current.flags.customHeader

/**
 * A Raven window, its fixed Overlay root, the composition that fills it, and its owners. Raven
 * reports resizes, but no moves, no change of placement and no change of the active window, so
 * the host has the window [followRaven] once a frame.
 */
internal class RavenWindow(
    private val host: RavenHost,
    private val parent: CompositionContext,
    private var state: WindowState,
    settings: WindowSettings,
    private val island: @Composable () -> Unit,
    private val onCloseRequest: () -> Unit,
) {
    /** The flags the window opened with, which it keeps. */
    val flags = settings.flags

    // Created hidden, so it shows at its position and minimum size.
    val window: Rid = windowCalls.create(
        settings.title,
        settings.size.width.toUnits(DEFAULT_WIDTH),
        settings.size.height.toUnits(DEFAULT_HEIGHT),
        flags.toRaven(maximized = settings.placement == WindowPlacement.Maximized || settings.placement == WindowPlacement.Fullscreen) or R_WINDOW_HIDDEN,
    )
    val root = RavenNode(Rwidget_create(R_WIDGET_OVERLAY), ChildKind.Many)
    private val composition = Composition(RavenApplier(root, host::onChangesApplied), parent)
    private val selfRef = StableRef.create(this)

    /** What the window's key callbacks are given: it, for [forwardLeftOverKeys]. */
    internal val keyUserData get() = selfRef.asCPointer()
    private val owners = WindowOwners()

    /** What `Window(onKeyEvent)` is given: the keys nothing in the window consumed (WindowKeys.kt). */
    var onKeyEvent: (KeyEvent) -> Boolean = { false }

    /** What `Window(onPreviewKeyEvent)` is given: every key of the window first, before any widget. */
    var onPreviewKeyEvent: (KeyEvent) -> Boolean = { false }
    private val info = object : WindowInfo {
        override val isTransparent: Boolean = memScoped {
            val native = alloc<RNativeWindow>()
            // False for a headless window, which still fills in `transparent`.
            Rwindow_get_native_handle(window, native.ptr)
            native.transparent == R_TRUE
        }

        override fun frameStats(): FrameStats = readFrameStats()

        // The state's size, which resizes write: read in composition, it recomposes on them.
        override val containerSize: IntSize
            get() = state.size.let { IntSize(it.width.value.roundToInt(), it.height.value.roundToInt()) }
    }
    private val density = WindowDensity(window)

    // Created hidden, the window is shown once it has its settings, unless it is composed hidden.
    private var shown = false
    private var opened = false

    // The alignment last applied, so the same one isn't applied again.
    private var aligned: Alignment? = null

    /** What `LocalWindowController` gives the content. */
    val controller = object : WindowController {
        override fun toFront() {
            if (shown) windowCalls.focus(window)
        }

        override fun requestAttention(critical: Boolean): Boolean = windowCalls.requestAttention(window, critical)

        override fun beginMove() = windowCalls.beginMove(window)

        override fun beginResize(edge: WindowEdge) = windowCalls.beginResize(window, edge.toRaven())

        override var isInspectorShown: Boolean
            get() = Rwindow_is_inspector_shown(window) == R_TRUE
            set(value) = windowCalls.setInspector(window, value)

        override fun cancelDragAndDrop() = Rdrag_cancel(window)
    }

    // The island's composition, while the Window has one.
    private var islandComposition: WindowIsland? = null

    /** The island's root, while the Window has one, for test finders. */
    val islandRoot: RavenNode? get() = islandComposition?.root

    // What the window last gave Raven, or Raven's defaults.
    private var title = settings.title
    private var composedFlags = flags
    private var minimumSize: DpSize? = null
    private var background = Color.Unspecified
    private var opacity = 1f
    private var opacityRefused = false
    private var onExternalDrop: ((DragData) -> Unit)? = null

    // What Raven has: a state that differs from these was written by the app.
    private var ravenSize = readSize()
    private var ravenPosition = readPosition()
    private var ravenPlacement = readPlacement()

    // `Window(remember)`'s key, as Raven has it (before init, which sets it).
    private var rememberKey: String? = null

    // The geometry Raven put back for the remember key, until a composition has it: the one that
    // opened the window composed what the app gave first, and doesn't move the window back.
    private var restoredUncomposed = false

    init {
        // The window owns the root from now on, and deletes it with itself.
        Rwindow_set_content(window, root.widget)
        Rwindow_set_close_callback(window, onClose, selfRef.asCPointer())
        Rwindow_set_resize_callback(window, onResize, selfRef.asCPointer())
        listenForKeys(selfRef.asCPointer())
        host.windows += this
        val restored = restore(settings)
        update(state, restored)
        // Until a composition has the restored geometry, the one that opened the window is stale.
        restoredUncomposed = restored !== settings
        opened = true
        setVisible(settings.visible)
        // The state takes what the window opened with in place of a default position or size.
        if (!state.position.isSpecified) state.position = ravenPosition.toPosition()
        if (!state.size.width.isSpecified || !state.size.height.isSpecified) state.size = ravenSize.toDpSize()
    }

    /** The window's back: Navigation 3 adds its handlers, and [back] feeds it. */
    val navigationEvents = NavigationEventDispatcher()
    private val backInput = DirectNavigationEventInput().also { navigationEvents.addInput(it) }

    /** Whether the mouse's Back button and the back keys go back: `Window(backKeys)`. */
    var backKeys: Boolean = true

    /** Goes back, as a back key or the Back button does, and returns that it was taken. */
    fun back(): Boolean {
        backInput.backStarted(NavigationEvent())
        backInput.backCompleted()
        return true
    }

    /** The dialogs suspend functions show over the window (`awaitWindowDialog`), in the order asked. */
    val dialogRequests = mutableStateListOf<WindowDialog>()

    fun setContent(content: @Composable () -> Unit) = composition.setContent {
        WindowLocals {
            content()
            WindowDialogs(dialogRequests)
        }
    }

    /** What the window gives its content and its island. */
    @Composable
    private fun WindowLocals(content: @Composable () -> Unit) {
        CompositionLocalProvider(
            LocalRavenWindow provides this,
            LocalOwnerWindow provides this,
            LocalNavigationEventDispatcher provides navigationEvents,
            LocalWindowInfo provides info,
            LocalLayoutDirection provides host.layoutDirection,
            LocalWidgetDirection provides host.layoutDirection,
            LocalWindowController provides controller,
            LocalAccessibilitySettings provides host.accessibility.settings,
            LocalDensity provides density.current,
            LocalSystemTheme provides SystemThemeState.current,
            LocalUriHandler provides RavenUriHandler,
            LocalClipboardManager provides RavenClipboardManager,
            LocalClipboard provides RavenClipboard,
            LocalLifecycleOwner provides owners,
            LocalSavedStateRegistryOwner provides owners,
            LocalViewModelStoreOwner provides owners,
            LocalFocusManager provides WindowFocusManager(window),
            LocalThemePlacement provides ThemePlacement.Window,
            content = content,
        )
    }

    private fun openIsland() {
        islandComposition = WindowIsland(window, host, parent).also { it.composition.setContent { WindowLocals(island) } }
    }

    private fun closeIsland() {
        islandComposition?.dispose()
        islandComposition = null
    }

    /**
     * Remembers the window under the key of [settings], before it is shown: what Raven saved under
     * it goes into the state, and the settings it returns are of that state.
     */
    private fun restore(settings: WindowSettings): WindowSettings {
        val key = settings.rememberKey ?: return settings
        rememberKey = key
        Rwindow_set_remember(window, key)
        val size = readSize()
        val position = readPosition()
        val placement = readPlacement()
        if (size == ravenSize && position == ravenPosition && placement == ravenPlacement) return settings
        ravenSize = size
        ravenPosition = position
        ravenPlacement = placement
        state.size = size.toDpSize()
        state.position = position.toPosition()
        state.placement = if (placement == RavenPlacement.Maximized) WindowPlacement.Maximized else WindowPlacement.Floating
        return settings.copy(size = state.size, position = state.position, placement = state.placement, isMinimized = false)
    }

    /** Gives Raven what changed in [settings], and follows [state] from now on. */
    fun update(state: WindowState, settings: WindowSettings) {
        this.state = state
        if (settings.rememberKey != rememberKey) {
            rememberKey = settings.rememberKey
            Rwindow_set_remember(window, rememberKey)
        }
        if (settings.title != title) {
            title = settings.title
            Rwindow_set_title(window, title)
        }
        if (settings.flags != composedFlags) {
            composedFlags = settings.flags
            val changed = flags.changedIn(settings.flags)
            if (changed.isNotEmpty()) warn("Window: ${changed.joinToString()} can't change once the window is open, so the change is ignored")
        }
        if (settings.minimumSize != minimumSize) {
            minimumSize = settings.minimumSize
            windowCalls.setMinSize(window, minimumSize?.width.toUnits(0), minimumSize?.height.toUnits(0))
        }
        if (settings.background != background) {
            if (settings.background.isSpecified) {
                windowCalls.setClearColor(window, settings.background)
            } else {
                warn("Window: Raven can't give a window its theme's background back, so it keeps $background")
            }
            background = settings.background
        }
        if (settings.opacity != opacity) {
            opacity = settings.opacity
            if (!windowCalls.setOpacity(window, opacity) && !opacityRefused) {
                opacityRefused = true
                warn("Window: the window system refused opacity $opacity, so the window stays opaque")
            }
        }
        // Raven takes drops on a window only while it has a callback.
        if ((settings.onExternalDrop == null) != (onExternalDrop == null)) {
            if (settings.onExternalDrop != null) {
                Rwindow_set_drop_callback(window, onDrop, selfRef.asCPointer())
            } else {
                Rwindow_set_drop_callback(window, null, null)
            }
        }
        onExternalDrop = settings.onExternalDrop
        if (settings.hasIsland != (islandComposition != null)) {
            if (settings.hasIsland) openIsland() else closeIsland()
        }
        if (restoredUncomposed && settings.size == state.size && settings.position == state.position && settings.placement == state.placement) {
            restoredUncomposed = false
        }
        if (!restoredUncomposed) updateState(settings)
        if (opened) setVisible(settings.visible)
        followLifecycle()
    }

    private fun setVisible(visible: Boolean) {
        if (visible == shown) return
        shown = visible
        if (visible) windowCalls.show(window) else windowCalls.hide(window)
        followLifecycle()
    }

    private fun updateState(settings: WindowSettings) {
        val size = LogicalSize(settings.size.width.toUnits(ravenSize.width), settings.size.height.toUnits(ravenSize.height))
        if (size != ravenSize) {
            ravenSize = size
            Rwindow_set_size(window, size.width, size.height)
        }
        val position = settings.position
        if (position is WindowPosition.Aligned && position.alignment !== aligned) {
            aligned = position.alignment
            if (position.alignment !== Alignment.Center) {
                warn("Window: Raven can only centre a window, so ${position.alignment} centres it")
            }
            Rwindow_center(window)
            ravenPosition = readPosition()
            // The window is placed: its position takes the alignment's place, as a default's.
            state.position = ravenPosition.toPosition()
        }
        if (position !is WindowPosition.Aligned) aligned = null
        if (position is WindowPosition.Absolute) {
            val point = LogicalPoint(position.x.toUnits(ravenPosition.x), position.y.toUnits(ravenPosition.y))
            if (point != ravenPosition) {
                ravenPosition = point
                Rwindow_set_position(window, point.x, point.y)
            }
        }
        val placement = when {
            settings.isMinimized -> RavenPlacement.Minimized
            settings.placement == WindowPlacement.Maximized -> RavenPlacement.Maximized
            settings.placement == WindowPlacement.Fullscreen -> {
                warnOnce("Window: Raven has no full screen, so WindowPlacement.Fullscreen maximises the window")
                RavenPlacement.Maximized
            }
            settings.placement == WindowPlacement.PictureInPicture -> RavenPlacement.PictureInPicture
            else -> RavenPlacement.Floating
        }
        if (placement != ravenPlacement) {
            val previous = ravenPlacement
            ravenPlacement = placement
            // Leaving picture in picture gives back the placement the window had; then the new one.
            if (previous == RavenPlacement.PictureInPicture) windowCalls.setPictureInPicture(window, false)
            when (placement) {
                RavenPlacement.Floating -> if (readPlacement() != RavenPlacement.Floating) Rwindow_restore(window)
                RavenPlacement.Maximized -> if (readPlacement() != RavenPlacement.Maximized) Rwindow_maximize(window)
                RavenPlacement.Minimized -> Rwindow_minimize(window)
                RavenPlacement.PictureInPicture -> if (!windowCalls.setPictureInPicture(window, true)) {
                    warn("Window: the window system refused picture in picture, so the window stays as it was")
                    ravenPlacement = readPlacement()
                    state.placement = if (ravenPlacement == RavenPlacement.Maximized) WindowPlacement.Maximized else WindowPlacement.Floating
                }
            }
        }
    }

    /**
     * Writes the user's moves and changes of placement since the last frame into the state, and
     * moves the lifecycle to follow the window.
     */
    fun followRaven() {
        density.follow()
        val position = readPosition()
        if (position != ravenPosition) {
            ravenPosition = position
            state.position = position.toPosition()
        }
        val placement = readPlacement()
        if (placement != ravenPlacement) {
            ravenPlacement = placement
            // A minimised window keeps the placement it comes back to.
            state.isMinimized = placement == RavenPlacement.Minimized
            if (placement == RavenPlacement.Maximized) state.placement = WindowPlacement.Maximized
            if (placement == RavenPlacement.Floating) state.placement = WindowPlacement.Floating
            if (placement == RavenPlacement.PictureInPicture) state.placement = WindowPlacement.PictureInPicture
        }
        followLifecycle()
    }

    /** Whether the window is the one the user is working in. */
    val isActive: Boolean get() = windowCalls.isActive(window)

    private fun followLifecycle() {
        owners.follow(shown, minimized = readPlacement() == RavenPlacement.Minimized, active = isActive)
    }

    /**
     * Asks Raven for [backdrop], and returns the backdrop in effect. A window that isn't
     * transparent keeps none, and Raven isn't asked.
     */
    fun setBackdrop(backdrop: Backdrop): Backdrop {
        if (!flags.transparent) {
            if (backdrop != Backdrop.None) warn("WindowBackdrop: the window isn't transparent, so Backdrop.$backdrop is ignored")
            return Backdrop.None
        }
        if (!windowCalls.setBackdrop(window, backdrop.toRaven())) warn("WindowBackdrop: the window system refused Backdrop.$backdrop")
        return Rwindow_get_backdrop(window).toBackdrop()
    }

    // Raven's defaults: what a window opens with.
    private var extras = WindowExtras(false, null, null, true, null, false, PictureInPictureLayout.Default)

    /** Gives Raven what changed in [new]. */
    fun setExtras(new: WindowExtras) {
        val old = extras
        extras = new
        if (new.alwaysOnTop != old.alwaysOnTop && !windowCalls.setTopmost(window, new.alwaysOnTop)) {
            warn("Window: the window system refused alwaysOnTop = ${new.alwaysOnTop}")
        }
        if (new.theme != old.theme && !windowCalls.setTheme(window, new.theme)) {
            // Raven reported the name; the window keeps the theme it had.
            extras = extras.copy(theme = old.theme)
        }
        if (new.backgroundImage != old.backgroundImage) {
            new.backgroundImage?.addViewer(root.widget)
            windowCalls.setBackground(window, new.backgroundImage?.texture ?: R_INVALID_ID)
        }
        if (new.tabMovesFocus != old.tabMovesFocus) windowCalls.setTabNavigation(window, new.tabMovesFocus)
        if (new.touchSettings != old.touchSettings) setWindowTouchSettings(window, new.touchSettings)
        if (new.ownedByParent && new.owner == null && !old.ownedByParent) {
            warn("Window: ownedByParent needs the Window composed inside another window's content")
        }
        if (new.owner !== old.owner && !windowCalls.setOwner(window, new.owner?.window ?: R_INVALID_ID) && new.owner != null) {
            warn("Window: the window system can't keep the window with its owner; it still closes with it")
        }
        if (new.pictureInPictureLayout != old.pictureInPictureLayout) {
            val layout = new.pictureInPictureLayout
            windowCalls.setPictureInPictureLayout(window, layout.size.width.toUnits(0), layout.size.height.toUnits(0), layout.corner.raven)
        }
    }

    private var icon: Painter? = null

    // Raven's window starts with none, so null needs no call.
    private var taskbarProgress: TaskbarProgress? = null

    /** Shows [progress] on the app's icon; null clears it. */
    fun setTaskbarProgress(progress: TaskbarProgress?) {
        if (progress == taskbarProgress) return
        taskbarProgress = progress
        val (state, value) = progress.toRaven()
        windowCalls.setTaskbarProgress(window, state, value)
    }

    /** Sets the window's icon from the painter's image file; null is the default. */
    fun setIcon(icon: Painter?) {
        if (icon == this.icon) return
        this.icon = icon
        if (icon == null) {
            windowCalls.setIcon(window, null)
            return
        }
        val pixels = icon.readPixels()
        if (pixels == null) {
            warn("Window: a window icon is read from its image file, so $icon can't be one; use painterResource")
            return
        }
        windowCalls.setIcon(window, pixels)
    }

    /**
     * Ends the lifecycle, so the content's observers see the window go, then disposes the island's
     * composition and the content's before the window, so no node holds a widget Raven deleted.
     */
    fun dispose() {
        host.windows -= this
        // A dialog waiting for an answer gets none: its caller is cancelled.
        dialogRequests.toList().forEach { it.continuation?.cancel() }
        dialogRequests.clear()
        owners.destroy()
        closeIsland()
        composition.dispose()
        navigationEvents.dispose()
        Rwindow_destroy(window)
        selfRef.dispose()
    }

    /** Reports [t], thrown by a callback of the window, to the host's error path. */
    fun reportError(t: Throwable) = host.reportError(t)

    fun requestClose() {
        try {
            onCloseRequest()
        } catch (t: Throwable) {
            host.reportError(t)
        }
    }

    /**
     * Gives the handler what was dropped, copied, as Raven's strings last only for the callback.
     * Returns whether the window takes it: whatever comes to a window with a handler, but a drop
     * that carries nothing.
     */
    fun onDropped(event: RDropEvent): Boolean {
        val handler = onExternalDrop ?: return false
        if (event.phase != R_DROP_DROPPED) return true
        return try {
            val paths = List(event.path_count) { event.paths!![it]!!.toKString() }
            val text = event.text?.toKString()
            val data = when {
                paths.isNotEmpty() -> DragData.FilesList(paths)
                text != null -> DragData.Text(text)
                else -> return false
            }
            handler(data)
            true
        } catch (t: Throwable) {
            host.reportError(t)
            false
        }
    }

    fun onResized(width: Int, height: Int) {
        // A minimised window can be resized to nothing (Win32): its state keeps the size it comes back to.
        if (width <= 0 || height <= 0) return
        try {
            ravenSize = LogicalSize(width, height)
            state.size = ravenSize.toDpSize()
        } catch (t: Throwable) {
            host.reportError(t)
        }
    }

    private fun readSize(): LogicalSize = memScoped {
        val width = alloc<IntVar>()
        val height = alloc<IntVar>()
        Rwindow_get_size(window, width.ptr, height.ptr)
        LogicalSize(width.value, height.value)
    }

    private fun readPosition(): LogicalPoint = memScoped {
        val x = alloc<IntVar>()
        val y = alloc<IntVar>()
        Rwindow_get_position(window, x.ptr, y.ptr)
        LogicalPoint(x.value, y.value)
    }

    private fun readFrameStats(): FrameStats = memScoped {
        val stats = alloc<RFrameStats>()
        Rwindow_get_frame_stats(window, stats.ptr)
        FrameStats(
            layoutMs = stats.layout_ms,
            paintMs = stats.paint_ms,
            renderMs = stats.render_ms,
            widgetCount = stats.widget_count.toInt(),
            primitiveCount = stats.instance_count.toInt(),
            drawCallCount = stats.draw_call_count.toInt(),
            backdropCount = stats.backdrop_count.toInt(),
            paintJobCount = stats.paint_job_count.toInt(),
            frameIndex = stats.frame_index.toLong(),
        )
    }

    private fun readPlacement(): RavenPlacement = when {
        Rwindow_is_picture_in_picture(window) == R_TRUE -> RavenPlacement.PictureInPicture
        Rwindow_is_minimized(window) == R_TRUE -> RavenPlacement.Minimized
        Rwindow_is_maximized(window) == R_TRUE -> RavenPlacement.Maximized
        else -> RavenPlacement.Floating
    }
}

/**
 * A window's island: a composition whose root's widget is only a placeholder, its children going to
 * `Rwindow_set_island` instead. The window then owns the island's widget, and deletes the one it
 * had when another is set, so a removed island isn't taken out of the window: its node is released
 * next, and destroying its widget takes it out.
 */
private class WindowIsland(private val window: Rid, host: RavenHost, parent: CompositionContext) : RootSlot {
    val root = RavenNode(Rwidget_create(R_WIDGET_OVERLAY), ChildKind.Many)
    val composition = Composition(RavenApplier(root, host::onChangesApplied, rootSlot = this), parent)

    override fun attach(node: RavenNode) = Rwindow_set_island(window, node.widget)

    override fun detach(node: RavenNode) = Unit

    /** Disposes the composition, which destroys the island's widget, before the window lets go of it. */
    fun dispose() {
        composition.dispose()
        Rwindow_set_island(window, R_INVALID_ID)
        Rwidget_destroy(root.widget)
    }
}

/**
 * The window calls whose effect a headless Raven doesn't show, or that only a real window system
 * refuses: the tests replace [windowCalls] to see what a window asks for, or to refuse it.
 */
internal open class WindowCalls {
    open fun create(title: String, width: Int, height: Int, flags: UInt): Rid = Rwindow_create(title, width, height, flags)

    open fun setMinSize(window: Rid, width: Int, height: Int) = Rwindow_set_min_size(window, width, height)

    open fun show(window: Rid) = Rwindow_show(window)

    open fun hide(window: Rid) = Rwindow_hide(window)

    open fun focus(window: Rid) = Rwindow_focus(window)

    open fun isActive(window: Rid): Boolean = Rwindow_is_active(window) == R_TRUE

    open fun setPictureInPicture(window: Rid, enabled: Boolean): Boolean =
        Rwindow_set_picture_in_picture(window, if (enabled) R_TRUE else R_FALSE) == R_TRUE

    open fun requestAttention(window: Rid, critical: Boolean): Boolean =
        Rwindow_request_attention(window, if (critical) R_TRUE else R_FALSE) == R_TRUE

    open fun setClearColor(window: Rid, color: Color) = color.toRaven { r, g, b, a -> Rwindow_set_clear_color(window, r, g, b, a) }

    open fun setOpacity(window: Rid, opacity: Float): Boolean = Rwindow_set_opacity(window, opacity) == R_TRUE

    open fun setBackdrop(window: Rid, backdrop: RBackdrop): Boolean = Rwindow_set_backdrop(window, backdrop) == R_TRUE

    open fun setTaskbarProgress(window: Rid, state: RTaskbarProgress, value: Float): Boolean =
        Rwindow_set_taskbar_progress(window, state, value) == R_TRUE

    open fun setTopmost(window: Rid, topmost: Boolean): Boolean = Rwindow_set_topmost(window, if (topmost) R_TRUE else R_FALSE) == R_TRUE

    open fun setTheme(window: Rid, name: String?): Boolean = Rwindow_set_theme(window, name) == R_TRUE

    open fun setBackground(window: Rid, texture: Rid) = Rwindow_set_background(window, texture)

    open fun setTabNavigation(window: Rid, enabled: Boolean) = Rwindow_set_tab_navigation(window, if (enabled) R_TRUE else R_FALSE)

    open fun setOwner(window: Rid, owner: Rid): Boolean = Rwindow_set_owner(window, owner) == R_TRUE

    open fun setPictureInPictureLayout(window: Rid, width: Int, height: Int, corner: RPictureInPictureCorner) =
        Rwindow_set_picture_in_picture_layout(window, width, height, corner)

    open fun beginMove(window: Rid) = Rwindow_begin_move(window)

    open fun beginResize(window: Rid, edge: RWindowEdge) = Rwindow_begin_resize(window, edge)

    open fun setInspector(window: Rid, shown: Boolean) = Rwindow_set_inspector(window, if (shown) R_TRUE else R_FALSE)

    @OptIn(ExperimentalUnsignedTypes::class)
    open fun setIcon(window: Rid, icon: Pixels?) =
        if (icon == null) Rwindow_set_icon(window, null, 0, 0) else Rwindow_set_icon(window, icon.rgba.asUByteArray().refTo(0), icon.width, icon.height)
}

internal var windowCalls: WindowCalls = WindowCalls()

/** A window warning, given each time: through the layout warnings' sink. */
private fun warn(warning: String) = layoutWarningSink(warning)

private enum class RavenPlacement { Floating, Maximized, Minimized, PictureInPicture }

private data class LogicalSize(val width: Int, val height: Int) {
    fun toDpSize() = DpSize(width.dp, height.dp)
}

private data class LogicalPoint(val x: Int, val y: Int) {
    fun toPosition() = WindowPosition(x.dp, y.dp)
}

/** Rounded to whole logical units; [unspecified] for a null or unspecified length. */
private fun Dp?.toUnits(unspecified: Int): Int = if (this != null && isSpecified) value.roundToInt() else unspecified

private const val DEFAULT_WIDTH = 800
private const val DEFAULT_HEIGHT = 600

private fun WindowEdge.toRaven(): RWindowEdge = when (this) {
    WindowEdge.Left -> R_EDGE_LEFT
    WindowEdge.Right -> R_EDGE_RIGHT
    WindowEdge.Top -> R_EDGE_TOP
    WindowEdge.Bottom -> R_EDGE_BOTTOM
    WindowEdge.TopLeft -> R_EDGE_TOP_LEFT
    WindowEdge.TopRight -> R_EDGE_TOP_RIGHT
    WindowEdge.BottomLeft -> R_EDGE_BOTTOM_LEFT
    WindowEdge.BottomRight -> R_EDGE_BOTTOM_RIGHT
}

private fun Backdrop.toRaven(): RBackdrop = when (this) {
    Backdrop.None -> R_BACKDROP_NONE
    Backdrop.Transparent -> R_BACKDROP_TRANSPARENT
    Backdrop.Blur -> R_BACKDROP_BLUR
    Backdrop.Acrylic -> R_BACKDROP_ACRYLIC
    Backdrop.Mica -> R_BACKDROP_MICA
}

private fun RBackdrop.toBackdrop(): Backdrop = when (this) {
    R_BACKDROP_TRANSPARENT -> Backdrop.Transparent
    R_BACKDROP_BLUR -> Backdrop.Blur
    R_BACKDROP_ACRYLIC -> Backdrop.Acrylic
    R_BACKDROP_MICA -> Backdrop.Mica
    else -> Backdrop.None
}

private val onClose = staticCFunction { _: Rid, userData: COpaquePointer? ->
    userData!!.asStableRef<RavenWindow>().get().requestClose()
    R_FALSE
}

private val onDrop = staticCFunction { _: Rid, event: CPointer<RDropEvent>?, userData: COpaquePointer? ->
    if (userData!!.asStableRef<RavenWindow>().get().onDropped(event!!.pointed)) R_TRUE else R_FALSE
}

private val onResize = staticCFunction { _: Rid, width: Int, height: Int, userData: COpaquePointer? ->
    userData!!.asStableRef<RavenWindow>().get().onResized(width, height)
}
