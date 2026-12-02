@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui.draganddrop

import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.StableRef
import kotlinx.cinterop.asStableRef
import kotlinx.cinterop.get
import kotlinx.cinterop.pointed
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toKString
import raven.cinterop.RDragOperation
import raven.cinterop.RDropEvent
import raven.cinterop.R_DRAG_OPERATION_COPY
import raven.cinterop.R_DRAG_OPERATION_LINK
import raven.cinterop.R_DRAG_OPERATION_MOVE
import raven.cinterop.R_DROP_DROPPED
import raven.cinterop.R_DROP_ENTER
import raven.cinterop.R_DROP_LEAVE
import raven.cinterop.R_DROP_MOVE
import raven.cinterop.R_FALSE
import raven.cinterop.R_TRUE
import raven.cinterop.Rdrag_begin
import raven.cinterop.Rdrag_set_finished_callback
import raven.cinterop.Rdrag_set_operations
import raven.cinterop.Rid
import raven.cinterop.Rwidget_set_drop_callback
import raven.cinterop.Rwidget_set_hit_testable
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.RavenHost
import raven.compose.ui.WidgetAttachedElement
import raven.compose.ui.geometry.Offset

// Drag and drop (section 7): transfers inside the app over Rdrag_begin, and drops on widgets from
// it and from other applications, over Rwidget_set_drop_callback.

/** What a drop did, as Compose Desktop's `DragAndDropTransferAction`. */
public enum class DragAndDropTransferAction { Copy, Move, Link }

/** What a transfer carries. */
public sealed interface DragContent {
    /** Text (Raven's drag type `text/plain`, which its text widgets drag and take too). */
    public data class Text(val text: String) : DragContent

    /** Files and folders, as paths. */
    public data class Files(val paths: List<String>) : DragContent

    /**
     * A value of the app, which never leaves it: compose-raven keeps it while Raven carries
     * [type], which drop targets tell transfers apart by, and a token.
     */
    public data class App(val value: Any, val type: String) : DragContent
}

/**
 * A transfer a `dragAndDropSource` starts, as Compose's `DragAndDropTransferData`: its [content],
 * the [label] that follows the pointer (by default made from the content), the [allowedActions],
 * and [onTransferCompleted], called once with what was done, or null when nothing took it or the
 * transfer was cancelled (Escape).
 */
public class DragAndDropTransferData(
    public val content: DragContent,
    public val label: String? = null,
    public val allowedActions: Set<DragAndDropTransferAction> = setOf(DragAndDropTransferAction.Move, DragAndDropTransferAction.Copy),
    public val onTransferCompleted: (DragAndDropTransferAction?) -> Unit = { },
)

/**
 * A transfer over a drop target, as Compose's `DragAndDropEvent`: the pointer's [position] in the
 * target, the [content] (null while a drag from another application hovers: its files or text are
 * only known when dropped), and the [action] a drop there would be.
 */
public class DragAndDropEvent internal constructor(
    public val position: Offset,
    public val content: DragContent?,
    public val action: DragAndDropTransferAction?,
)

/** What a `dragAndDropTarget` does with the transfers that come over it, as Compose's `DragAndDropTarget`. */
public interface DragAndDropTarget {
    /** A transfer was dropped on the target; returns whether it took it. */
    public fun onDrop(event: DragAndDropEvent): Boolean

    /** A transfer the target accepts came over it. */
    public fun onEntered(event: DragAndDropEvent) {}

    /** It moved over the target. */
    public fun onMoved(event: DragAndDropEvent) {}

    /** It left the target without being dropped. */
    public fun onExited(event: DragAndDropEvent) {}
}

/** Raven's drag type of files a transfer carries. */
private const val FILES_TYPE = "compose-raven/files"
private const val TEXT_TYPE = "text/plain"

/** The values of the app's transfers under way, by the token Raven carries. */
private val appValues = HashMap<String, Any>()
private var nextToken = 0L

/** A transfer under way: what its source is told when it ends. */
private class Transfer(val data: DragAndDropTransferData, val token: String?)

/**
 * Starts [data] dragging from [widget], as `dragAndDropSource` does once its gesture is sure:
 * `Rdrag_begin` with Raven's type and data for the content, its allowed operations, and its end
 * told to [DragAndDropTransferData.onTransferCompleted]. Returns false when Raven couldn't start it.
 */
@InternalComposeRavenApi
public fun startTransfer(widget: Rid, data: DragAndDropTransferData): Boolean {
    var token: String? = null
    val (type, payload) = when (val content = data.content) {
        is DragContent.Text -> TEXT_TYPE to content.text
        is DragContent.Files -> FILES_TYPE to content.paths.joinToString("\n")
        is DragContent.App -> {
            token = "compose-raven-${nextToken++}"
            appValues[token] = content.value
            content.type to token
        }
    }
    if (Rdrag_begin(widget, type, payload, data.label ?: defaultLabel(data.content)) != R_TRUE) {
        token?.let { appValues -= it }
        return false
    }
    var operations = 0u
    if (DragAndDropTransferAction.Copy in data.allowedActions) operations = operations or R_DRAG_OPERATION_COPY
    if (DragAndDropTransferAction.Move in data.allowedActions) operations = operations or R_DRAG_OPERATION_MOVE
    if (DragAndDropTransferAction.Link in data.allowedActions) operations = operations or R_DRAG_OPERATION_LINK
    Rdrag_set_operations(operations)
    Rdrag_set_finished_callback(onTransferFinished, StableRef.create(Transfer(data, token)).asCPointer())
    return true
}

