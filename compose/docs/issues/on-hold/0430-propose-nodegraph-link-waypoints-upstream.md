---
status: on-hold
---

# Propose NodeGraph link waypoints upstream

> **On hold (2026-12-09).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: NodeGraph link waypoints](../archive/0429-raven-nodegraph-link-waypoints.md)
builds (spec section 11, change 40), so any application can route a node graph's links (a layered
layout's lanes, a diagram's channels). It doesn't mention compose-raven.

**Depends on:** [Raven: NodeGraph link waypoints](../archive/0429-raven-nodegraph-link-waypoints.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying `raven_tools.h`, the change in
      `src/widgets/node_graph.c`, the C test, the reference's entries, and the bindings regenerated
      against upstream's headers.
