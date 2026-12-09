@file:OptIn(InternalComposeRavenApi::class)

package raven.compose.foundation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.COpaquePointer
import kotlinx.cinterop.staticCFunction
import kotlinx.cinterop.toKString
import raven.cinterop.RNotificationEvent
import raven.cinterop.RNotificationFeature
import raven.cinterop.RNotificationUrgency
import raven.cinterop.R_FALSE
import raven.cinterop.R_NOTIFICATION_ACTION_INVOKED
import raven.cinterop.R_NOTIFICATION_ACTIVATED
import raven.cinterop.R_NOTIFICATION_CRITICAL
import raven.cinterop.R_NOTIFICATION_FEATURE_ACTIONS
import raven.cinterop.R_NOTIFICATION_FEATURE_ACTIVATED
import raven.cinterop.R_NOTIFICATION_FEATURE_CLOSE
import raven.cinterop.R_NOTIFICATION_FEATURE_DISMISSED
import raven.cinterop.R_NOTIFICATION_FEATURE_ICON
import raven.cinterop.R_NOTIFICATION_FEATURE_REPLACE
import raven.cinterop.R_NOTIFICATION_LOW
import raven.cinterop.R_NOTIFICATION_NORMAL
import raven.cinterop.R_TRUE
import raven.cinterop.Ris_ui_thread
import raven.cinterop.Rnotification_is_supported
import raven.cinterop.Rnotification_set_bring_to_front
import raven.cinterop.Rnotification_set_callback
import raven.cinterop.Rnotification_set_fallback
import raven.cinterop.Rnotification_supports
import raven.compose.ui.InternalComposeRavenApi
import raven.compose.ui.rememberPerHost
import raven.compose.ui.runningRavenHost

/**
 * A notification of the system, sent with [TrayState.sendNotification] or
 * [raven.compose.ui.ApplicationScope.sendNotification]: its [title], its [message], and how much
 * its [type] asks for attention.
 *
 * [tag] names it: sent again with the same tag, it replaces the one still shown, and
 * [Notifications.close] takes it away. [icon] is an image file shown beside the text (PNG, JPEG,
 * SVG: what Raven reads). [actions] are up to three buttons. What the system shows of them,
 * [Notifications.supports] tells.
 */
public class Notification(
    public val title: String,
    public val message: String,
    public val type: Type = Type.None,
    public val tag: String? = null,
    public val icon: String? = null,
    public val actions: List<NotificationAction> = emptyList(),
) {
    init {
        require(title.isNotEmpty() || message.isNotEmpty()) { "Notification: a notification needs a title or a message" }
        require(actions.size <= 3) { "Notification: up to 3 actions, not ${actions.size}" }
        require(actions.map { it.id }.toSet().size == actions.size) { "Notification: two actions have the same id" }
    }

    /** How much a notification asks for attention: [None] may go quietly to the list of notifications, [Error] stays until dismissed where the system allows it. */
    public enum class Type(internal val urgency: RNotificationUrgency) {
        None(R_NOTIFICATION_LOW),
        Info(R_NOTIFICATION_NORMAL),
        Warning(R_NOTIFICATION_NORMAL),
        Error(R_NOTIFICATION_CRITICAL),
    }

    override fun equals(other: Any?): Boolean =
        other is Notification && other.title == title && other.message == message && other.type == type &&
            other.tag == tag && other.icon == icon && other.actions == actions

    override fun hashCode(): Int =
        ((((title.hashCode() * 31 + message.hashCode()) * 31 + type.hashCode()) * 31 + tag.hashCode()) * 31 + icon.hashCode()) * 31 +
            actions.hashCode()

    override fun toString(): String = "Notification($title, $message, $type${tag?.let { ", tag $it" } ?: ""})"
}

/** A button of a [Notification]: [id] is what [NotificationEvent.ActionClicked] gives back, [label] what the user reads. */
public data class NotificationAction(val id: String, val label: String) {
    init {
        require(id.isNotEmpty() && id != "default") { "NotificationAction: an id is not empty and not \"default\"" }
        require(label.isNotEmpty()) { "NotificationAction: an action needs a label" }
    }
}

/** What the user did with a notification, told to the `onEvent` it was sent with. */
public sealed interface NotificationEvent {
    /** The notification itself was clicked; its window came to the front first, unless [Notifications.bringWindowToFront] is off. */
    public data object Clicked : NotificationEvent

    /** The button of [id] was clicked. */
    public data class ActionClicked(val id: String) : NotificationEvent

    /** It went without a click: closed by the user, or timed out, where the system tells. */
    public data object Dismissed : NotificationEvent
}

/** What the notifications of the system can do here ([Notifications.supports]). */
public enum class NotificationFeature(internal val raven: RNotificationFeature) {
    /** [Notification.actions] as buttons. */
    Actions(R_NOTIFICATION_FEATURE_ACTIONS),

    /** A notification sent again with the same tag replaces the first. */
    Replace(R_NOTIFICATION_FEATURE_REPLACE),

    /** [Notifications.close] takes one away. */
    Close(R_NOTIFICATION_FEATURE_CLOSE),

    /** [Notification.icon]. */
    Icon(R_NOTIFICATION_FEATURE_ICON),

    /** [NotificationEvent.Clicked] is told. */
    Clicked(R_NOTIFICATION_FEATURE_ACTIVATED),

    /** [NotificationEvent.Dismissed] is told. */
    Dismissed(R_NOTIFICATION_FEATURE_DISMISSED),
}

