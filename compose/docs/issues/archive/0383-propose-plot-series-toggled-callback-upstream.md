---
status: closed
---

# Propose the plot series toggled callback upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: plot series toggled callback](0382-raven-plot-series-toggled-callback.md) builds (spec section 11, change 31), so an application can follow or veto the legend's toggles. It doesn't mention compose-raven. Planned in [Widget extras: Plot extras](0303-widget-extras-plot-extras.md).

**Depends on:** [Raven: plot series toggled callback](0382-raven-plot-series-toggled-callback.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_controls.h`, the change in `src/widgets/plot.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.

## Resolution

Closed on 2026-12-02: nothing to propose. Raven's `main` already has `Rplot_set_series_toggled_callback` (see [Raven: plot series toggled callback](0382-raven-plot-series-toggled-callback.md)).
