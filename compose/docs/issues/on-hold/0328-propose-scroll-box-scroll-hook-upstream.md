---
status: on-hold
---

# Propose to Raven's `main`, on its own, the scroll box scroll hook upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rscroll_box_set_scroll_hook`, as the way for an application to take part of a scroll before or after a scroll box applies it, for collapsing headers and other nested scrolling. It doesn't mention compose-raven. Split out of [Raven: scroll box scroll hook](../archive/0327-raven-scroll-box-scroll-hook.md), built in commit `74685b5` (spec section 11, change 21).

**Depends on:** [Raven: scroll box scroll hook](../archive/0327-raven-scroll-box-scroll-hook.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_layout.h`, the changes in `src/widgets/scroll_box.c`, the C test, and the bindings regenerated against upstream's headers.