/**
 * The app's notifications, beyond sending them: what the system shows, taking one away, and what
 * a click does. On Raven's UI thread. Where the system shows none (headless, an executable outside
 * a bundle on macOS, no notification server), a notification goes to a [SnackbarHost] with
 * `showsNotifications`, or else a [NotificationFallback], and is told the same events from there.
 */
public object Notifications {
    /** Whether the system shows notifications here. */
    public val isSupported: Boolean get() = Rnotification_is_supported() == R_TRUE

    /** Whether the system's notifications have [feature] here: false where it shows none. */
    public fun supports(feature: NotificationFeature): Boolean = Rnotification_supports(feature.raven) == R_TRUE

    /** Takes away the notification of [tag], from the system or the fallback snackbar host. Its `onEvent` isn't called. */
    public fun close(tag: String) {
        require(tag.isNotEmpty()) { "Notifications.close: a tag is not empty" }
        checkUiThread("close")
        handlers.remove(tag)
        shellCalls.closeNotification(tag)
    }

    /**
     * Whether a click on a notification (not on one of its buttons) brings its window back to the
     * front, shown again if hidden or minimized, before `onEvent` is told: true by default, Raven's.
     * Raven's own setting, for the whole app.
     */
    public var bringWindowToFront: Boolean = true
        set(value) {
            checkUiThread("bringWindowToFront")
            field = value
            Rnotification_set_bring_to_front(if (value) R_TRUE else R_FALSE)
        }

    // Each notification's onEvent by its tag, the newest last; Raven forgets a notification once
    // something happened to it, and remembers 32.
    private val handlers = LinkedHashMap<String, (NotificationEvent) -> Unit>()
    private var serial = 0

    internal fun send(notification: Notification, onEvent: ((NotificationEvent) -> Unit)?): Boolean {
        checkUiThread("sendNotification")
        val tag = notification.tag ?: if (onEvent != null) "compose.${++serial}" else null
        if (tag != null) {
            handlers.remove(tag)
            if (onEvent != null) {
                handlers[tag] = onEvent
                while (handlers.size > 32) handlers.remove(handlers.keys.first())
            }
        }
        // Set again each time: a new Raven (a test's) starts with none.
        Rnotification_set_callback(onNotificationEvent, null)
        return shellCalls.showNotification(notification, tag)
    }

    internal fun dispatch(tag: String, event: NotificationEvent) {
        val handler = handlers.remove(tag) ?: return
        try {
            handler(event)
        } catch (t: Throwable) {
            runningRavenHost?.reportError(t) ?: throw t
        }
    }

    private fun checkUiThread(what: String) = check(Ris_ui_thread() == R_TRUE) { "Notifications: $what is valid only on Raven's UI thread" }
}

private val onNotificationEvent = staticCFunction { tag: CPointer<ByteVar>?, event: RNotificationEvent, action: CPointer<ByteVar>?, _: COpaquePointer? ->
    val name = tag?.toKString() ?: return@staticCFunction
    Notifications.dispatch(
        name,
        when (event) {
            R_NOTIFICATION_ACTIVATED -> NotificationEvent.Clicked
            R_NOTIFICATION_ACTION_INVOKED -> NotificationEvent.ActionClicked(action?.toKString() ?: "")
            else -> NotificationEvent.Dismissed
        },
    )
}

/**
 * Shows the notifications the system can't, while this is in the composition: [onNotification]
 * gets each one, to show the app's own message. A [SnackbarHost] with `showsNotifications` comes
 * first: Raven gives a notification to this only when no such host is shown. With several, the
 * last composed wins. What Raven gives is the title, the message and the urgency, so [Notification.Type]
 * comes back as [Notification.Type.None], [Notification.Type.Info] or [Notification.Type.Error].
 */
@Composable
public fun NotificationFallback(onNotification: (Notification) -> Unit) {
    val current by rememberUpdatedState(onNotification)
    val fallbacks = rememberPerHost(FallbacksKey) { Fallbacks() }
    DisposableEffect(fallbacks) {
        val entry: (Notification) -> Unit = { current(it) }
        fallbacks.add(entry)
        onDispose { fallbacks.remove(entry) }
    }
}

/** The app's notification fallbacks, in the order they were composed: the last one is Raven's. */
internal class Fallbacks {
    private val shown = mutableListOf<(Notification) -> Unit>()

    fun add(fallback: (Notification) -> Unit) {
        shown += fallback
        show()
    }

    fun remove(fallback: (Notification) -> Unit) {
        shown -= fallback
        show()
    }

    private fun show() {
        active = shown.lastOrNull()
        Rnotification_set_fallback(if (active == null) null else onFallback, null)
    }

    companion object {
        var active: ((Notification) -> Unit)? = null
    }
}

private object FallbacksKey

private val onFallback = staticCFunction { title: CPointer<ByteVar>?, body: CPointer<ByteVar>?, urgency: RNotificationUrgency, _: COpaquePointer? ->
    val fallback = Fallbacks.active ?: return@staticCFunction
    val type = when (urgency) {
        R_NOTIFICATION_LOW -> Notification.Type.None
        R_NOTIFICATION_CRITICAL -> Notification.Type.Error
        else -> Notification.Type.Info
    }
    try {
        fallback(Notification(title?.toKString() ?: "", body?.toKString() ?: "", type))
    } catch (t: Throwable) {
        runningRavenHost?.reportError(t) ?: throw t
    }
}
