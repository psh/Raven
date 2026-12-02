---
status: closed
---

# Raven: popup dismiss callback

Let the application refuse a popup's light dismissal, and know why it was asked, so `Popup` can be controlled. Spec: [11: change 23](../spec.md#11-required-raven-changes). Planned in [Popups and motion: Popup](archive/0291-popups-and-motion-popup.md).

**Depends on:** [samples/board](archive/0332-samples-board.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Rpopup_set_dismiss_callback(Rid content, RPopupDismissCallback callback, void* user_data)` and `typedef int (*RPopupDismissCallback)(Rid content, RPopupDismissReason reason, void* user_data)` in `raven_dialogs.h`, with `R_POPUP_DISMISS_CLICK_OUTSIDE` and `R_POPUP_DISMISS_ESCAPE`: asked before a click outside or Escape closes the popup; false keeps it open. NULL goes back to closing at once. Closing for other reasons (a change of scale, `Rpopup_close`) doesn't ask.
- [x] A C test: a click outside and Escape each asked with their reason, a refusal keeping the popup open (and the click outside still not passed on), an acceptance closing it with result 0.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 23 marked made.

## Resolution

Built on 2026-12-01, in commit `c0c4126` (reference entries in the commit after it): `RPopupDismissReason` (`0x0C80`), `RPopupDismissCallback` and `Rpopup_set_dismiss_callback` in `raven_dialogs.h`; a click outside asks the popups above the top dialog from the top down, the first refusing staying open with those below it; Escape asks the top popup. `test_popup_dismiss` in `tests/test_dialogs.c`; all 108 C tests pass; bindings regenerated. `api-coverage.md` not yet refreshed for it. Upstream proposal: [Propose popup dismiss callback upstream](../on-hold/0334-propose-popup-dismiss-callback-upstream.md), on hold.
