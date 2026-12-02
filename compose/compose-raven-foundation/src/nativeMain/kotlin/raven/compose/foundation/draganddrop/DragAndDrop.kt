@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation.draganddrop

import raven.compose.ui.input.pointer.PointerType
import raven.cinterop.R_TOUCH_LONG_PRESS_DRAG
import raven.cinterop.Rwidget_set_touch_long_press
import raven.compose.foundation.gestures.awaitPrimaryDown
import raven.compose.foundation.gestures.awaitTouchSlop
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.Modifier
import raven.compose.ui.draganddrop.DragAndDropEvent
import raven.compose.ui.draganddrop.DragAndDropTarget
import raven.compose.ui.draganddrop.DragAndDropTargetElement
import raven.compose.ui.draganddrop.DragAndDropTransferData
import raven.compose.ui.draganddrop.startTransfer
import raven.compose.ui.geometry.Offset
import raven.compose.ui.input.pointer.PointerInputScope
import raven.compose.ui.input.pointer.SuspendingPointerInputElement
import raven.compose.ui.input.pointer.claimPointer
import raven.compose.ui.input.pointer.currentElement
import raven.compose.ui.input.pointer.widget

/**
 * Makes the widget a drag-and-drop source, as Compose's `dragAndDropSource` in its newer form, with
 * its gesture built in: a drag of the primary button past the touch slop claims the pointer and
 * starts the transfer [transferData] gives for where the press was; null means nothing to drag
 * there. Raven then carries it, its label following the pointer, to the drop targets of the app.
 */
public fun Modifier.dragAndDropSource(transferData: (Offset) -> DragAndDropTransferData?): Modifier =
    this then DragAndDropSourceElement(transferData)

private class DragAndDropSourceElement(val transferData: (Offset) -> DragAndDropTransferData?) : SuspendingPointerInputElement() {
    override val keys: List<Any?> = emptyList()
    override val block: suspend PointerInputScope.() -> Unit = { transfers() }
}

private suspend fun PointerInputScope.transfers() {
    val widget = widget
    // A finger's long press holds the button for a drag: a swipe still scrolls, a tap still clicks.
    Rwidget_set_touch_long_press(widget, R_TOUCH_LONG_PRESS_DRAG)
    awaitPointerEventScope {
        while (true) {
            // A press another gesture (a child's tap) consumed can still start a transfer.
            val down = awaitPrimaryDown(requireUnconsumed = false)
            // With a finger, only its long press starts a transfer, not a drag Raven made of a swipe.
            if (down.type == PointerType.Touch && !currentEvent.longPress) continue
            val past = awaitTouchSlop(down, null) { change, _ -> change.consume() } ?: continue
            val data = (currentElement as DragAndDropSourceElement).transferData(down.position) ?: continue
            past.consume()
            claimPointer()
            // Raven holds the pointer from here until the drop: this gesture sees nothing more of it.
            startTransfer(widget, data)
        }
    }
}

/**
 * Makes the widget a drop target, as Compose's `dragAndDropTarget`: [shouldStartDragAndDrop] is asked
 * as a transfer comes over it, and false refuses it there; [target] is then told it entered, moved,
 * left or was dropped. Transfers from this app and files or text from other applications reach it;
 * `Window(onExternalDrop)` takes what no widget does.
 */
public fun Modifier.dragAndDropTarget(
    shouldStartDragAndDrop: (startEvent: DragAndDropEvent) -> Boolean,
    target: DragAndDropTarget,
): Modifier = this then DragAndDropTargetElement(shouldStartDragAndDrop, target)
