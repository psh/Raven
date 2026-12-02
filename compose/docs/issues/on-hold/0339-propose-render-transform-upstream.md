---
status: on-hold
---

# Propose the render transform upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rwidget_set_render_transform`, so an application can move and scale what a widget draws, for its own animations, without changing the layout. It doesn't mention compose-raven. Split out of [Raven: render transform](../archive/0338-raven-render-transform.md), built in commit `098c81c` (spec section 11, change 25).

**Depends on:** [Raven: render transform](../archive/0338-raven-render-transform.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declaration and documentation in `raven_widget.h`, the changes in `src/widget/paint.c`, the C test, and the bindings regenerated against upstream's headers.
