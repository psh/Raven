---
status: closed
---

# Raven: moving focus

Make [spec section 11, change 43](../../spec.md#11-required-raven-changes) on `compose-raven`: move the keyboard focus to the next or previous widget, as Tab and Shift+Tab do. It gives compose-raven `FocusManager.moveFocus(FocusDirection.Next | Previous)` and the `onNext`/`onPrevious` IME actions' default ([Interaction and semantics](../../spec.md#interaction-and-semantics-compose-parity)). Nothing changes for an application that doesn't call it. From [Compose parity: interaction and semantics](0441-compose-parity-interaction-and-semantics.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
typedef enum RFocusMove { R_FOCUS_NEXT = 0x0CA0, R_FOCUS_PREVIOUS } RFocusMove;
/**
 * @brief Moves the keyboard focus as Tab (R_FOCUS_NEXT) or Shift+Tab (R_FOCUS_PREVIOUS) does, in
 * their order and wrapping as they do, scrolling the widget into view.
 * @return R_FALSE when nothing could take the focus.
 */
RAVEN_API int Rwindow_move_focus(Rid window, RFocusMove move);
```

## Deliverables

- [x] `Rwindow_move_focus` in `raven_window.h`, sharing Tab's own code path, so the two can't drift apart.
- [x] C tests: next and previous through a window's widgets, wrapping, skipping disabled and unfocusable widgets, in a dialog, with nothing focusable.
- [x] The bindings regenerated, and the reference's entry.
- [x] One commit on `compose-raven`; its hash in spec section 11, change 43.
- [x] [Propose moving focus upstream](../on-hold/0466-propose-moving-focus-upstream.md) stays on hold.

## As built

- **The API**: `Rwindow_move_focus` and `RFocusMove` in `raven_window.h`, as planned, except the enum's base: `0x0CE0`, since `0x0CA0` is `R_TOUCH_LONG_PRESS_CLICK`'s.
- **One code path**: Tab's `rvn_window_focus_next` now returns whether the focus moved, and both Tab and `Rwindow_move_focus` call it. A move that is neither value is an `R_ERROR_INVALID_VALUE`.
- **Tab turned off**: `Rwindow_set_tab_navigation(window, R_FALSE)` turns off only the key. The call still moves the focus, as an app asking for it means to.
- **C tests**: `test_widgets`' `test_move_focus` covers:
  - next and previous from no focus;
  - skipping a disabled and an unfocusable widget;
  - wrapping both ways;
  - Tab's order, and moving with Tab turned off;
  - inside a dialog;
  - nothing focusable;
  - a bad value.

  The whole C suite passes (108; `test_pdf` skipped).
- **Bindings and docs**: the bindings are regenerated, and the reference has `RFocusMove` and `Rwindow_move_focus`, with the index. There is no XML, as it is a call.
- **Commit**: `c82b8209` on `compose-raven`, its hash in spec section 11, change 43. The [upstream proposal](../on-hold/0466-propose-moving-focus-upstream.md) stays on hold.
