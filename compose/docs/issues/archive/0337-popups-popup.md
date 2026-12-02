---
status: closed
---

# Popups: Popup

Compose's `Popup` over `Rpopup_open`. Spec: [4: Popup](../spec.md#4-application-host) and section 12. Planned in [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md).

**Depends on:** [Raven: moving an open popup](archive/0335-raven-moving-an-open-popup.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Popup(alignment, offset, onDismissRequest, properties) { }` (aligned inside the parent's rectangle, then moved by `offset`) and `Popup(popupPositionProvider, onDismissRequest, properties) { }`; the content its own composition rooted in a panel, as `Dialog`'s is, measured with `Rwidget_get_desired_size` before it opens.
- [x] Controlled: shown while composed; `onDismissRequest` through change 23, refusing; opened again if Raven closes it without asking while it is still composed.
- [x] Once a frame, the parent's rectangle and the content's size checked, and the popup moved through change 24 when either changed.
- [x] `PopupProperties(focusable = false, dismissOnBackPress = true, dismissOnClickOutside = true)`: `focusable` focusing the first focusable widget inside on open and giving the focus back on close; the flags by the dismiss reason.
- [x] Headless tests: each alignment and a custom provider, following a parent that moves and content that grows, `onDismissRequest` with the popup still shown until removed, the flags, Escape and a click outside (`performMouseInput`, `performKeyPress`), focus.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the popups row).

## Resolution

Built on 2026-12-02, in `compose-raven-ui` (`Popup.kt`).

- **`Popup(alignment, offset, onDismissRequest, properties)`** and **`Popup(popupPositionProvider, onDismissRequest, properties)`**, `PopupProperties(focusable, dismissOnBackPress, dismissOnClickOutside)` and the `fun interface PopupPositionProvider`; the alignment provider is Compose's (aligned inside the parent, then `offset`, flipped right to left). `IntRect` and a minimal `LayoutDirection` join `raven.compose.ui.unit`; the direction is Raven's for the parent widget (`Rwidget_get_direction`), and [Direction: LayoutDirection, absolute alignment and padding](../0365-direction-layoutdirection-and-absolute-alignment.md) builds on the same type.
- **The content** has its own composition rooted in an Overlay, as a `Dialog`'s, closed and destroyed when the `Popup` leaves.
- **Placing it**: a marker node in the parent's place, kept out of its widget (`popup = true`, as `DropdownMenu`'s Menu); its follower measures the content (`Rwidget_get_desired_size`), opens the popup once the parent is in a window, moves it (`Rpopup_set_position`) when the target changes, and opens it again if Raven closed it without asking. A popup not where it should be counts as settling, so the host draws the frame that moves it.
- **Dismissal**: `Rpopup_set_dismiss_callback` always keeps the popup; `onDismissRequest` is called as the flags allow by the reason. `focusable` focuses the first widget inside that takes the focus, and gives it back on close.
- **Finders**: the host tracks its popups, and `dialogRoots` includes them, so the test finders and the MCP UI tools reach popup content.
- **Tests**: `PopupTest` (5): alignments with an offset, a custom provider, following a parent that moves and content that grows, a click outside and Escape calling `onDismissRequest` with the popup staying until removed (and the flags off), and focus taken and given back. Every module's `macosArm64Test` passes.
- Spec section 4 (as built); `api-coverage.md` (927 of 1,737; the dialogs row and the popups gap).
