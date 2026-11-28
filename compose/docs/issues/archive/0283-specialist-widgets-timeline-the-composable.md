---
status: closed
---

# Specialist widgets: Timeline, the composable

Bind Raven's Timeline as `Timeline(tracks, state, ...)` with controlled edits and a `TimelineState`.
Spec: [8: Timeline](../../spec.md#timeline-phase-5) and section 12. Planned in [Specialist widgets: Timeline](0277-specialist-widgets-timeline.md).

**Depends on:** [Specialist widgets: NodeGraph extras](0282-specialist-widgets-nodegraph-extras.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `TimelineTrack`, `TimelineItem` (`Clip`, `Key`), `TimelineMarker`, `TimelinePreset`; the lists diffed by key against `Rtimeline_*`'s tracks and items.
- [x] The controlled edits: `onItemChange` over the changed callback, `onItemDelete`, the selection; refused edits reverting; `onItemActivate`.
- [x] `TimelineState`: `time` and `isPlaying` following the time callback, `play`, `pause`, `seek`, `loop`, `setView`, `view()`.
- [x] The settings: `duration`, `frameRate`, `snapping`, `preset`, `headerWidth`, `rulerHeight`, `trackHeight`.
- [x] Headless tests: each edit taken and refused, items added, moved and removed by key, markers, the selection, playing and seeking.
- [x] The XML translator's `<Timeline>` and its children.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the Timeline row and the numbers).

## Resolution

Built on 2026-11-28.

- **ui**:
  - `WidgetModel` and `WidgetModelShown` in `Binding.kt`, the controlled whole model, now shared
    by `NodeGraph` (renamed from `NodeGraphShown`) and `Timeline`. `NodeGraph`'s model is now a
    data class, so a recomposition with the same lists changes nothing.
  - `TimelineBinding.kt`: the time, changed, selection, activated and removed callbacks (removed
    registered only while listened to), and `TimelineGestureEnded`. That is one Raven action,
    `compose-raven.timeline.gesture`, bound once and set on every timeline; the sender's user
    handle names its node. It marks the model.
- **foundation's `Timeline.kt`**:
  - `TimelineItem.Clip` and `.Key`, `TimelineTrack`, `TimelineMarker`, `TimelinePreset`,
    `TimelineState` and `Timeline`.
  - Each sync:
    - forgets the items the user deleted;
    - makes tracks again from the first out of place, with their items;
    - moves items between tracks in place, by key, and makes one again when its kind changes or
      its colour goes back to unspecified (Raven can't unset either);
    - reads back each item's place and the selection.
  - Raven's changed callback fires as an item is dragged, so the items it names are collected and
    reported once the gesture ends. Nothing is synced while a gesture is under way.
  - `TimelineState`: `time` and `isPlaying`, read on the time callback and once a frame (Raven
    reports no end of playing); `play`, `pause`, `seek`, `loop`, `setView`, `view()`.
- **Two changes to the spec**:
  - `onItemChange`'s `trackKey` is `Any?`, null for a marker, which the user drags too.
  - The header's mute and lock toggles stay Raven's: it reports neither (only an action), and has
    no getter for the lock. The app's `locked` and `muted` are set when they change.
- **`TimelineTest`** (4):
  - tracks, items and markers by key: an item moved to another track in place, a marker moved,
    tracks reordered;
  - a drag reported once, on release, to another track too, and a refused drag reverting;
  - the selection taken and set by the app; Delete without `onItemDelete`; a refused delete and a
    taken one; activation;
  - `TimelineState`: the time and view asked for before it is shown, the time read once a frame,
    play and pause, a seek kept within the sequence.
- **The XML translator**:
  - `<Timeline>` becomes hoisted tracks (keyed by their order), markers and a selection, with an
    `onItemChange` that moves clips and keys between tracks and moves markers.
  - `Time`, `Loop`, `Playing` and `ViewStart`/`ViewEnd` go to a `rememberTimelineState`.
    `FrameRate` (or `Fps`) defaults to Raven's 0.
  - `Color` is now marked used by both the node graph and the timeline: the examples check, which
    compiles `examples/studio`'s translation, caught it.
- **`api-coverage.md`**: the Timeline row built; 870 of 1,709 functions (51%), 54 of 58 widget
  types.
