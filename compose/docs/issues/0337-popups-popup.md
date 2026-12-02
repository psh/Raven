---
status: open
---

# Popups: Popup

Compose's `Popup` over `Rpopup_open`. Spec: [4: Popup](../spec.md#4-application-host) and section 12. Planned in [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md).

**Depends on:** [Raven: moving an open popup](archive/0335-raven-moving-an-open-popup.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Popup(alignment, offset, onDismissRequest, properties) { }` (aligned inside the parent's rectangle, then moved by `offset`) and `Popup(popupPositionProvider, onDismissRequest, properties) { }`; the content its own composition rooted in a panel, as `Dialog`'s is, measured with `Rwidget_get_desired_size` before it opens.
- [ ] Controlled: shown while composed; `onDismissRequest` through change 23, refusing; opened again if Raven closes it without asking while it is still composed.
- [ ] Once a frame, the parent's rectangle and the content's size checked, and the popup moved through change 24 when either changed.
- [ ] `PopupProperties(focusable = false, dismissOnBackPress = true, dismissOnClickOutside = true)`: `focusable` focusing the first focusable widget inside on open and giving the focus back on close; the flags by the dismiss reason.
- [ ] Headless tests: each alignment and a custom provider, following a parent that moves and content that grows, `onDismissRequest` with the popup still shown until removed, the flags, Escape and a click outside (`performMouseInput`, `performKeyPress`), focus.
- [ ] The spec's sections checked against what was built; `api-coverage.md` updated (the popups row).
