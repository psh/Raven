---
status: closed
---

# samples/studio

Port Raven's `examples/studio`. Spec: [10: samples/studio](../../spec.md#samplesstudio-phase-5). Planned in
[Specialist widgets: Timeline](0277-specialist-widgets-timeline.md) and [Specialist widgets: NodeGraph](0276-specialist-widgets-nodegraph.md).

**Depends on:** [Specialist widgets: Timeline, the composable](0283-specialist-widgets-timeline-the-composable.md) and [Specialist widgets: NodeGraph, the composable](0281-specialist-widgets-nodegraph-the-composable.md).

## Deliverables

- [x] `samples/studio`: the node graph (typed pins, loops refused, the selection shown and coloured from the ColorPicker), the timeline (tracks, clips, keys, markers, Play, Pause, Loop, the time), the presets from a ComboBox.
- [x] A headless test checking each control.
- [x] No port gaps (the XML live reload has no counterpart); the roadmap's sample table and `api-coverage.md` updated.

## Resolution

Built on 2026-11-28, in `samples/studio`.

- **The graph**: the C example's six nodes and six links, its three pin types and their shapes.
  - `canLink` refuses a link when what it feeds already reaches where it comes from (a walk over
    the app's links).
  - Delete removes the node and its links.
  - The selection's label: none, the title, or the count. The `ColorPicker` tints the selected
    nodes.
  - "Add a node" makes "Remap N" about the middle of the view, with a slider inside, selected
    alone. "Show all" is `frameAll`.
  - Noise's slider, the ramp's box and checkbox, and each added node's slider are the graph's
    `content`, their values hoisted.
  - The Time node's `clock.svg` comes through `composeResources/`.
- **The timeline**: four tracks, 14 clips and keys, two markers, the playhead at 2.5 s, looping.
  - Play/Pause follows `TimelineState.isPlaying`, and starts again from the start at the end. The
    time label reads `m:ss:ff`.
  - Moves and deletes go through the app's lists, a marker's too.
- **Look and theme**:
  - The Look box sets both widgets' `preset`.
  - The Theme box's seven entries are looks, dark or light, in an application-level
    `RavenTheme` (`StudioApp`, shared by `main` and the test).
- **Two additions to Timeline for it**: `TimelineItem.Key`'s `label` and `color`, and
  `TimelineMarker`'s `color` (the example's "Land" key and orange "Act 2"), in the spec and the
  XML translator too.
- **No port gaps**: the XML live reload has no counterpart, as the spec says.
- **`StudioTest`** (6):
  - the graph and its node bodies (the knob's value, the checkbox, the ramp's box);
  - a loop refused and a link taken, by drags;
  - the selection's label, the tint of the selected nodes and not the others, Delete with links;
  - a node added and selected with its slider, Show all framing;
  - Play, Pause and the label, Play from the start at the end;
  - the look on both widgets, and the theme changing Raven's look.
- The roadmap's sample table, `compose/README.md` and `api-coverage.md` (the NodeGraph and
  Timeline rows) name it.
