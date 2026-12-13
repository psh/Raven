package raven.compose.ui.test

import raven.cinterop.R_INVALID_ID
import raven.cinterop.Rwindow_get_at
import raven.cinterop.Rwindow_get_count
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toCValues
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_close
import raven.cinterop.Rwindow_get_title
import raven.cinterop.Rwindow_inject_drop
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenNode
import raven.compose.ui.input.key.Key
import raven.compose.ui.input.key.KeyShortcut
import raven.native.toRavenString
import kotlin.test.fail

/**
 * The finders, searching some of the UI: every window for the test, one window for an
 * [onWindow][RavenTestScope.onWindow], the top dialog or popup for [onDialog][WindowActions.onDialog]
 * and [onPopup][WindowActions.onPopup].
 */
public abstract class NodeFinders internal constructor() {
    internal abstract val test: RavenTestScope

    /** The roots searched, found again at each use; a [kotlin.test] failure when there are none to search. */
    internal abstract fun searchRoots(): List<RavenNode>

    /** Which nodes under the roots count, found again at each use: a window's only those in it. */
    internal open fun nodeFilter(): (RavenNode) -> Boolean = { true }

    /** The one node [matcher] accepts. */
    public fun onNode(matcher: NodeMatcher): NodeInteraction = NodeInteraction(test, matcher, roots = ::searchRoots, accepts = ::nodeFilter)

    /** Every node [matcher] accepts, in the order of the windows' trees. */
    public fun onAllNodes(matcher: NodeMatcher): NodeInteractionCollection = NodeInteractionCollection(test, matcher, ::searchRoots, ::nodeFilter)

    /** The Text or the menu item showing [text], or a part of it with [substring]. */
    public fun onNodeWithText(text: String, substring: Boolean = false): NodeInteraction = onNode(hasText(text, substring))

    public fun onAllNodesWithText(text: String, substring: Boolean = false): NodeInteractionCollection = onAllNodes(hasText(text, substring))

    /** The node tagged [tag] with `Modifier.testTag`. */
    public fun onNodeWithTag(tag: String): NodeInteraction = onNode(hasTestTag(tag))

    public fun onAllNodesWithTag(tag: String): NodeInteractionCollection = onAllNodes(hasTestTag(tag))

    /**
     * The widget whose accessible name is [description]. Raven names a widget after its text when
     * nothing else names it, so Texts are left out: [onNodeWithText] finds them.
     */
    public fun onNodeWithContentDescription(description: String, substring: Boolean = false): NodeInteraction =
        onNode(hasContentDescription(description, substring))

    public fun onAllNodesWithContentDescription(description: String, substring: Boolean = false): NodeInteractionCollection =
        onAllNodes(hasContentDescription(description, substring))
}

/** What is done to a window, as the user would: the test's one window, or an [onWindow][RavenTestScope.onWindow]'s. */
public abstract class WindowActions internal constructor() : NodeFinders() {
    /** The window acted on, found again at each use. */
    internal abstract fun targetWindow(): Rid

    /** Whether a root (a window's, its island's, a dialog's or a popup's) is of this scope. */
    internal abstract fun owns(root: RavenNode): Boolean

    /**
     * Presses and releases [key] in the window, with the modifier keys given held, as the user
     * would: it goes to the focused widget, or to the window when nothing has the focus.
     */
    public fun pressKey(key: Key, ctrl: Boolean = false, shift: Boolean = false, alt: Boolean = false, meta: Boolean = false) {
        test.waitForIdle()
        val window = targetWindow()
        injectKey(window, KeyShortcut(key, ctrl, shift, alt, meta))
    }

    /** Presses and releases [shortcut] in the window, as [pressKey] does. */
    public fun pressKey(shortcut: KeyShortcut): Unit = pressKey(shortcut.key, shortcut.ctrl, shortcut.shift, shortcut.alt, shortcut.meta)

    /**
     * Clicks the entry showing [text] in the menu open on top of the window, as the user would: a
     * menu the app built from data, such as a `ContextMenuArea`'s, which no finder sees. Fails
     * when no menu is open, or it has no such entry.
     */
    public fun clickOpenMenuItem(text: String) {
        test.waitForIdle()
        val window = targetWindow()
        reported { clickOpenMenuItem(window, text) }
    }

    /** How many menus are open on top of the window now. */
    public fun openMenuCount(): Int {
        test.waitForIdle()
        return openMenus(targetWindow()).size
    }

    /**
     * Drops [paths] and [text] on the window from another application, at its centre, as the user
     * would, and returns whether the window took them: see `Window(onExternalDrop)`.
     */
    public fun performExternalDrop(paths: List<String> = emptyList(), text: String? = null): Boolean {
        test.waitForIdle()
        val window = targetWindow()
        val rect = widgetRect(windowRoot(window).widget)
        return memScoped {
            val cPaths = paths.map { it.cstr.ptr }.toCValues()
            Rwindow_inject_drop(window, rect.x + rect.width / 2, rect.y + rect.height / 2, cPaths, paths.size, text)
        } == R_TRUE
    }

    /** Drives the mouse over the window's content with [block], relative to its top left, then waits until the UI is idle. */
    public fun performMouseInput(block: MouseInjectionScope.() -> Unit) {
        test.waitForIdle()
        val root = windowRoot(targetWindow())
        reported { MouseInjectionScope(test, root.widget).block() }
        test.waitForIdle()
    }

    /** The top dialog open in the window (or any window, for the test): its finders and [DialogInteraction.performDismiss]. */
    public fun onDialog(): DialogInteraction = DialogInteraction(test) {
        val dialogs = test.host.dialogRoots.filter { it !in test.host.popupRoots && owns(it) }
        dialogs.lastOrNull() ?: fail("no dialog is open")
    }

