---
status: open
---

# Nested scroll: nestedScroll and the drawn scroll position

Compose's nested scroll over the scroll hook, and the scroll position as drawn. Spec: [8: Nested scroll](../spec.md#nested-scroll-phase-5) and section 12. Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Raven: scroll box drawn offset and animated offset](archive/0329-raven-scroll-box-drawn-offset.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Modifier.nestedScroll(connection)` and `NestedScrollConnection.onPreScroll(available, source)` and `onPostScroll(consumed, available, source)`, with `NestedScrollSource.UserInput` and `SideEffect`, for the scroll box under `VerticalScroll`, `HorizontalScroll`, `LazyColumn` and `LazyRow`: the box's hook walks the connections of its node's ancestors, pre outermost first, post innermost first.
- [ ] `ScrollState.value` (and `LazyListState`'s first visible item and offset) following `Rscroll_box_get_drawn_offset` every frame while the box glides.
- [ ] `animateScrollTo` and `animateScrollToItem` gliding with `Rscroll_box_animate_offset` and returning when the glide settles.
- [ ] Headless tests: a header taking part of a wheel step before the list (pre) and the rest after it (post), a glide's steps as `SideEffect`, a scrollbar drag not offered, `value` between targets mid-glide with `autoAdvance` off, `animateScrollTo` returning when settled.
- [ ] The spec's sections checked against what was built; `api-coverage.md` updated (the scroll-linked effects row).
