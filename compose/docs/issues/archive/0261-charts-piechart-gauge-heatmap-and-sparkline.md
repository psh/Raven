---
status: closed
---

# Charts: PieChart, Gauge, Heatmap and Sparkline

Bind Raven's Chart as four composables over one node. Spec: [8: Charts](../../spec.md#charts-phase-5)
and section 12. Planned in [Charts: one model for Plot and Chart](0245-charts-one-model-for-plot-and-chart.md).

**Depends on:** [samples/plot](0260-samples-plot.md).

## Deliverables

- [x] One node over `Rchart_*`, its kind set by the composable; lists compared by value, items given to Raven by index.
- [x] `PieChart(slices, selectedSlice, onSelectedSliceChange, hole, centerText, centerCaption, title, format, legend)`: the donut from `hole`; the selection controlled.
- [x] `Gauge(value, range, bands, title, format, color)`, `Heatmap(values, rowLabels, columnLabels, colorScale, range, onCellClick, title, format)`, `Sparkline(values, range, fill, lastPointMarker, color)`.
- [x] Tests: slices changed in place, the selection reported and refused, a gauge's bands, heatmap cells and a click, a sparkline's values.
- [x] The XML translator's `<Chart Kind=...>` with `<Slice>`, `<Band>` and `<Row>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the Chart row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui's `ChartBinding.kt`**: `ChartSelection`, the pie's selected slice as a controlled value
  (null for none), `ChartSliceClicked` marking it, and `ChartCellClicked`.
- **foundation's `Chart.kt`**: `PieChart`, `Gauge`, `Heatmap` and `Sparkline`, four descriptors of
  Raven's one Chart widget, each binding its kind first, with `PieSlice` and `GaugeBand`.
  - Slices change in place by index (label, value, colour), those past the end removed or added;
    the selection is composed once the slices are in, so it is always of Raven's slices.
  - `hole` 0 is a pie, 0.2 to 0.9 a donut, the same node turned between them, its slices kept.
  - Bands are cleared and added again when they change, as Raven has no band setter.
  - The heatmap's cells are set one by one while its size stays and as a grid when it changes; a
    short row ends in empty cells, as Raven's XML has them.
  - A sparkline's values are given again only when they differ.
  - An unspecified colour is an alpha of 0, which gives Raven's own back; `colorScale` going back
    to null keeps the last scale, as Raven has no way back. Raven's validation is checked first:
    a slice is 0 or more, a gauge's range runs upwards, the hole is 0 or from 0.2 to 0.9, and the
    selection is one of the slices.
- **One addition to the spec**: `Sparkline` takes a `format`. The `charts` example writes its
  tiles' values with one (`"$%.1fk"`, `"%.0f ms"`), so without it `samples/charts` would have a
  port gap.
- **`ChartTest`** (6): slices changed in place, added and removed; the selection reported, refused
  (Raven reverts) and unselected by a second click, through injected clicks on two halves of a
  pie; a hole making a donut and back, the slices kept; a gauge's value, range and bands; the
  heatmap's cells set in place, a short row, its labels and a cell click; a sparkline's values
  and range.
- **The XML translator**: `<Chart Kind=...>` (with Raven's aliases: Doughnut, Ring, Meter) becomes
  its composable, its `<Slice>`, `<Band>` and `<Row>` remembered lists, and its numbers are
  written as given rather than through a float. The pie's selection is hoisted from `Selected`,
  so a click selects as it does in Raven; a `Donut` without `Hole` has Raven's 0.62; a
  sparkline's fill and marker are on unless written off. `TranslatorTest.chartsOfEachKind` covers
  the four. A user `<Widget Name="Gauge">` is now renamed `GaugeWidget`, as any template named
  after a foundation composable is, so `TemplatesTest`'s template became `Meter`.
- **`api-coverage.md`**: the Chart row built; 666 of 1,708 functions (38%), 48 of 58 widget
  types. `push_value`, `clear` and the hovered item are left out, as are the getters.
