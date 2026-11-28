---
status: closed
---

# Specialist widgets: NodeGraph, the composable

Bind Raven's NodeGraph as `NodeGraph(nodes, links, ...)` with controlled edits and a
`NodeGraphState`. Spec: [8: NodeGraph](../../spec.md#nodegraph-phase-5) and section 12. Planned in [Specialist widgets: NodeGraph](0276-specialist-widgets-nodegraph.md).

**Depends on:** [samples/pdf](0280-samples-pdf.md), the ticket before it in phase 5's implementation sequence (batch nine follows batch ten).

## Deliverables

- [x] `GraphNode`, `GraphPin`, `GraphLink`, `PinRef`, `PinType`, `NodeGraphPreset`; the lists diffed by key against `Rnode_graph_*`'s nodes, pins and links.
- [x] The controlled edits: `onNodeMove`, `canLink` over the connect callback, `onLink`, `onUnlink`, `onNodeDelete`, the selection; refused edits reverting.
- [x] `content` composed in each node's content.
- [x] The events: `onNodeActivate`, `onContextMenu`, `onCanvasActivate`, `onWireDrop`, `onPinClick`.
- [x] `NodeGraphState`: `frameAll`, `setView`, `view()`, `toCanvas`, `fromCanvas`; `preset`, `pinTypes`, `readOnly`, `grid`, `flow`.
- [x] Headless tests: each edit taken and refused, the selection, nodes and links added, changed and removed by key, content composed, each event.
- [x] The XML translator's `<NodeGraph>` and its children.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the NodeGraph row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui**:
  - `NodeGraphBinding.kt`: `NodeGraphShown`, the whole model as one controlled value whose check
    always shows the composed model again; and the events. `NodeGraphCanLink` returns the answer
    to Raven. Linked, unlinked, moved, selection and removed mark the model.
  - `Event` takes an optional unregister, and `bindRegistered` registers a callback only while it
    has a handler. Raven's Delete key, right button, canvas double click and pin click all behave
    differently when a callback is there.
  - `ChildKind.Placed` with a `ChildPlacer`, and `RavenPlacedContentNode(kind, slotKey)`: a child
    is put wherever its parent's placer says, by key, rather than among the widget's children.
- **foundation's `NodeGraph.kt`**:
  - `GraphNode`, `GraphPin`, `GraphLink`, `PinRef`, `PinType` (with `PinShape`),
    `NodeGraphPreset`, `NodeGraphView`, `NodeGraphState`, and `NodeGraph`.
  - A mirror keeps Raven's node and pin ids by key. Each sync forgets the nodes the user deleted,
    removes and adds nodes by key, and changes the rest in place.
  - Positions, links and the selection are read back from Raven and changed only where they
    differ, so refused edits revert.
  - Pins are named by their keys. From the first pin out of place, that side's pins are made again.
  - A node whose colour goes back to unspecified is made again, as Raven can't unset a colour.
  - Each node's body is a content node placed by key. It leaves its node before Raven would
    destroy it (a node removed, or deleted by the user), and is placed again if the node is made
    again.
- **One change to the spec**: `flow: Boolean? = null` (always, never, or Raven's own: while the
  pointer is over the graph). `Rnode_graph_set_flow_visible` can't give back Raven's default, so a
  plain `false` would have lost it.
- **`NodeGraphTest`** (7), with the user's input injected:
  - nodes, pins and links diffed by key, nodes changed in place;
  - a move taken, and a refused move reverting;
  - `canLink` refusing, a link taken, a refused unlink made again, an unlink taken;
  - the selection taken, refused, and set by the app;
  - Delete without `onNodeDelete`; a refused delete making the node again with its body alive and
    its link; a delete taken;
  - activation, the context menu on a node and on the canvas, a canvas double click, a wire
    dropped, and a pin click once listened to;
  - `NodeGraphState`: a view asked for before the graph is shown, `view()`, the conversions both
    ways, `frameAll`.
- **The XML translator**: `<NodeGraph>` becomes hoisted lists and a selection.
  - `<Type>` gives `pinTypes`, and `Preset`, `ReadOnly`, `Grid` and `Flow` become parameters.
  - Moves and links change the lists. A node's widgets are composed in `content` by node key.
  - A link to an unknown pin is left out with a warning. The view's attributes are noted for
    `NodeGraphState`.
- **`api-coverage.md`**: the NodeGraph row built; 819 of 1,709 functions (47%), 53 of 58 widget
  types.
