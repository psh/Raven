---
status: closed
---

# NodeGraph: view observed

Make `NodeGraphState`'s view observable state over change 37. Spec: [8: NodeGraph](../spec.md#nodegraph-phase-5), section 10's [samples/studio](../spec.md#samplesstudio-phase-5) and section 12. Planned in [Widget extras: NodeGraph's view observed](archive/0306-widget-extras-nodegraphs-view-observed.md).

**Depends on:** [Raven: NodeGraph view changed callback](archive/0398-raven-nodegraph-view-changed-callback.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `NodeGraphState.view: NodeGraphView`, one observable `var` replacing `view()` and `setView(x, y, zoom)`: Raven's callback writes it, the app sets it to move the graph, and after `frameAll()` it reads Raven's new view; a view set before the graph is shown is applied once it is.
- [x] `rememberNodeGraphState(center = Offset.Zero, zoom = 1f)`, saveable.
- [x] `samples/studio`: `addNode` reads `graphState.view.center`, and a zoom readout ("100%") in its toolbar follows the wheel.
- [x] Headless tests: Raven's view callback sent as its callback and `view` following it, a view the app sets not echoed back, `frameAll` updating `view`.
- [x] The spec's sections checked against what was built, and `api-coverage.md`'s NodeGraph row.

## Resolution

Built on 2026-12-02.

- **`NodeGraphState.view: NodeGraphView`**, an observable `var`, replaces `view()` and `setView`: Raven's callback (ui's `NodeGraphViewChanged`, `onNodeGraphViewChanged` for the tests) writes it as the user pans and zooms; setting it calls `Rnode_graph_set_view` (or waits for the graph); `frameAll()` reads Raven's new target. The follower also reads the graph's view each frame, which catches what no callback reports (the graph's starting view once laid out, Raven's zoom clamp at 2); equal views don't write the state, so the app's own changes aren't echoed.
- **`NodeGraphState(center, zoom)`** and **`rememberNodeGraphState(center = Offset.Zero, zoom = 1f)`**, saveable (`NodeGraphState.Saver`): a view other than the default, or a restored one, is applied once the graph is shown; the default leaves the graph's own view.
- **`samples/studio`**: `addNode` reads `graphState.view.center`; a zoom readout ("100%%") in the toolbar follows the wheel.
- **Tests**: `NodeGraphTest` (`theStateMovesTheView` rewritten; `theViewFollowsRavensCallbackAndWhatTheAppSetsIsntEchoed`; `aRememberedStateStartsAtItsView`), `StudioTest` (the readout after setting the view and after Show all; `theZoomReadoutFollowsTheWheel` through a real wheel event). Every module's `macosArm64Test` passes; the spec's NodeGraph section and `api-coverage.md`'s NodeGraph row updated.
