---
status: on-hold
---

# Propose to Raven's `main`, on its own, the scroll box drawn offset upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rscroll_box_get_drawn_offset`, `Rscroll_box_animate_offset` and `Rscroll_box_jump_to_offset`, so an application can follow a smooth scroll as it is drawn, glide a box itself, or scroll it with no glide. It doesn't mention compose-raven. Split out of [Raven: scroll box drawn offset and animated offset](../archive/0329-raven-scroll-box-drawn-offset.md), built in commits `eb35807` and `e7000e3` (spec section 11, change 22).

**Depends on:** [Raven: scroll box drawn offset and animated offset](../archive/0329-raven-scroll-box-drawn-offset.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_layout.h`, the changes in `src/widgets/scroll_box.c`, the C test, and the bindings regenerated against upstream's headers.
