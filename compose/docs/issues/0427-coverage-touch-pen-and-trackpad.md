---
status: open
---

# Coverage: touch, pen and trackpad

Touch and pen reach Compose as typed events; these are the settings and the test injection left.
Mostly for mobile and tablets. Filed from the [ceiling count](../api-coverage.md#ceiling).

7 functions, in `compose/tools/api-coverage.sh -u`'s lists. The Compose shapes under each part are
proposals, settled when the ticket starts.

## Settings and injection

- `Rtouch_set_settings`: Changes them; NULL puts back the defaults.
- `Rwindow_set_touch_settings`: Settings of one window; NULL: it follows Rtouch_set_settings again.
- `Rwidget_set_touch_mode`: What a finger does on the widget and what it contains (default R_TOUCH_MODE_AUTO: as its parent says).
- `Rwidget_set_touch_gestures`: R_FALSE: two fingers (on the screen or a trackpad) neither zoom nor pan the widget (default R_TRUE).
- `Rwidget_set_pen_mouse`: R_FALSE: the pen is not a mouse on the widget and what it contains; only its pen callback sees it (default R_TRUE).
- `Rwindow_inject_trackpad_scroll`: Two fingers scrolling on a trackpad: (dx, dy) is how far they moved (logical units), the content following them. Sent as a precise wheel (REvent::wheel_precise) at the pointer.
- `Rwindow_inject_trackpad_scroll_end`: The fingers that scrolled left the trackpad, on a system that leaves the inertia to the application (Wayland): flicked content keeps going (Touch.Inertia).

Proposed: Touch settings on the window and a modifier for a widget's touch mode and gestures; the pen as a mouse; trackpad scrolling in the test harness's input injection.

## Deliverables

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be.
- [ ] A sample shows it only where an existing sample already fits.
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.
