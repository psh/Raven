---
status: open
---

# Raven: popup dismiss callback

Let the application refuse a popup's light dismissal, and know why it was asked, so `Popup` can be controlled. Spec: [11: change 23](../spec.md#11-required-raven-changes). Planned in [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md).

**Depends on:** [samples/board](archive/0332-samples-board.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Rpopup_set_dismiss_callback(Rid content, RPopupDismissCallback callback, void* user_data)` and `typedef int (*RPopupDismissCallback)(Rid content, RPopupDismissReason reason, void* user_data)` in `raven_dialogs.h`, with `R_POPUP_DISMISS_CLICK_OUTSIDE` and `R_POPUP_DISMISS_ESCAPE`: asked before a click outside or Escape closes the popup; false keeps it open. NULL goes back to closing at once. Closing for other reasons (a change of scale, `Rpopup_close`) doesn't ask.
- [ ] A C test: a click outside and Escape each asked with their reason, a refusal keeping the popup open (and the click outside still not passed on), an acceptance closing it with result 0.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 23 marked made.
