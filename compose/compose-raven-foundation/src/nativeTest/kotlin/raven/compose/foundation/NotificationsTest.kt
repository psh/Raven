package raven.compose.foundation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import raven.cinterop.R_FALSE
import raven.cinterop.R_MOUSE_LEFT
import raven.cinterop.R_TRUE
import raven.cinterop.Rid
import raven.cinterop.Rquit
import raven.cinterop.Rtoast_get_count
import raven.cinterop.Rtoast_get_text
import raven.cinterop.Rwidget_get_window
import raven.cinterop.Rwindow_inject_mouse_button
import raven.cinterop.Rwindow_inject_mouse_move
import raven.compose.foundation.layout.Box
import raven.compose.foundation.layout.fillMaxSize
import raven.compose.ui.Alignment
import raven.compose.ui.ApplicationScope
import raven.compose.ui.Modifier
import raven.compose.ui.test.RavenTestScope
import raven.compose.ui.test.runRavenTest
import raven.compose.ui.test.widgetRect
import raven.compose.ui.testTag
import raven.native.toRavenString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/**
 * Notifications with tags, buttons and events (0424). The headless window system shows none, so
 * each goes to the fallback, which Raven reports to the same callback as the system's.
 */
class NotificationsTest {
    private object App : ApplicationScope {
        override fun exitApplication() = Rquit(0)
    }

    private fun RavenTestScope.setHost(showsNotifications: () -> Boolean = { true }) {
        setContent {
            Box(Modifier.fillMaxSize()) {
                SnackbarHost(
                    remember { SnackbarHostState() },
                    Modifier.align(Alignment.TopStart).testTag("host"),
                    showsNotifications = showsNotifications(),
                )
            }
        }
    }

    private fun RavenTestScope.toast(): Rid = onNodeWithTag("host").fetchWidget()

    private fun RavenTestScope.click(toast: Rid, x: Float, y: Float) {
        val window = Rwidget_get_window(toast)
        Rwindow_inject_mouse_move(window, x, y)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_TRUE)
        Rwindow_inject_mouse_button(window, R_MOUSE_LEFT, R_FALSE)
        waitForIdle()
    }

    private fun RavenTestScope.frames(count: Int = 30) = repeat(count) { mainClock.advanceTimeByFrame() }

    @Test
    fun headlessTheSystemShowsNoneSoTheHostDoesAndTellsAClick() = runRavenTest {
        setHost()
        assertFalse(Notifications.isSupported)
        assertFalse(Notifications.supports(NotificationFeature.Actions))
        val events = mutableListOf<NotificationEvent>()
        assertFalse(App.sendNotification(Notification("Ada", "Are we still on for tonight?", Notification.Type.Info)) { events += it })
        frames()
        val toast = toast()
        assertEquals(1, Rtoast_get_count(toast))
        assertEquals("Are we still on for tonight?", Rtoast_get_text(toast).toRavenString(), "its text, below its title")
        val rect = widgetRect(toast)
        click(toast, rect.x + 40f, rect.y + 14f)
        assertEquals(listOf<NotificationEvent>(NotificationEvent.Clicked), events)
    }

    @Test
    fun aButtonIsToldByItsId() = runRavenTest {
        setHost()
        val events = mutableListOf<NotificationEvent>()
        App.sendNotification(
            Notification("Ada", "Are we still on?", actions = listOf(NotificationAction("later", "Later"), NotificationAction("reply", "Reply"))),
        ) { events += it }
        frames()
        val toast = toast()
        val rect = widgetRect(toast)
        // The buttons are in a row at the bottom right of the message, the last at the right; the
        // host is the size of its one message.
        click(toast, rect.x + rect.width - 30f, rect.y + rect.height - 22f)
        assertEquals(listOf<NotificationEvent>(NotificationEvent.ActionClicked("reply")), events)
    }

    @Test
    fun aTagReplacesAndClosesItsNotification() = runRavenTest {
        setHost()
        val events = mutableListOf<NotificationEvent>()
        App.sendNotification(Notification("Download", "10%", tag = "download")) { events += it }
        frames()
        App.sendNotification(Notification("Download", "60%", tag = "download")) { events += it }
        frames()
        val toast = toast()
        assertEquals(1, Rtoast_get_count(toast), "the same tag: replaced")
        Notifications.close("download")
        frames()
        assertEquals(0, Rtoast_get_count(toast))
        assertEquals(emptyList(), events, "closing tells nothing")
        assertFailsWith<IllegalArgumentException> { Notifications.close("") }
    }

    @Test
    fun withoutAHostTheFallbackGetsIt() = runRavenTest {
        var hostShows by mutableStateOf(true)
        var withFallback by mutableStateOf(true)
        val fallen = mutableListOf<Notification>()
        setContent {
            Box(Modifier.fillMaxSize()) {
                SnackbarHost(remember { SnackbarHostState() }, Modifier.testTag("host"), showsNotifications = hostShows)
                if (withFallback) NotificationFallback { fallen += it }
            }
        }
        App.sendNotification(Notification("To the host", "", Notification.Type.Error))
        assertEquals(emptyList(), fallen, "a host that shows them comes first")
        hostShows = false
        waitForIdle()
        App.sendNotification(Notification("To the fallback", "Done", Notification.Type.Error))
        App.sendNotification(Notification("Quiet", "Done", Notification.Type.None))
        assertEquals(listOf(Notification("To the fallback", "Done", Notification.Type.Error), Notification("Quiet", "Done")), fallen)
        withFallback = false
        waitForIdle()
        App.sendNotification(Notification("Nowhere", "Done"))
        assertEquals(2, fallen.size)
    }

    @Test
    fun clickingBringsTheWindowBackUnlessToldNot() = runRavenTest {
        setHost()
        Notifications.bringWindowToFront = false
        try {
            val events = mutableListOf<NotificationEvent>()
            App.sendNotification(Notification("Ada", "Hello")) { events += it }
            frames()
            val toast = toast()
            val rect = widgetRect(toast)
            click(toast, rect.x + 40f, rect.y + 14f)
            assertEquals(listOf<NotificationEvent>(NotificationEvent.Clicked), events, "still told")
        } finally {
            Notifications.bringWindowToFront = true
        }
    }

    @Test
    fun aNotificationIsCheckedAsRavenWould() {
        assertFailsWith<IllegalArgumentException> { Notification("", "") }
        assertFailsWith<IllegalArgumentException> { NotificationAction("default", "Open") }
        assertFailsWith<IllegalArgumentException> { NotificationAction("open", "") }
        val four = List(4) { NotificationAction("a$it", "A") }
        assertFailsWith<IllegalArgumentException> { Notification("A", "B", actions = four) }
        assertFailsWith<IllegalArgumentException> { Notification("A", "B", actions = listOf(NotificationAction("a", "A"), NotificationAction("a", "B"))) }
        assertFailsWith<IllegalStateException> { Notifications.close("x") }
    }
}