    /** The top `Popup` shown in the window (or any window, for the test): its finders and dismissal. */
    public fun onPopup(): PopupInteraction = PopupInteraction(test) {
        test.host.popupRoots.lastOrNull { owns(it) } ?: fail("no popup is open")
    }

    /** The window's root, or for a window that is no `Window`, the first node in it. */
    private fun windowRoot(window: Rid): RavenNode =
        test.host.windowRoots.firstOrNull { Rwidget_get_window(it.widget) == window }
            ?: searchRoots().firstOrNull { Rwidget_get_window(it.widget) == window }
            ?: fail("the window is closed")
}

/**
 * One window of several, found again at each use by its title or by its place among those open
 * (`onWindow`): its finders, limited to it (its island, dialogs and popups included), and its
 * actions. Found by title, it may be a window that is no `Window` of the app: a dock panel's
 * floating window, whose nodes are the panel's.
 */
public class WindowInteraction internal constructor(
    override val test: RavenTestScope,
    private val description: String,
    private val find: () -> List<Rid>,
) : WindowActions() {
    private fun window(): Rid {
        test.waitForIdle()
        val found = find()
        return when (found.size) {
            0 -> fail("no window $description")
            1 -> found.single()
            else -> fail("${found.size} windows $description, expected one")
        }
    }

    override fun targetWindow(): Rid = window()

    override fun owns(root: RavenNode): Boolean = Rwidget_get_window(root.widget) == targetWindow()

    /** The highest nodes in the window: its roots, or the nodes of a panel floating in it, whose parents are in another. */
    override fun searchRoots(): List<RavenNode> {
        val window = targetWindow()
        val found = mutableListOf<RavenNode>()
        fun visit(node: RavenNode) {
            if (Rwidget_get_window(node.widget) == window) found += node else node.children.forEach(::visit)
        }
        test.host.allRoots.forEach(::visit)
        return found
    }

    /** A panel floated out stays in its home window's tree: only the nodes whose widgets are in this window count. */
    override fun nodeFilter(): (RavenNode) -> Boolean {
        val window = targetWindow()
        return { Rwidget_get_window(it.widget) == window }
    }

    public fun assertExists(): WindowInteraction = apply { window() }

    public fun assertDoesNotExist(): WindowInteraction = apply {
        test.waitForIdle()
        val found = find()
        if (found.isNotEmpty()) fail("${found.size} windows $description, expected none")
    }

    /** Fails unless the window's title is [expected]. */
    public fun assertTitleEquals(expected: String): WindowInteraction = apply {
        val title = windowTitle(targetWindow())
        if (title != expected) fail("the window $description is titled \"$title\", expected \"$expected\"")
    }

    /**
     * Asks to close the window, as its close button does (`Rwindow_close`): a `Window`'s
     * `onCloseRequest` is called, and the window closes when the app stops composing it.
     */
    public fun performClose(): WindowInteraction = apply {
        Rwindow_close(targetWindow())
        test.waitForIdle()
    }
}

/** The top dialog open: its finders, limited to it, and [performDismiss]. */
public class DialogInteraction internal constructor(
    override val test: RavenTestScope,
    private val find: () -> RavenNode,
) : NodeFinders() {
    override fun searchRoots(): List<RavenNode> {
        test.waitForIdle()
        return listOf(find())
    }

    public fun assertExists(): DialogInteraction = apply { searchRoots() }

    /** Presses Escape in the dialog, as the user would to dismiss it. */
    public fun performDismiss(): DialogInteraction = apply {
        val root = searchRoots().single()
        injectKey(Rwidget_get_window(root.widget), KeyShortcut(Key.Escape))
        test.waitForIdle()
    }
}

/** The top `Popup` shown: its finders, limited to it, and its dismissal by Escape or a click outside it. */
public class PopupInteraction internal constructor(
    override val test: RavenTestScope,
    private val find: () -> RavenNode,
) : NodeFinders() {
    override fun searchRoots(): List<RavenNode> {
        test.waitForIdle()
        return listOf(find())
    }

    public fun assertExists(): PopupInteraction = apply { searchRoots() }

    /** Presses Escape in the popup's window, as the user would to dismiss it. */
    public fun performDismiss(): PopupInteraction = apply {
        val root = searchRoots().single()
        injectKey(Rwidget_get_window(root.widget), KeyShortcut(Key.Escape))
        test.waitForIdle()
    }

    /** Clicks the window where the popup isn't: in a corner of the window's content away from it. */
    public fun performClickOutside(): PopupInteraction = apply {
        val root = searchRoots().single()
        val window = Rwidget_get_window(root.widget)
        val popup = widgetRect(root.widget)
        val content = widgetRect(test.host.windowRoots.first { Rwidget_get_window(it.widget) == window }.widget)
        val corners = listOf(
            content.x + 2f to content.y + 2f,
            content.x + content.width - 2f to content.y + content.height - 2f,
            content.x + 2f to content.y + content.height - 2f,
            content.x + content.width - 2f to content.y + 2f,
        )
        val (x, y) = corners.firstOrNull { (x, y) -> x !in popup.x..(popup.x + popup.width) || y !in popup.y..(popup.y + popup.height) }
            ?: fail("the popup covers the window")
        Rwindow_inject_mouse_move(window, x, y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        test.waitForIdle()
    }
}

/** Every Raven window open, in Raven's order: the app's `Window`s and any other (a floating panel's). */
internal fun ravenWindows(): List<Rid> = List(Rwindow_get_count()) { Rwindow_get_at(it) }.filter { it != R_INVALID_ID }

/** A window's title, as Raven has it. */
@InternalComposeRavenApi
public fun windowTitle(window: Rid): String = Rwindow_get_title(window).toRavenString()
