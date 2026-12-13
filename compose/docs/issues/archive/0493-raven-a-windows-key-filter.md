---
status: closed
---

# Raven: a window's key filter

Make [spec section 11, change 48](../../spec.md#11-required-raven-changes) on `compose-raven`: a window's key filter, called with each key event and the focused widget before Raven dispatches it, able to consume it. It gives compose-raven `onPreviewKeyEvent` ([Keys and tooltips](../../spec.md#keys-and-tooltips-compose-parity)). **Nothing changes by default** (no filter). From [Compose parity: the rare gaps](0488-compose-parity-the-rare-gaps.md), on [Compose parity](../maps/0431-compose-parity.md).

## The API

```c
/** @return R_TRUE to consume the event: no widget sees it. */
typedef int (*RKeyFilter)(Rid window, Rid focused, const REvent* event, void* user_data);
/** @brief Called with each key event (down, up, text) and the focused widget (0 for none) before dispatch. NULL (the default): none. */
RAVEN_API void Rwindow_set_key_filter(Rid window, RKeyFilter filter, void* user_data);
```

## Deliverables

- [ ] ~~`Rwindow_set_key_filter` in `raven_window.h`, called before the focused widget, its ancestors, Tab's focus moves and the window's shortcuts; floating windows and dialogs offering keys to their own window's filter.~~ (not needed)
- [ ] ~~C tests: a consumed Enter never reaching a text input, an unconsumed key dispatched as before, Tab consumed, no filter changing nothing.~~ (not needed)
- [ ] ~~The bindings regenerated, and the reference's entry.~~ (not needed)
- [ ] ~~One commit on `compose-raven`; its hash in spec section 11, change 48.~~ (not needed)
- [ ] ~~[Propose a window's key filter upstream](0494-propose-a-windows-key-filter-upstream.md) stays on hold.~~ (not needed)

## Closed without building it

Raven already has what this change plans, and compose-raven already uses it:
- **The hook**: `Rwindow_set_event_hook(window, hook, user_data)` sees every input event of the window, keys and text included, before any widget.
  - `rvn_window_key` and `rvn_window_text` call it first, before the top popup, the focused widget and its ancestors, Tab's focus moves, a dialog's Escape and the window's shortcuts.
  - Returning `R_TRUE` consumes the event.
- **The focused widget** is `Rwindow_get_focused_widget(window)`, read inside the hook.
- **Already installed**: compose-raven sets that hook on every window it composes, and on floating dock windows through `forwardLeftOverKeys`, for `Window(onKeyEvent)` and the back button.

So `Rwindow_set_key_filter` would be a second, narrower way to the same place, with its own upstream proposal for nothing. [Keys: onPreviewKeyEvent](0495-keys-onpreviewkeyevent.md) is built on the existing hook. It covers what this ticket's C tests were to show, in its own tests:
- a consumed Enter never reaching a text field;
- an unconsumed key dispatched as before.

No Raven commit. Spec section 11, change 48, says it isn't built and why. The [upstream proposal](0494-propose-a-windows-key-filter-upstream.md) is closed with it.
