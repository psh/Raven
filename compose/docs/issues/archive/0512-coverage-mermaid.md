---
status: closed
---

# Coverage: Mermaid

Raven 0.3.1 draws Mermaid diagrams (flowchart, sequence, state, pie): in a MermaidView
(`R_WIDGET_MERMAID_VIEW`), and in Markdown's fenced `mermaid` blocks and Labels. Bind the view as a
composable and let `MarkdownText` draw the diagrams.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](0509-merge-raven-0-3-1-into-compose-raven.md).

25 functions (`raven_tools.h`, `raven_controls.h`).

## The view

`Rmermaid_view_create`, `set_source`, `get_source`, `load_file`, `get_kind`, `get_error_line`,
`get_error`, `get_summary`, `get_node_count`, `get_node`, `get_edge_count`, `get_edge`,
`get_diagram_size`, `set_fit`, `get_fit`, `set_zoom`, `get_zoom`, `get_scale`.

## Export and checking

`Rmermaid_view_save_png`, `save_svg`, `to_svg`; `Rmermaid_check`, `Rmermaid_check_message` (a
source checked without a view).

## In text

`Rlabel_set_mermaid`, `Rlabel_get_mermaid`.

Proposed: `MermaidView(source, modifier, fit, zoom, onError)`, with a state giving the kind, the
error and its line, the nodes and edges (for an app that links them to its own data) and the
diagram's size; `toSvg()`/`savePng(path)` on the state; `Mermaid.check(source)` as a plain
function; `MarkdownText(…, mermaid = true)` over `Rlabel_set_mermaid`.

## Deliverables

- [x] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../../api-coverage.md#ceiling) as not needed).
- [x] Tests for what each binding does, headless where it can be (each kind, an error and its line,
      SVG export, a diagram inside Markdown).
- [x] A sample shows it only where an existing sample already fits (`samples/notes`' Markdown). (None does: see the resolution.)
- [x] [`api-coverage.md`](../../api-coverage.md) updated when it closes: the header rows, the widget
      types, the totals and the ceiling.

## Resolution

Built on 2026-12-13.

- **`MermaidView(source, modifier, fit, zoom, state)`**: `MermaidFit.Width` (down to the width, the
  default), `None` (its own size, for a scrolling box) and `Contain`; `zoom` kept within 0.25 to 8.
- **`MermaidViewState`**, read once the text is the view's: `kind` (`MermaidKind`: `None`,
  `Flowchart`, `Sequence`, `State`, `Pie`), `error` (`MermaidError(line, message)`), `summary` (the
  accessible name), `nodes` (`MermaidNode(id, label, bounds)`), `edges` (`MermaidEdge(from, to,
  label)`, indices of `nodes`), `diagramSize`; and `scale`, read when the fit or the zoom changes and
  each frame. `toSvg()`, `saveSvg(path)` and `savePng(path)` export it.
- **`Mermaid.check(source)`**: `MermaidCheck(kind, error)` without a view (`Rmermaid_check`, its
  message freed with `Rmemory_free`).
- **`MarkdownText(…, mermaid = true)`** over `Rlabel_set_mermaid`: false shows a `mermaid` block as
  code. It goes before `onLinkClick`, which stays the last parameter for a trailing lambda.
- **Not needed** (`never-mapped.txt`): `Rmermaid_view_create` (every widget is made with
  `Rwidget_create`), the getters `get_source`, `get_fit`, `get_zoom` and `Rlabel_get_mermaid`.
  **Written off**: `Rmermaid_view_load_file`; the app reads a `.mmd` file into `source`, as it does a
  document's text elsewhere.
- **Tests**: `MermaidViewTest` (6): a flowchart's nodes, edges, summary and size; an error with its
  line, then a sequence diagram and a pie read again; fit and zoom, and the zoom's range; SVG
  exported and saved; `Mermaid.check`; `MarkdownText`'s diagrams on and off. `MarkdownTextTest`
  passes unchanged.
- **No sample**: the Markdown the samples show (`themes`' notes) has no diagram to draw, and
  `samples/notes` shows no Markdown; none was changed.
- `api-coverage.md`: 1,257 of the 1,335 functions a Compose binding can use (94%), 58 of 62 widget
  types.
