---
status: closed
---

# Raven: plot series toggled callback

Report a series the user toggles in the legend, so compose-raven can control a series' visibility. Raven toggles it and reports nothing today. Spec: [11: change 31](../spec.md#11-required-raven-changes). Planned in [Widget extras: Plot extras](archive/0303-widget-extras-plot-extras.md).

**Depends on:** [samples/sketch](archive/0380-samples-sketch.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `typedef void (*RPlotSeriesToggledCallback)(Rid plot, int series, int visible, void* user_data)` and `Rplot_set_series_toggled_callback(Rid plot, RPlotSeriesToggledCallback callback, void* user_data)` in `raven_controls.h`: called when the user toggles a series in the legend, not for `Rplot_set_series_visible`.
- [x] A C test: a click on a legend entry (through `Rwindow_inject_*`) reporting the series and its new visibility, and `Rplot_set_series_visible` reporting nothing.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 31 marked made.

## Resolution

Closed on 2026-12-02: **already in Raven**. `Rplot_set_series_toggled_callback` exists upstream, with the callback type `RPlotSeriesCallback(Rid plot, int series, int visible, void* user_data)` (this ticket's `RPlotSeriesToggledCallback` was a name of the plan's), called from `rvn_plot_toggle_series` when the user clicks a series' name in the legend and not from `Rplot_set_series_visible`; it came with the Plot widget (`0049ee23`). Its test in `tests/test_more_widgets.c` already clicked a legend entry and checked the series and its visibility; commit `f13c988` adds that `Rplot_set_series_visible` reports nothing. No bindings or reference change. Spec section 11's change 31 says so. [Propose the plot series toggled callback upstream](archive/0383-propose-plot-series-toggled-callback-upstream.md) is closed with it: there is nothing to propose.
