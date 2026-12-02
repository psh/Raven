---
status: open
---

# Raven: NodeGraph view changed callback

Report the user's pans and zooms of a NodeGraph, so its view can be followed without reading it on demand. Spec: [11: change 37](../spec.md#11-required-raven-changes). Planned in [Widget extras: NodeGraph's view observed](archive/0306-widget-extras-nodegraphs-view-observed.md).

**Depends on:** [WebView: bridge, onNavigate and nativeHandle](archive/0397-webview-bridge-onnavigate-and-nativehandle.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `typedef void (*RNodeGraphViewChangedCallback)(Rid graph, float center_x, float center_y, float zoom, void* user_data)` and `Rnode_graph_set_view_changed_callback`, in `raven_tools.h`: called when the user pans or zooms (the wheel, the keys, a pinch, a middle-button or Alt drag), not for `Rnode_graph_set_view` or `Rnode_graph_frame_all`; the target view, as `Rnode_graph_get_view` gives it, not each frame of the glide.
- [ ] A C test: a wheel zoom and a middle-button drag (through `Rwindow_inject_*`) reported, `Rnode_graph_set_view` and `frame_all` not.
- [ ] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 37 marked made.