private fun defaultLabel(content: DragContent): String = when (content) {
    is DragContent.Text -> content.text.lineSequence().first().let { if (it.length > 40) it.take(39) + "…" else it }
    is DragContent.Files -> if (content.paths.size == 1) content.paths[0].substringAfterLast('/') else "${content.paths.size} files"
    is DragContent.App -> content.value.toString()
}

private fun RDragOperation.toAction(): DragAndDropTransferAction? = when (this) {
    R_DRAG_OPERATION_COPY -> DragAndDropTransferAction.Copy
    R_DRAG_OPERATION_MOVE -> DragAndDropTransferAction.Move
    R_DRAG_OPERATION_LINK -> DragAndDropTransferAction.Link
    else -> null
}

private val onTransferFinished = staticCFunction { _: Rid, operation: RDragOperation, userData: COpaquePointer? ->
    val ref = userData!!.asStableRef<Transfer>()
    val transfer = ref.get()
    ref.dispose()
    transfer.token?.let { appValues -= it }
    try {
        transfer.data.onTransferCompleted(operation.toAction())
    } catch (t: Throwable) {
        RavenHost.running?.reportError(t)
    }
    Unit
}

/** The widgets that start drags of their own (TreeView, TileView), with what their drag's data stands for. */
private val widgetSources = HashMap<Rid, Pair<String, (String) -> DragContent?>>()

/**
 * Tells what the drags [widget] starts by itself, of Raven's [type], carry: [toContent] makes the
 * content of a drag's data (a tree's item handles, a tile view's indices). Until [unregisterDragSource].
 */
@InternalComposeRavenApi
public fun registerDragSource(widget: Rid, type: String, toContent: (String) -> DragContent?) {
    widgetSources[widget] = type to toContent
}

@InternalComposeRavenApi
public fun unregisterDragSource(widget: Rid) {
    widgetSources -= widget
}

/** What a drop event carries: the app's own transfer from its type and data, or files and text from another application. */
private fun RDropEvent.content(): DragContent? {
    val type = drag_type?.toKString()
    val data = text?.toKString()
    widgetSources[drag_source]?.let { (sourceType, toContent) -> if (sourceType == type) return toContent(data.orEmpty()) }
    if (type != null) {
        return when (type) {
            TEXT_TYPE -> DragContent.Text(data.orEmpty())
            FILES_TYPE -> DragContent.Files(data.orEmpty().split('\n').filter { it.isNotEmpty() })
            else -> data?.let { appValues[it] }?.let { DragContent.App(it, type) }
        }
    }
    if (phase != R_DROP_DROPPED) return null
    val files = List(path_count) { paths!![it]!!.toKString() }
    return when {
        files.isNotEmpty() -> DragContent.Files(files)
        data != null -> DragContent.Text(data)
        else -> null
    }
}

/** A drop target on a widget: [shouldStart] asked as a transfer comes over it, [target] told the rest. */
@InternalComposeRavenApi
public class DragAndDropTargetElement(
    private val shouldStart: (DragAndDropEvent) -> Boolean,
    private val target: DragAndDropTarget,
) : WidgetAttachedElement {
    private val refs = HashMap<Rid, StableRef<DropTargetState>>()

    override fun attach(widget: Rid) {
        val ref = StableRef.create(DropTargetState(shouldStart, target))
        refs[widget] = ref
        Rwidget_set_drop_callback(widget, onWidgetDrop, ref.asCPointer())
        // Panels let the pointer through: a drop target takes it, as an input handler does. Raven has
        // no getter for it, so the widget keeps taking it once the target leaves its chain.
        Rwidget_set_hit_testable(widget, R_TRUE)
    }

    override fun detach(widget: Rid) {
        Rwidget_set_drop_callback(widget, null, null)
        refs.remove(widget)?.dispose()
    }
}

/** One target's handling, as Raven calls it. */
private class DropTargetState(val shouldStart: (DragAndDropEvent) -> Boolean, val target: DragAndDropTarget) {
    // Whether the transfer over the target now was accepted there.
    private var accepted = false

    fun onEvent(raw: RDropEvent): Boolean {
        val event = DragAndDropEvent(Offset(raw.local_x, raw.local_y), raw.content(), raw.operation.toAction())
        return when (raw.phase) {
            R_DROP_ENTER -> {
                accepted = shouldStart(event)
                if (accepted) target.onEntered(event)
                accepted
            }
            R_DROP_MOVE -> {
                if (accepted) target.onMoved(event)
                accepted
            }
            R_DROP_LEAVE -> {
                if (accepted) target.onExited(event)
                accepted = false
                false
            }
            else -> {
                // (some window systems only tell of the drop)
                val taken = (accepted || shouldStart(event)) && target.onDrop(event)
                accepted = false
                taken
            }
        }
    }
}

private val onWidgetDrop = staticCFunction { _: Rid, event: CPointer<RDropEvent>?, userData: COpaquePointer? ->
    try {
        if (userData!!.asStableRef<DropTargetState>().get().onEvent(event!!.pointed)) R_TRUE else R_FALSE
    } catch (t: Throwable) {
        RavenHost.running?.reportError(t)
        R_FALSE
    }
}
