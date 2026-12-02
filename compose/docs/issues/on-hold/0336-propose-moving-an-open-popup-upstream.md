---
status: on-hold
---

# Propose moving an open popup upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rpopup_set_position`, so an application can move a popup it opened, to follow what it was opened for. It doesn't mention compose-raven. Split out of [Raven: moving an open popup](../archive/0335-raven-moving-an-open-popup.md), built in commit `1ba3823` (spec section 11, change 24).

**Depends on:** [Raven: moving an open popup](../archive/0335-raven-moving-an-open-popup.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declaration and documentation in `raven_dialogs.h`, the change in `src/widgets/dialogs.c`, the C test, and the bindings regenerated against upstream's headers.
