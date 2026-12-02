---
status: on-hold
---

# Propose the popup dismiss callback upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rpopup_set_dismiss_callback`, so an application can keep a popup open when the user clicks outside it or presses Escape, and knows which it was, as `Rdialog_set_dismiss_callback` already does for dialogs. It doesn't mention compose-raven. Split out of [Raven: popup dismiss callback](../archive/0333-raven-popup-dismiss-callback.md), built in commit `c0c4126` (spec section 11, change 23).

**Depends on:** [Raven: popup dismiss callback](../archive/0333-raven-popup-dismiss-callback.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_dialogs.h`, the changes in `src/widgets/dialogs.c` and `src/widget/window.c`, the C test, and the bindings regenerated against upstream's headers.
