---
status: open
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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
