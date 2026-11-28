---
status: closed
---

# Charts: Plot and PlotState

Bind Raven's Plot as `Plot { series(...); dragLine(...) }` with `PlotAxis` and a `PlotState`.
Spec: [8: Charts](../../spec.md#charts-phase-5) and section 12. Planned in [Charts: one model for Plot and Chart](0245-charts-one-model-for-plot-and-chart.md).

**Depends on:** [Overlays and pagers: SnackbarHost](0257-overlays-and-pagers-snackbarhost.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Plot(...)` over `Rplot_*` with `title`, the four `PlotAxis` parameters, `legend` and the crosshair, mouse text and tooltips.
- [x] The `series(key, ...)` DSL: arrays compared by reference and set only when changed, keys mapped to Raven's shifting indices, the style parameters, `axes`.
- [x] `dragLine(key, axis, value, onValueChange, label, color)`, controlled.
- [x] `PlotAxis`: scale, threshold, printf format, `range` (null fits, a range applied when it changes), grid, inverted, locked.
- [x] `PlotState`: observable visible ranges read on the view callback, `fit()`, `setRange(axis, range)`.
- [x] Tests: data set only on a new array, series added, removed and reordered by key, a drag line moved and refused, the view read after a callback, `fit` and `setRange`.
- [x] The XML translator's `<Plot>`, `<Series>`, `<Scatter>` and `<DragLine>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the Plot row and the numbers).

## Resolution

Built on 2026-11-27.

- **`Plot`**, `PlotScope.series` and `dragLine`, `PlotAxis`, `PlotState` and the enums
  (`PlotAxisId`, `PlotAxes`, `PlotScale`, `PlotLine`, `PlotMarker`, `PlotLegend`) are in
  foundation's `Plot.kt`.
  - `PlotAxisId` names one axis, for `dragLine` and `setRange`.
  - The style defaults are Raven's: `lineWidth = 1.75f`, `markerSize = 4f`, and no grid on the
    second axes.
- **A mirror** keeps Raven's series and drag lines by key.
  - A series' style is set only when it changes, and its arrays only when they change by
    reference, through a `PlotCalls` seam.
  - From the first series out of place, the rest are removed and added again, so their data is
    set again.
  - A drag line whose axis or label changes is made again, since Raven can't change either.
- **ui's `PlotBinding.kt`** has:
  - `PlotDragLineValues`, a controlled list resolved after the mirror syncs, so a refused move
    reverts;
  - `PlotDragLineMoved`;
  - `PlotViewChanged`.

  `PlotState` reads the four ranges as each frame settles and on the view callback, and a move
  asked for before the plot is shown is made once it is.
- **Tests** are `PlotTest` (5):
  - data set only for a new array;
  - series added, removed and reordered by key;
  - a drag line dragged with injected input, taken, refused and set by the app;
  - the axes applied when they change, with `range` null fitting the data again;
  - `PlotState`'s ranges read, `setRange` before and after attach, and `fit`.
- **The XML translator** maps `<Plot>` with `<Series>`, `<Line>`, `<Scatter>` and `<DragLine>`.
  - The axis attributes become `PlotAxis`es.
  - The points become remembered `doubleArrayOf`s.
  - Each drag line's value is hoisted state.
  - Colours are written as `Color(0x...)`.
  - The example is in `TranslatorTest`.
- **`api-coverage.md`**: 638 of 1,708 functions (37%), `raven_controls.h` at 220, 47 of 58 widget
  types, and the Plot row marked built.
