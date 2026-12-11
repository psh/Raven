---
status: open
---

# Raven: moving focus

Make [spec section 11, change 43](../spec.md#11-required-raven-changes) on `compose-raven`: move the keyboard focus to the next or previous widget, as Tab and Shift+Tab do. It gives compose-raven `FocusManager.moveFocus(FocusDirection.Next | Previous)` and the `onNext`/`onPrevious` IME actions' default ([Interaction and semantics](../spec.md#interaction-and-semantics-compose-parity)). Nothing changes for an application that doesn't call it. From [Compose parity: interaction and semantics](archive/0441-compose-parity-interaction-and-semantics.md), on [Compose parity](maps/0431-compose-parity.md).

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

- [ ] `Rwindow_move_focus` in `raven_window.h`, sharing Tab's own code path, so the two can't drift apart.
- [ ] C tests: next and previous through a window's widgets, wrapping, skipping disabled and unfocusable widgets, in a dialog, with nothing focusable.
- [ ] The bindings regenerated, and the reference's entry.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 43.
- [ ] [Propose moving focus upstream](on-hold/0466-propose-moving-focus-upstream.md) stays on hold.
