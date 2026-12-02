---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: paul
---

# Widget extras: NodeGraph's view observed

## Question

Whether a Raven callback reports the user's pans and zooms of a NodeGraph, so `NodeGraphState`'s view can be observable state rather than read on demand, over [Specialist widgets: NodeGraph, the composable](archive/0281-specialist-widgets-nodegraph-the-composable.md). From [compose-raven phase 5 widgets](maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified), raised by [Specialist widgets: NodeGraph](archive/0276-specialist-widgets-nodegraph.md).

## Resolution

Resolved on 2026-12-01, with the user, in one round.

- **Built, not ruled out**, though no sample needed it: a small fork change, the same as PdfView's zoom callback, so the view is observable state as `MapViewState`'s and `PdfViewState`'s are.
- **Fork change: a NodeGraph's view changed.**
  ```c
  typedef void (*RNodeGraphViewChangedCallback)(Rid graph, float center_x, float center_y, float zoom, void* user_data);
  void Rnode_graph_set_view_changed_callback(Rid graph, RNodeGraphViewChangedCallback callback, void* user_data);
  ```
  Called when the user pans or zooms (the wheel, the keys, a pinch, a middle-button or Alt drag), not for `Rnode_graph_set_view` or `Rnode_graph_frame_all`. It reports the target view, as `Rnode_graph_get_view` does, not each frame of the zoom's glide; once per change, so once per mouse move in a drag. It has a C test.
- **`NodeGraphState.view: NodeGraphView`**, one observable `var` replacing the `view()` function and `setView(x, y, zoom)`: Raven's callback writes it on a user change, the app sets it to move the graph, and after `frameAll()` it reads Raven's new view. A view set before the graph is shown is applied once it is. `samples/studio`'s `addNode` reads `graphState.view.center`.
- **`rememberNodeGraphState(center = Offset.Zero, zoom = 1f)`**, saveable as `PdfViewState` is.
- **Proof**: `samples/studio` gains a zoom readout ("100%") in its toolbar that follows the wheel. Headless tests send Raven's view callback as its callback and check `view` follows it, that a view the app sets isn't echoed back, and that `frameAll` updates `view`. Batch 17's sample or test app is still chosen in [Widget extras: printing's result](../0307-widget-extras-printings-result.md).
