---
status: closed
---

# Raven: moving an open popup

Let the application move an open popup, so a `Popup` follows its parent and its content's size. Spec: [11: change 24](../spec.md#11-required-raven-changes). Planned in [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md).

**Depends on:** [Raven: popup dismiss callback](archive/0333-raven-popup-dismiss-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rpopup_set_position(Rid content, float x, float y)` in `raven_dialogs.h`: the popup's top-left at that point in window coordinates, kept inside the window as `Rpopup_open` keeps it; an error when `content` isn't an open popup.
- [x] A C test: a popup moved, moved past the window's edge and kept inside, and its content resized at its new place.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 24 marked made.

## Resolution

Built on 2026-12-02, in commit `1ba3823`: `Rpopup_set_position(content, x, y)` in `raven_dialogs.h` sets the open popup's anchor and asks for a layout, so it is kept inside the window as `Rpopup_open`'s is; an error for a widget that isn't an open popup. `test_popup_position` in `tests/test_dialogs.c`: moved, moved past the edge and kept inside, its content resized at its new place, the error. All 108 C tests pass; bindings regenerated; the reference gains the entry. Spec section 11's change 24 marked made; `api-coverage.md` refreshed (1,737 declared, with change 23). Upstream proposal: [Propose moving an open popup upstream](../on-hold/0336-propose-moving-an-open-popup-upstream.md), on hold.
