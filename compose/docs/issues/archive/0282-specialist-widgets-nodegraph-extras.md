---
status: closed
---

# Specialist widgets: NodeGraph extras

Bind NodeGraph's rarer extras, left out of the composable's first version: pin tags (`Rnode_graph_set_pin_tag`, `_set_pin_tag_lit`, `_get_tag_at`), pin emphasis, a pin's label width, hidden links (`_set_link_hidden`, `_set_link_shown`), shown and hidden nodes, and a badge's colour. Spec: [8: NodeGraph](../../spec.md#nodegraph-phase-5). Planned in [Specialist widgets: NodeGraph](0276-specialist-widgets-nodegraph.md).

**Depends on:** [Specialist widgets: NodeGraph, the composable](0281-specialist-widgets-nodegraph-the-composable.md).

## Deliverables

- [x] Each extra as a field of `GraphPin`, `GraphLink` or `GraphNode` (`tag`, `tagLit`, `emphasis`, `labelWidth`, `hidden`, `shown`, `badgeColor`), diffed as the others are, and a click on a tag reported if Raven reports one.
- [x] Headless tests for each.
- [x] Spec section 8 and section 12's row updated; `api-coverage.md` updated.

## Resolution

Built on 2026-11-28, in foundation's `NodeGraph.kt`.

- **`GraphPin`**: `tag`, `tagLit` and `emphasis` (a new `PinEmphasis`: `Dimmed`, `Normal`,
  `Highlighted`). These three change in place. A change of the pin's key, label, type or
  `multiple` still makes it again, with its links.
- **`GraphLink`**: `hidden` and `animateIn`.
  - The mirror knows a link by its two ends, so a hidden link is the same link, hidden in place.
  - `onUnlink` reports the app's own `GraphLink`, flags and all, so `links - it` removes it.
- **`GraphNode`**: `badgeColor` (unspecified gives back the look's, through Raven's negative
  colour) and `animateIn`.
- **Two departures from the ticket's list**:
  - The label width is `NodeGraph(pinLabelWidth: Dp)`, not a pin's field: Raven has one width
    for every label in a graph.
  - "Shown" is `animateIn = true` on nodes and links. `set_node_shown`/`set_link_shown` only skip
    the pop-in of something new, and a `shown = false` would read as hidden.
- **No tag click**: Raven has no callback for one, and a click on a tag isn't a pin click (tried
  with `onPinClick`). `Rnode_graph_get_tag_at` stays unbound.
- **`NodeGraphTest`** (+2):
  - a tag found beside its pin and taken away, the pin kept;
  - a hidden link kept but never under the pointer, and shown again;
  - the label width through Raven's getter;
  - an unlink reporting the app's hidden link.
- **`api-coverage.md`**: 827 of 1,709 functions (48%).
