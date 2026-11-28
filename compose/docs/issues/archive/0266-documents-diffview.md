---
status: closed
---

# Documents: DiffView

Bind Raven's DiffView as `DiffView(content, state, ...)` with a `DiffViewState`, and
`unifiedDiff` and `countChanges`. Spec: [8: DiffView](../../spec.md#diffview-phase-5) and section 12.
Planned in [Documents: DiffView](0248-documents-diffview.md).

**Depends on:** [Documents: PdfView](0265-documents-pdfview.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `DiffView(content, modifier, state, mode, context, whitespace, ignoreCase, wordDiff, lineNumbers, language, annotations, onLineClick)` over `Rdiff_view_*`: `DiffContent.Texts`, `.Files` and `.Patch`, compared by value.
- [x] `annotations` cleared and added again when the list changes; `onLineClick` from Raven's callback.
- [x] `DiffViewState`: `changeCount`, `currentChange` following navigation, `goToChange`, `nextChange`, `previousChange`, `selectedText`.
- [x] `unifiedDiff` and `countChanges` over `Rdiff_unified` and `Rdiff_count_changes`.
- [x] Headless tests: each content form, the options reaching Raven, navigation and its count, the annotations, a line click, a multi-file patch.
- [x] The XML translator's `<DiffView>`.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the DiffView row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui's `DiffBinding.kt`**: `DiffLineClicked` (side, line from 1, in the gutter).
- **foundation's `DiffView.kt`**:
  - `DiffContent.Texts`, `.Files` and `.Patch`, data classes compared by value. A changed one
    sets the names, then the texts, files or patch.
  - `DiffMode`, `DiffSide`, `DiffWhitespace` and `DiffAnnotation`.
  - `DiffView` with every option as a parameter. The flags are set before the content.
    `annotations` are cleared and added again when the list changes.
  - `DiffViewState` (`rememberDiffViewState`): `changeCount` and `currentChange`, read after each
    comparison, after its own moves, and as each frame settles, so F7 and Shift + F7 in the view
    are followed too. `goToChange` requires a change that exists. `selectedText` reads Raven's
    selection.
  - `unifiedDiff`, whose empty names give Raven's "a" and "b", and `countChanges`.
- **One addition to the spec**: `DiffContent.Files` takes `leftName` and `rightName` (empty: the
  paths). Raven's `diff_view` example names its two files `v1.0/server.c` and `v1.1/server.c`
  over longer paths, so `samples/diff-view` would otherwise have a port gap.
- **`DiffViewTest`** (6) checks:
  - texts, files, a two-file patch (a change and a file row each) and equal texts;
  - mode, context and flags through Raven's getters, the comparison redone with the flags;
  - next, previous (and none after the last), `goToChange`, F7 followed, and a new comparison back
    at -1;
  - the annotations through Raven's note rows, as the list changes;
  - a line click and a gutter click, injected;
  - `unifiedDiff` with and without names, and `countChanges` with the flags.
- **The XML translator**: `<DiffView>` becomes `DiffView(...)`:
  - `LeftSource`/`RightSource` (with `LeftName`/`RightName`) as `.Files`;
  - `Left`/`Right`, attributes or `<Left>`/`<Right>` children (their text trimmed at both ends,
    as Raven reads it), as `.Texts`;
  - `Patch` or `<Patch>` as `.Patch`;
  - `Mode`, `Context` (`All` is -1), `IgnoreWhitespace`, `IgnoreCase`, `WordDiff`, `LineNumbers`
    and `Language` as parameters.

  `PatchSource` names a file, which `DiffContent.Patch` can't take. It becomes an empty patch with
  a TODO and a warning: the app reads the file. Raven's `examples/diff_view` translates to a
  `DiffView` of its two files under their names.
- **`api-coverage.md`**: the DiffView row built; 703 of 1,709 functions (41%), 50 of 58 widget
  types. The rows (`get_row`, `get_row_text`, `expand`, the first visible row, scrolling to a row)
  and `get_change` are left out, as the spec says, and the getters.
