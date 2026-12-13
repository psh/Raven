---
status: open
---

# Coverage: Mermaid

Raven 0.3.1 draws Mermaid diagrams (flowchart, sequence, state, pie): in a MermaidView
(`R_WIDGET_MERMAID_VIEW`), and in Markdown's fenced `mermaid` blocks and Labels. Bind the view as a
composable and let `MarkdownText` draw the diagrams.

**Depends on:** [Merge Raven 0.3.1 into compose-raven](archive/0509-merge-raven-0-3-1-into-compose-raven.md).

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

- [ ] Each function above bound, or written off in this ticket with its reason (then counted in
      [Ceiling](../api-coverage.md#ceiling) as not needed).
- [ ] Tests for what each binding does, headless where it can be (each kind, an error and its line,
      SVG export, a diagram inside Markdown).
- [ ] A sample shows it only where an existing sample already fits (`samples/notes`' Markdown).
- [ ] [`api-coverage.md`](../api-coverage.md) updated when it closes: the header rows, the widget
      types, the totals and the ceiling.
