@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.ui

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.staticCFunction
import raven.cinterop.Raction_bind
import raven.cinterop.Rid
import raven.cinterop.Rtimeline_set_activated_callback
import raven.cinterop.Rtimeline_set_changed_callback
import raven.cinterop.Rtimeline_set_removed_callback
import raven.cinterop.Rtimeline_set_selection_callback
import raven.cinterop.Rtimeline_set_time_callback
import raven.cinterop.Rwidget_get_user_handle
import raven.cinterop.Rwidget_set_action

// The timeline's event kinds. Raven names tracks and items by integers.

/** The action every timeline fires once per gesture (a drag released, a delete, a header toggle). */
private const val TIMELINE_GESTURE_ACTION = "compose-raven.timeline.gesture"

/** The playhead moved: scrubbed by the user, or playing. */
@InternalComposeRavenApi
public val TimelineTimeChanged: Event<(seconds: Double) -> Unit> = Event { widget, userData ->
    Rtimeline_set_time_callback(widget, onTimelineTime, userData)
}

/** The user moved, stretched or retimed an item, as it happens: reported once the gesture ends. */
@InternalComposeRavenApi
public val TimelineItemChanged: Event<(item: Int) -> Unit> = Event { widget, userData ->
    Rtimeline_set_changed_callback(widget, onTimelineChanged, userData)
}

/**
 * A gesture ended (Raven's action for the widget, fired once per gesture): what it changed is
 * reported, and the model shown again once the app has answered.
 */
@InternalComposeRavenApi
public val TimelineGestureEnded: Event<() -> Unit> = Event(marks = WidgetModelShown) { widget, _ ->
    // One action for every timeline: the sender names the widget, whose user handle is its node.
    Raction_bind(TIMELINE_GESTURE_ACTION, onTimelineGesture, null)
    Rwidget_set_action(widget, TIMELINE_GESTURE_ACTION)
}

/** The selection changed: the item just clicked, or 0. */
@InternalComposeRavenApi
public val TimelineSelectionChanged: Event<(item: Int) -> Unit> = Event(marks = WidgetModelShown) { widget, userData ->
    Rtimeline_set_selection_callback(widget, onTimelineSelection, userData)
}

/** An item was double-clicked. */
@InternalComposeRavenApi
public val TimelineActivated: Event<(item: Int) -> Unit> = Event { widget, userData ->
    Rtimeline_set_activated_callback(widget, onTimelineActivated, userData)
}

/** The user is deleting an item (the Delete key), before Raven removes it. Registered only while listened to. */
@InternalComposeRavenApi
public val TimelineRemoved: Event<(item: Int) -> Unit> = Event(
    marks = WidgetModelShown,
    unregisterCallback = { Rtimeline_set_removed_callback(it, null, null) },
) { widget, userData -> Rtimeline_set_removed_callback(widget, onTimelineRemoved, userData) }

private val onTimelineTime = staticCFunction { _: Rid, seconds: Double, userData: COpaquePointer? ->
    dispatchEvent(userData, TimelineTimeChanged) { it(seconds) }
}

private val onTimelineChanged = staticCFunction { _: Rid, item: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, TimelineItemChanged) { it(item) }
}

private val onTimelineGesture = staticCFunction { sender: Rid, _: CPointer<ByteVar>?, _: COpaquePointer? ->
    Rwidget_get_user_handle(sender)?.let { node -> dispatchEvent(node, TimelineGestureEnded) { it() } }
    Unit
}

private val onTimelineSelection = staticCFunction { _: Rid, item: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, TimelineSelectionChanged) { it(item) }
}

private val onTimelineActivated = staticCFunction { _: Rid, item: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, TimelineActivated) { it(item) }
}

private val onTimelineRemoved = staticCFunction { _: Rid, item: Int, userData: COpaquePointer? ->
    dispatchEvent(userData, TimelineRemoved) { it(item) }
}
