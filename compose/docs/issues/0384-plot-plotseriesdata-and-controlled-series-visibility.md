---
status: open
---

# Plot: PlotSeriesData and controlled series visibility

Stream live points into a `Plot` without handing whole arrays over, and let an app control which series show. Spec: [8: Charts](../spec.md#charts-phase-5), section 10's [samples/plot](../spec.md#samplesplot-phase-5) and section 12. Planned in [Widget extras: Plot extras](archive/0303-widget-extras-plot-extras.md).

**Depends on:** [Raven: plot series toggled callback](archive/0382-raven-plot-series-toggled-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `PlotSeriesData(maxPoints = 0)`, a remembered holder with `append(y, x?)`, `appendAll(ys, xs?)` and `clear()`, and the `series(key, data: PlotSeriesData, …)` overload: only what was appended since the last frame reaches Raven (`Rplot_append_series_data`), and `maxPoints` sets `Rplot_set_series_max_points` for a rolling window. The array form stays for data replaced whole.
- [ ] `series(…, visible: Boolean? = null)` and `Plot(onSeriesVisibleChange: (key: Any, visible: Boolean) -> Unit = { _, _ -> })` over change 31: `null` leaves the toggling to Raven; a value is controlled, a legend click calling `onSeriesVisibleChange`, and a toggle the app doesn't take reverting.
- [ ] `samples/plot`'s live stream moved to `PlotSeriesData`, and a checkbox per series kept in sync with the legend.
- [ ] Headless tests: appends reaching Raven without the series sent again, `maxPoints` rolling, a controlled series toggled from the legend and one refused, and the null default toggling itself.
- [ ] The spec's sections checked against what was built, and `api-coverage.md`'s Plot row (appending points, max points and series toggles bound).
