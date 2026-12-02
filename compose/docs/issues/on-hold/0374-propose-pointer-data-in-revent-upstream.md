---
status: on-hold
---

# Propose the pointer data in REvent upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `REvent.pointer_type`, `pressure`, `tilt_x`, `tilt_y` and `rotation`, so an application's event callback can tell a mouse from a finger or a pen in the mouse events Raven emulates, which only the window-wide `Rwindow_is_touch_active` hints at today. It doesn't mention compose-raven. Split out of [Raven: pointer data in REvent](../archive/0373-raven-pointer-data-in-revent.md), built in commit `e4121bb` (spec section 11, change 29).

**Depends on:** [Raven: pointer data in REvent](../archive/0373-raven-pointer-data-in-revent.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the fields and their documentation in `raven_window.h`, the changes in `src/widget/touch.c` and `src/widget/window.c`, the C test, and the bindings regenerated against upstream's headers.
