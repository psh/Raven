---
status: open
---

# Raven: moving an open popup

Let the application move an open popup, so a `Popup` follows its parent and its content's size. Spec: [11: change 24](../spec.md#11-required-raven-changes). Planned in [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md).

**Depends on:** [Raven: popup dismiss callback](archive/0333-raven-popup-dismiss-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Rpopup_set_position(Rid content, float x, float y)` in `raven_dialogs.h`: the popup's top-left at that point in window coordinates, kept inside the window as `Rpopup_open` keeps it; an error when `content` isn't an open popup.
- [ ] A C test: a popup moved, moved past the window's edge and kept inside, and its content resized at its new place.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 24 marked made.
