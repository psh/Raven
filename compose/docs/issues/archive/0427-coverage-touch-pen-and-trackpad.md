---
status: closed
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

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be.
- [x] A sample shows it only where an existing sample already fits.
- [x] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the totals
      and this ticket's row in Ceiling.

## Resolution

Done on 2026-12-08, the last of the coverage tickets. All 7 functions bound, and 1 getter used that
the ceiling had counted as not needed (`Rtouch_get_default_settings`). Raw coverage 1,150 to 1,158
(65%); of the usable API, 1,158 of 1,158: all of it.

**Bound** (compose-raven-ui, `raven.compose.ui.input.pointer`):

- **`Modifier.touchBehavior(mode, twoFingerGestures, penAsMouse)`**, over
  `Rwidget_set_touch_mode`, `Rwidget_set_touch_gestures` and `Rwidget_set_pen_mouse`.
  - `TouchMode` is `Auto`, `Scroll`, `Mouse` or `None`.
  - The widget goes back to Raven's defaults when the modifier leaves the chain.
- **`TouchSettings(...)`**: Raven's `RTouchSettings`, with Raven's defaults.
  - `minTouchSize = null` is the system's. `Rtouch_get_default_settings` fills what isn't given.
  - `setTouchSettings(settings)` sets them for the app (`Rtouch_set_settings`), on the UI thread.
    Null puts back Raven's defaults.
  - `Window(touchSettings)` sets them for one window (`Rwindow_set_touch_settings`). Null follows
    the app's.
- **The test harness** (compose-raven-test): `TrackpadInjectionScope.scroll(delta, at, steps,
  durationMillis, lift)`, over `Rwindow_inject_trackpad_scroll` and `_scroll_end`.
  - Its steps are spaced on Raven's touch clock (`Rwindow_advance_touch`), since a flick's speed is
    measured on it. Steps injected at once have no speed, and nothing coasts.

**Sample**: none fits. No sample has a drawing surface or settings for fingers.

**Docs**: `spec.md`'s Touch and pen section. `api-coverage.md`'s Ceiling now says every usable
function is used.

**Tests**:

- **`TouchSettingsTest`** (foundation): 5.
  - A widget's touch behaviour comes and goes with its modifier.
  - The app's settings, and a window's own until it follows the app's again.
  - The checks, and the UI thread.
  - A trackpad flick coasts past the fingers with inertia and stops with them without it, the
    window's settings deciding.
  - The coast runs on Raven's touch clock, so the test runs it to its end inside the input block.
    Leaving it to the real clock made the test fail once in a full run.
- **Suites**: compose-raven-ui 170, foundation 635 (the touch tests 3 more times on their own),
  xml 77, mcp 10; the board sample's 6 and the music sample's 8.
