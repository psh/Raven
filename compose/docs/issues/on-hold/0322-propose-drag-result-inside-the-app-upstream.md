---
status: on-hold
---

# Propose to Raven's `main`, on its own, a drag's result inside the app upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rdrag_set_operations`, `Rdrag_set_finished_callback` and `RDropEvent.operation`, so the source of a drag inside the application learns whether it was moved, copied or not taken, as a drag out of the window already does. It doesn't mention compose-raven. Split out of [Raven: a drag's result inside the app](../archive/0321-raven-drag-result-inside-the-app.md), built in commit `e545919` (spec section 11, change 19).

**Depends on:** [Raven: a drag's result inside the app](../archive/0321-raven-drag-result-inside-the-app.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_window.h`, the changes in `src/widget/window.c`, the C test, and the bindings regenerated against upstream's headers.
