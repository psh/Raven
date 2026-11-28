---
status: closed
---

# samples/plot

Port Raven's `examples/plot`. Spec: [10: samples/plot](../../spec.md#samplesplot-phase-5). Planned in [Charts: one model for Plot and Chart](0245-charts-one-model-for-plot-and-chart.md).

**Depends on:** [Charts: Plot and PlotState](0259-charts-plot-and-plotstate.md).

## Deliverables

- [x] `samples/plot`: three live series of 600 points (one on Y2); the Bode plot (log X, fixed locked Y ranges, `"%g dB"`, a cutoff drag line); the million-point random walk on symlog Y, its view read through `PlotState`.
- [x] A headless test checking each plot.
- [x] No port gaps; the roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28.

- **`samples/plot`** (`PlotSample()`, `launch-plot`), the C example's four plots two by two:
  - the readings `plot.xml` writes: two series with markers, a scatter (`PlotLine.None`) and a
    controlled `limit` drag line;
  - the live signal: 60 points a second by the frame clock, kept in a ring of 600 and published
    once a frame as new arrays, so the plot sets them; the temperature dashed on Y2, `"%.1f"`;
  - the Bode plot on a log X: the RC filter's response computed again from the dragged cutoff
    (at 1 Hz at the least, while the line itself may go further), the second order filter, the
    phases dotted on Y2, the Y and Y2 ranges given and locked, `"%g dB"`, and the `-3 dB` line;
  - the million-point random walk and its step mean on a symlog Y (threshold 10), its view
    written under it from `PlotState.xRange` and `yRange`;
  - Crosshair and Symmetric log switches, Pause / Resume, and Fit all over the four `PlotState`s.
    The C example sets the Bode ranges again after fitting; locked axes are left by
    `Rplot_fit`, so the port needs no such step.
- **`PlotSampleTest`** (5): the readings' series, points and limit; the stream's 60 points a
  second, its 600 kept oldest first, Y2 fitted to the temperature, and Pause; the Bode plot's log
  X, its fixed ranges through Fit all, the response at the cutoff and the two drag lines; the
  million points, the view label following a move and Fit all, and the symlog switch; the
  crosshair switch and the `%.Nf` formatting.
- **Two things for tests of live data**, neither a gap: the stream asks for every frame, so the
  test turns `mainClock.autoAdvance` off and moves it with `advanceTimeBy`; and `performClick`
  waits for idle before the click, not after, so a raw `Rplot_*` read right after one waits first.
- **No port gaps.** The README lists the sample and its launcher, and the roadmap's table marks
  `plot` built. `api-coverage.md`'s Plot row names the sample; its numbers don't change, as the
  sample binds nothing new.
