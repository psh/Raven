---
status: closed
---

# Raven: NodeGraph view changed callback

Report the user's pans and zooms of a NodeGraph, so its view can be followed without reading it on demand. Spec: [11: change 37](../spec.md#11-required-raven-changes). Planned in [Widget extras: NodeGraph's view observed](archive/0306-widget-extras-nodegraphs-view-observed.md).

**Depends on:** [WebView: bridge, onNavigate and nativeHandle](archive/0397-webview-bridge-onnavigate-and-nativehandle.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `typedef void (*RNodeGraphViewChangedCallback)(Rid graph, float center_x, float center_y, float zoom, void* user_data)` and `Rnode_graph_set_view_changed_callback`, in `raven_tools.h`: called when the user pans or zooms (the wheel, the keys, a pinch, a middle-button or Alt drag), not for `Rnode_graph_set_view` or `Rnode_graph_frame_all`; the target view, as `Rnode_graph_get_view` gives it, not each frame of the glide.
- [x] A C test: a wheel zoom and a middle-button drag (through `Rwindow_inject_*`) reported, `Rnode_graph_set_view` and `frame_all` not.
- [x] One commit on `compose-raven`, the bindings regenerated, the reference updated, spec section 11's change 37 marked made.

## Resolution

Built on 2026-12-02, in commit `fc8be3d`.

- **`RNodeGraphViewChangedCallback`, `Rnode_graph_set_view_changed_callback`** in `raven_tools.h`. The graph notes its target view (as `Rnode_graph_get_view` gives it) before each event and each touch pan or pinch (`rvn_node_graph_pan`, `rvn_node_graph_zoom`), and reports it after if it changed: the wheel, the keys, a pinch, a middle-button or Alt drag (each move), the glide after a fling (its target, on release), a double-click or Home framing the graph. The springs' glide moves only what is drawn, so it isn't reported.
- **Not reported**: `Rnode_graph_set_view` and `Rnode_graph_frame_all` (a flag they set, so that one called from inside an event's callback isn't reported either), the XML's `Zoom`, `CenterX`, `CenterY` and `FrameAll`, and a pending frame at layout.
- **Test**: `test_node_graph_view_changed` in `tests/test_tools.c`: the API's changes not reported; a wheel notch (through `Rwindow_inject_mouse_wheel`) reported once with the view `Rnode_graph_get_view` gives, its glide not; a middle-button drag reported, the last report the view after; a plain move and the API afterwards not. All 108 C tests pass; bindings regenerated (`--check` clean); the reference gains the function.

Spec section 11's change 37 marked made. Upstream proposal: [Propose NodeGraph view changed callback upstream](../on-hold/0399-propose-nodegraph-view-changed-callback-upstream.md), on hold.
