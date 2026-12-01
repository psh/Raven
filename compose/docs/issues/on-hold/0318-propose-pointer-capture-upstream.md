---
status: on-hold
---

# Propose to Raven's `main`, on its own, pointer capture upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rwidget_capture_pointer` and `Rwidget_release_pointer`, as the way for an application's event callback to keep a drag's events once the pointer leaves its widget, which only Raven's own widgets can do today. It doesn't mention compose-raven. Split out of [Raven: pointer capture](../0317-raven-pointer-capture.md), which builds it (spec section 11, change 18).

**Depends on:** [Raven: pointer capture](../0317-raven-pointer-capture.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the two functions and their documentation in `raven_widget.h`, their bodies in `src/widget/events.c`, the C test, and the bindings regenerated against upstream's headers.
