---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Widget extras: Plot extras

## Question

Whether to design two Plot extras over [Charts: Plot and PlotState](0259-charts-plot-and-plotstate.md): appends detected, so live data isn't copied whole on each update (Raven's Plot streams by index), and series visibility as controlled state rather than Raven's own. From [compose-raven phase 5 widgets](../maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified), raised by [Charts: one model for Plot and Chart](0245-charts-one-model-for-plot-and-chart.md).

## Resolution

- **An explicit stream, not detected appends.** Telling that a new array is the old one plus a tail means comparing contents, which costs about what the copy does, and is fragile with rolling windows. Instead, `PlotSeriesData(maxPoints = 0)` is a remembered holder with `append(y, x?)`, `appendAll(ys, xs?)` and `clear()`, used through a `series(key, data: PlotSeriesData, …)` overload. compose-raven forwards only what was appended since the last frame (`Rplot_append_series_data`), and sets `Rplot_set_series_max_points` so Raven keeps a rolling window. The array form (`series(key, y: DoubleArray, x)`, compared by reference) stays for data replaced as a whole. `samples/plot`'s live stream moves to `PlotSeriesData`.
- **Fork change: a series toggled in the legend.** `Rplot_set_series_toggled_callback(Rid plot, RPlotSeriesToggledCallback callback, void* user_data)`, `typedef void (*RPlotSeriesToggledCallback)(Rid plot, int series, int visible, void* user_data)`, called when the user toggles a series in the legend, not for `Rplot_set_series_visible`. Raven toggled it and reported nothing. It has a C test.
- **Controlled visibility, optionally**: `series(…, visible: Boolean? = null)` and `Plot(onSeriesVisibleChange: (key: Any, visible: Boolean) -> Unit = { _, _ -> })`. With `null` (the default), Raven toggles the series itself, as today. With a value, it is controlled: a click in the legend calls `onSeriesVisibleChange`, and a toggle the app doesn't take reverts. The spec's "a click toggles it, which stays Raven's and isn't reported" changes accordingly.
- **Proof**: headless tests covering appends reaching Raven without the series sent again, `maxPoints` rolling, a controlled series toggled from the legend and one refused, and the null default toggling itself. `samples/plot` streams through `PlotSeriesData` and gains a checkbox per series kept in sync with the legend. Batch 17's sample or test app is chosen in [Widget extras: printing's result](../0307-widget-extras-printings-result.md), its last decision ticket.
