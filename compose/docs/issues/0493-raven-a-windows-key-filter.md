---
status: open
---

# Raven: a window's key filter

Make [spec section 11, change 48](../spec.md#11-required-raven-changes) on `compose-raven`: a window's key filter, called with each key event and the focused widget before Raven dispatches it, able to consume it. It gives compose-raven `onPreviewKeyEvent` ([Keys and tooltips](../spec.md#keys-and-tooltips-compose-parity)). **Nothing changes by default** (no filter). From [Compose parity: the rare gaps](archive/0488-compose-parity-the-rare-gaps.md), on [Compose parity](maps/0431-compose-parity.md).

## The API

```c
/** @return R_TRUE to consume the event: no widget sees it. */
typedef int (*RKeyFilter)(Rid window, Rid focused, const REvent* event, void* user_data);
/** @brief Called with each key event (down, up, text) and the focused widget (0 for none) before dispatch. NULL (the default): none. */
RAVEN_API void Rwindow_set_key_filter(Rid window, RKeyFilter filter, void* user_data);
```

## Deliverables

- [ ] `Rwindow_set_key_filter` in `raven_window.h`, called before the focused widget, its ancestors, Tab's focus moves and the window's shortcuts; floating windows and dialogs offering keys to their own window's filter.
- [ ] C tests: a consumed Enter never reaching a text input, an unconsumed key dispatched as before, Tab consumed, no filter changing nothing.
- [ ] The bindings regenerated, and the reference's entry.
- [ ] One commit on `compose-raven`; its hash in spec section 11, change 48.
- [ ] [Propose a window's key filter upstream](on-hold/0494-propose-a-windows-key-filter-upstream.md) stays on hold.
