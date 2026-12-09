---
status: closed
---

# Coverage: notifications

Notifications with buttons, tags, icons and callbacks, parked as "waiting for an app" and filed
from the [ceiling count](../api-coverage.md#ceiling).

8 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Notifications

- `Rnotification_show_desc`: Shows a notification described by `desc` (see RNotificationDesc). @return R_TRUE when the system took it; R_FALSE when it went to the fallback (or nowhere).
- `Rnotification_set_callback`
- `Rnotification_set_clicked_callback`: Called when the user clicks a notification of Rnotification_show (on the UI thread), as R_NOTIFICATION_ACTIVATED of Rnotification_set_callback, which also tells which one. NULL: none.
- `Rnotification_close`: Takes away the notification of that tag, shown by the system or by the fallback toast. The callback is not called.
- `Rnotification_set_bring_to_front`: R_TRUE (the default): a click on a notification (not on one of its buttons) brings its window back before the callback is called: shown again if it was hidden or minimized, in front, with the keyboard. R_FALSE: the appli.
- `Rnotification_set_fallback`: Called with the notifications the system could not show; NULL: none.
- `Rnotification_set_fallback_toast`: A Toast that shows the notifications the system could not show, with their title, icon and buttons; a click on one, or on a button, is reported to Rnotification_set_callback as for the system's. Put it in an Overlay (Que.
- `Rnotification_supports`: Whether the notifications of the system have that feature here (R_FALSE where there are none).

Proposed: A `Notification` with actions and a tag, shown by a suspend call that returns what the user did; closing by tag; the toast fallback where the system has none.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08. 7 of the 8 functions bound, 1 written off, and `Rnotification_show` written
off with it, since every notification now goes through `Rnotification_show_desc`. 1 getter used
that the ceiling had counted as not needed (`Rnotification_is_supported`). Raw coverage 1,129 to
1,136 (64%); of the usable API, 1,136 of 1,153 (99%).

The proposal's suspend call that returns what the user did became an `onEvent` callback. Several
systems never report a dismissal, so a suspend call could wait forever.

**Bound** (compose-raven-foundation; notifications moved from `Tray.kt` to `Notifications.kt`):

- **`Notification(title, message, type, tag, icon, actions)`**, over `Rnotification_show_desc`.
  - `actions` are up to three `NotificationAction(id, label)`s.
  - It is checked as Raven checks it: a title or a message; ids not empty, not "default", and
    unique; labels not empty.
- **`sendNotification(notification, onEvent)`**, on `TrayState` and `ApplicationScope`, keeping
  their shape. `onEvent` gets a `NotificationEvent`: `Clicked`, `ActionClicked(id)` or
  `Dismissed`.
  - These come from `Rnotification_set_callback`, which is set for the app and dispatched by tag.
  - A notification with an `onEvent` and no tag is given one.
  - A handler goes once something has happened to its notification. At most 32 are kept, as Raven
    keeps.
  - A handler's failure is reported to the running host, through a new internal accessor,
    `runningRavenHost`, in compose-raven-ui.
- **`Notifications`**:
  - `isSupported`.
  - `supports(NotificationFeature)`, over `Rnotification_supports`.
  - `close(tag)`, over `Rnotification_close`. It tells no event.
  - `bringWindowToFront`, over `Rnotification_set_bring_to_front`.
- **Where the system shows none**:
  - `SnackbarHost(showsNotifications = true)` shows notifications in its toast
    (`Rnotification_set_fallback_toast`), and Raven reports their clicks and buttons as the
    system's. The last host that took them has them, and leaving gives them up.
  - Without such a host, `NotificationFallback { notification -> }` (`Rnotification_set_fallback`)
    gets the title, the message and the urgency. The last one composed wins.

**Written off**:

- `Rnotification_set_clicked_callback`: `NotificationEvent.Clicked` tells the same, with the tag.
- `Rnotification_show` (not one of the ticket's functions): `Rnotification_show_desc` stands for
  it.

The window a click brings back is left to Raven: the main window, the first one opened. Raven has
a field for it, but no composition was a fit for `ApplicationScope.sendNotification`.

**Sample**: none. No sample sends notifications.

**Docs**: `spec.md`'s Notifications entry.

**Tests**:

- **`NotificationsTest`** (foundation): 6. The headless window system shows no notifications, so
  each goes to the fallback, which reports to the same callback as the system.
  - A click on a notification in a `SnackbarHost`, and a click on one of its buttons, reach
    `onEvent`.
  - A tag replaces a notification and then closes it, telling nothing.
  - A `NotificationFallback` gets a notification only when no host shows them, and stops getting
    them once it leaves.
  - With `bringWindowToFront` off, a click is still told.
  - The checks on a notification, and on calls made off the UI thread.
- **`TrayTest`**'s recorder follows the new seam.
- **Suites**: compose-raven-ui 165, foundation 620, xml 77, mcp 10.
