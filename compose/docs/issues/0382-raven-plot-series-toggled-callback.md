---
status: open
---

# Raven: plot series toggled callback

Report a series the user toggles in the legend, so compose-raven can control a series' visibility. Raven toggles it and reports nothing today. Spec: [11: change 31](../spec.md#11-required-raven-changes). Planned in [Widget extras: Plot extras](archive/0303-widget-extras-plot-extras.md).

**Depends on:** [samples/sketch](archive/0380-samples-sketch.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `typedef void (*RPlotSeriesToggledCallback)(Rid plot, int series, int visible, void* user_data)` and `Rplot_set_series_toggled_callback(Rid plot, RPlotSeriesToggledCallback callback, void* user_data)` in `raven_controls.h`: called when the user toggles a series in the legend, not for `Rplot_set_series_visible`.
- [ ] A C test: a click on a legend entry (through `Rwindow_inject_*`) reporting the series and its new visibility, and `Rplot_set_series_visible` reporting nothing.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 31 marked made.
