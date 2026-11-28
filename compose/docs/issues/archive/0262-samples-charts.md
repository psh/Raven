---
status: closed
---

# samples/charts

Port Raven's `examples/charts`. Spec: [10: samples/charts](../../spec.md#samplescharts-phase-5). Planned in [Charts: one model for Plot and Chart](0245-charts-one-model-for-plot-and-chart.md).

**Depends on:** [Charts: PieChart, Gauge, Heatmap and Sparkline](0261-charts-piechart-gauge-heatmap-and-sparkline.md).

## Deliverables

- [x] `samples/charts`: sparklines pushed every second, gauges nudged, pie slices rescaled in place, the heatmap retitled from its cell click.
- [x] A headless test checking each chart.
- [x] No port gaps; the roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28.

- **`samples/charts`** (`ChartsApp`, `ChartsSample`, `launch-charts`), the C example's store
  dashboard with its data and generator:
  - four KPI tiles, each a rounded `Surface` with its number, its change and a `Sparkline` of 30
    days, formatted as `charts.xml` has them (`"$%.1fk"`, `"%.0f ms"` without fill);
  - every second, by the frame clock, a value near the last pushed on each sparkline (the oldest
    going) and the CPU and memory gauges nudged, while Live is on;
  - the pie of visits and the donut of sessions ("10.8k sessions" in the middle, Chrome selected
    at the start), each selection the user's and printed as the C example prints it;
  - Shuffle rescaling every slice in place and filling the heatmap again at the same size, so
    both glide;
  - the 7 by 24 heatmap of orders, a click on a cell writing "Mon 11h: 42" under its title;
  - the Dark switch, which sets the application's theme around the window (`ChartsApp`), as
    `RavenTheme(dark)` can only be set there.
- **`ChartsSampleTest`** (5), in the app's own 1280 by 880 window through
  `setApplicationContent`, as a smaller window leaves the heatmap no height: the tiles' thirty
  values; Live pushing three values in three seconds and nudging the gauges, and nothing pushed
  once it is off; the pie, the donut's selection and the heatmap's labels, then Shuffle changing
  the shares and cells in place with the selection kept; a cell click, found through Raven's
  hovered cell, retitling the heatmap; the Dark switch turning Raven's theme light.
- **One thing for tests of a timer**: `delay` runs on the real clock under compose-raven's
  dispatcher, so the sample ticks by the frame clock, which the test clock drives; three seconds
  of frames measure a little under three seconds after the first, so the test advances 3.1.
- **No port gaps**, given 0261's `Sparkline(format)`. The README lists the sample and its
  launcher, and the roadmap's table marks `charts` built. `api-coverage.md`'s Chart row names the
  sample; its numbers don't change.
