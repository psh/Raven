---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Popups and motion: Popup

## Question

How Compose's `Popup(alignment, offset, onDismissRequest, properties) { }` maps onto Raven's `Rpopup_open(window, content, x, y, closed, user_data)`: the position from the parent's widget rectangle plus `alignment` and `offset` (or a `PopupPositionProvider`), light dismissal by a click outside or Escape as `onDismissRequest`, focus, and what follows when the parent moves or the content resizes. Whether `DropdownMenu` of composables follows from it ([Menus opened from a button, and Raven's popups](0106-menus-opened-from-a-button-and-ravens-popups.md)). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **API**: `Popup(alignment = Alignment.TopStart, offset = IntOffset.Zero, onDismissRequest, properties) { }`, placed as Compose's `AlignmentOffsetPositionProvider` places it: aligned inside its parent's rectangle (`Rwidget_get_rect`), then moved by `offset`. Also `Popup(popupPositionProvider, onDismissRequest, properties) { }`, whose provider is given the anchor's bounds, the window size, the layout direction and the content's size. The content is its own composition, rooted in a panel as `Dialog`'s is, inheriting the CompositionLocals. It is measured with `Rwidget_get_desired_size` before `Rpopup_open`, so the first frame is already in place.
- **Controlled**: a `Popup` shows while it is composed. `onDismissRequest` only asks the app to remove it, and the popup goes when the app stops composing it. If Raven closes a popup itself without asking (such as on a change of scale), compose-raven opens it again while it is still composed.
- **`PopupProperties(focusable = false, dismissOnBackPress = true, dismissOnClickOutside = true)`**: `focusable = true` focuses the first focusable widget inside on open and gives the focus back to the widget that had it on close. False leaves the focus where it was, as Raven's popups do. The two dismiss flags use the reason Raven gives.
- **Fork change: asking before a popup goes.** `Rpopup_set_dismiss_callback(Rid content, RPopupDismissCallback callback, void* user_data)`, with `typedef int (*RPopupDismissCallback)(Rid content, RPopupDismissReason reason, void* user_data)` and reasons `R_POPUP_DISMISS_CLICK_OUTSIDE` and `R_POPUP_DISMISS_ESCAPE`. Raven asks before a light dismissal, and false keeps the popup open. `Rdialog_set_dismiss_callback` stays for dialogs, since it has no reason.
- **Fork change: moving an open popup.** `Rpopup_set_position(Rid content, float x, float y)`. Once a frame, compose-raven checks the parent's rectangle and the content's size, and moves the popup when either has changed, so it follows a parent that moves or scrolls and content that resizes. Raven keeps it inside the window, as `Rpopup_open` does.
- **Port gaps for section 12**: no `clippingEnabled = false`, because Raven always keeps a popup inside the window; and the click outside that dismisses a popup isn't passed on to what is under it.
- **`DropdownMenu`**: `DropdownMenu(state)` stays on Raven's Menu (`Rmenu_open`), for its look, keys, checks and shortcuts, as [Menus opened from a button, and Raven's popups](0106-menus-opened-from-a-button-and-ravens-popups.md) decided. `Popup` is for content made of composables, such as a palette, a search box or a picker. Material's `DropdownMenu(expanded, onDismissRequest)` stays out.
- **Proof**: headless tests covering the position for each alignment and for a custom provider, following a parent that moves, `onDismissRequest` with the popup still shown until it is removed, Escape against a click outside under the flags, and focus. Clicks outside use `performMouseInput` at a point in the window, and Escape uses `performKeyPress`. Batch 12's sample is chosen in [Popups and motion: exit transitions](../0292-popups-and-motion-exit-transitions.md), its last decision ticket.
- **Glossary**: **Popup**.
