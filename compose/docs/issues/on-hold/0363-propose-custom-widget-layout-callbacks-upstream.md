---
status: on-hold
---

# Propose the custom widget layout callbacks upstream

> **On hold (2026-11-30).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, `Rcustom_set_layout_callbacks`, `Rwidget_measure_child` and `Rwidget_arrange_child`, so an application can write a container of its own, as Raven's classes are written. It doesn't mention compose-raven. Split out of [Raven: custom widget layout callbacks](../archive/0362-raven-custom-widget-layout-callbacks.md), built in commit `92e9779` (spec section 11, change 28).

**Depends on:** [Raven: custom widget layout callbacks](../archive/0362-raven-custom-widget-layout-callbacks.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the declarations and documentation in `raven_draw.h` and `raven_widget.h`, the changes in `src/widgets/custom.c` and `src/widget/layout.c`, the C test, and the bindings regenerated against upstream's headers.
