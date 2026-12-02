---
status: on-hold
---

# Propose a touch long press that drags upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rwidget_set_touch_long_press` and `REvent.long_press`, so a finger can drag after a long press (to reorder items, or start a drag and drop), where a long press is only ever a right click today. It doesn't mention compose-raven. Split out of [Raven: a touch long press that drags](../archive/0375-raven-a-touch-long-press-that-drags.md), built in commit `ce2891d` (spec section 11, change 30).

**Depends on:** [Raven: a touch long press that drags](../archive/0375-raven-a-touch-long-press-that-drags.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the setter, the mode type and the field with their documentation, the changes in `src/widget/touch.c`, the C test, and the bindings regenerated against upstream's headers.
