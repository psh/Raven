---
status: on-hold
---

# Propose the NodeGraph view changed callback upstream

> **On hold (2026-12-01).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: NodeGraph view changed callback](../archive/0398-raven-nodegraph-view-changed-callback.md) built in commit `fc8be3d` (spec section 11, change 37), so any application can follow a NodeGraph's view, as the PdfView's zoom callback lets it follow a PDF's. It doesn't mention compose-raven. Planned in [Widget extras: NodeGraph's view observed](../archive/0306-widget-extras-nodegraphs-view-observed.md).

**Depends on:** [Raven: NodeGraph view changed callback](../archive/0398-raven-nodegraph-view-changed-callback.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_tools.h`, the change in `src/widgets/node_graph.c`, the test in `tests/test_tools.c`, the C test, the reference's entries, and the bindings regenerated against upstream's headers.
