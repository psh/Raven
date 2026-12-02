---
status: closed
---

# Plot: PlotSeriesData and controlled series visibility

Stream live points into a `Plot` without handing whole arrays over, and let an app control which series show. Spec: [8: Charts](../spec.md#charts-phase-5), section 10's [samples/plot](../spec.md#samplesplot-phase-5) and section 12. Planned in [Widget extras: Plot extras](archive/0303-widget-extras-plot-extras.md).

**Depends on:** [Raven: plot series toggled callback](archive/0382-raven-plot-series-toggled-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `PlotSeriesData(maxPoints = 0)`, a remembered holder with `append(y, x?)`, `appendAll(ys, xs?)` and `clear()`, and the `series(key, data: PlotSeriesData, …)` overload: only what was appended since the last frame reaches Raven (`Rplot_append_series_data`), and `maxPoints` sets `Rplot_set_series_max_points` for a rolling window. The array form stays for data replaced whole.
- [x] `series(…, visible: Boolean? = null)` and `Plot(onSeriesVisibleChange: (key: Any, visible: Boolean) -> Unit = { _, _ -> })` over change 31: `null` leaves the toggling to Raven; a value is controlled, a legend click calling `onSeriesVisibleChange`, and a toggle the app doesn't take reverting.
- [x] `samples/plot`'s live stream moved to `PlotSeriesData`, and a checkbox per series kept in sync with the legend.
- [x] Headless tests: appends reaching Raven without the series sent again, `maxPoints` rolling, a controlled series toggled from the legend and one refused, and the null default toggling itself.
- [x] The spec's sections checked against what was built, and `api-coverage.md`'s Plot row (appending points, max points and series toggles bound).

## Resolution

Built on 2026-12-02.

- **`PlotSeriesData(maxPoints)`** (and `rememberPlotSeriesData`): `append(y, x?)`, `appendAll(ys, xs?)`, `clear()`, `size`; its points all have x or none. `series(key, data, …)` reads its version as the plot composes, so an append recomposes the plot, whose mirror sends only what wasn't sent (`Rplot_append_series_data`), or everything after a `clear()` or a trim past what was sent; `maxPoints` sets `Rplot_set_series_max_points` (and is cleared for an array series).
- **`series(…, visible: Boolean? = null)`** on both forms and **`Plot(onSeriesVisibleChange)`**: the legend's toggle (`PlotSeriesToggled` over the toggled callback Raven already had) calls the app; a controlled series' declared value is put back on Raven at once, and the app's recomposition applies what it took. `null` leaves it to Raven.
- **`samples/plot`**: the live signal's three series are `PlotSeriesData`s of 600 points appended to each tick (the ring and its arrays gone), with a checkbox per series kept with the legend.
- **Tests**: `PlotStreamTest` (3): appends reaching Raven with the series sent whole only at first and after a clear; `maxPoints` rolling; a controlled series hidden from the legend, a refused toggle reverting, the app's change, and an uncontrolled one toggling itself. `PlotSampleTest.aBoxPerSeriesShowsAndHidesItWithTheLegend`; the sample's stream test still keeps its last 600 points. Every module's `macosArm64Test` passes; `api-coverage.md`'s Plot row updated.
