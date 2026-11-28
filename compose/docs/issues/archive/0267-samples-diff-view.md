---
status: closed
---

# samples/diff-view

Port Raven's `examples/diff_view`. Spec: [10: samples/diff-view](../../spec.md#samplesdiff-view-phase-5). Planned in [Documents: DiffView](0248-documents-diffview.md).

**Depends on:** [Documents: DiffView](0266-documents-diffview.md).

## Deliverables

- [x] `samples/diff-view`: the two versions of `server.c` (read from Raven's example at a path the build writes in), mode, context, whitespace and case, Previous and Next with "change N of M", a note where a line is clicked.
- [x] A headless test checking each control.
- [x] No port gaps; the roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28.

- **`samples/diff-view`** (`DiffViewSample()`, `launch-diff-view`):
  - The build writes the path of Raven's `examples/diff_view` into `EXAMPLE_DIR`, as
    `samples/themes` does. The sample compares `samples/v1.0/server.c` and `v1.1/server.c` there,
    under the C example's names (`DiffContent.Files` with `leftName` and `rightName`, added in 0266).
  - The bar: Side by side (on), Ignore spaces (`DiffWhitespace.All`), Ignore case, the context
    (3, 10, every line), Previous and Next change. Both buttons go round the ends, as the C example
    does.
  - The status, as the C example writes it: "N changes" or "Change i of N", then the line clicked
    ("right line 12", "(its number)" for the gutter).
  - The C example's review note on the right side's line 62.
- **Beyond the C example, as the spec asks**: the Ignore case switch, and a click on a line adding
  a note under it, once per line.
- **`DiffViewSampleTest`** (5):
  - the two versions read and side by side, with several changes, context 3, the status, and the
    review note;
  - each switch and the context combo box reaching Raven's mode, flags and context;
  - Next and Previous with the status, round both ends;
  - an injected click in one column with every line shown, written in the status and noted;
  - the status's wording.
- **No port gaps.** The README lists the sample and its launcher, and the roadmap's table marks
  `diff_view` built. `api-coverage.md`'s DiffView row names the sample; its numbers don't change.
