package raven.compose.ui.platform

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * What a window's content can ask of its window, beside what its `WindowState` holds. Compose
 * Desktop does these through AWT's window; compose-raven has none, so they are here, as
 * [LocalWindowInfo] is for what the content can know.
 */
public interface WindowController {
    /**
     * Brings the window in front of the others with the keyboard focus, and makes the application
     * the active one (`Rwindow_focus`): for a window the user just asked for, such as one opened
     * from a tray icon. A window composed with `visible = false` stays hidden, and nothing happens.
     */
    public fun toFront()

    /**
     * Asks the user to look at the window when it isn't the active one
     * (`Rwindow_request_attention`): its task bar button flashes on Windows, its Dock icon bounces
     * on macOS, it is marked urgent on Linux. [critical] keeps asking until the user comes to the
     * window; otherwise it asks a few times. Nothing happens when the window is the active one.
     * Returns false when the window system can't ask.
     */
    public fun requestAttention(critical: Boolean = false): Boolean

    /**
     * Moves the window with the pointer until the left button is released (`Rwindow_begin_move`),
     * for a custom header's own gesture. Call it while the button is held, from a press. The widget
     * doesn't receive the release. `WindowDraggableArea` does this by itself.
     */
    public fun beginMove()

    /** Resizes the window from [edge] with the pointer until the left button is released, as [beginMove] moves it. */
    public fun beginResize(edge: WindowEdge)

    /**
     * Raven's inspector of the window, a debugging aid: a window beside it with its widgets as a
     * tree, the selected one's type, place, size and style, and what the last frame cost. Closing
     * it hides it; nothing else opens it.
     */
    public var isInspectorShown: Boolean

    /**
     * Ends the drag and drop under way in the window without a drop (`Rdrag_cancel`), as Escape
     * does: the target under the pointer is told it left, and the source's
     * `onTransferCompleted` gets null. For data that went stale while it was dragged. Nothing
     * happens when there is none.
     */
    public fun cancelDragAndDrop()
}

/** An edge or corner of a window, for [WindowController.beginResize]. */
public enum class WindowEdge { Left, Right, Top, Bottom, TopLeft, TopRight, BottomLeft, BottomRight }

/** The [WindowController] of the window the content is in. */
public val LocalWindowController: ProvidableCompositionLocal<WindowController> = staticCompositionLocalOf { error("no Window") }
