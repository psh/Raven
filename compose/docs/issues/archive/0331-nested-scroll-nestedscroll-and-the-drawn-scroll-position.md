---
status: closed
---

# Nested scroll: nestedScroll and the drawn scroll position

Compose's nested scroll over the scroll hook, and the scroll position as drawn. Spec: [8: Nested scroll](../spec.md#nested-scroll-phase-5) and section 12. Planned in [Gestures and drag: nested scroll](archive/0290-gestures-and-drag-nested-scroll.md).

**Depends on:** [Raven: scroll box drawn offset and animated offset](archive/0329-raven-scroll-box-drawn-offset.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Modifier.nestedScroll(connection)` and `NestedScrollConnection.onPreScroll(available, source)` and `onPostScroll(consumed, available, source)`, with `NestedScrollSource.UserInput` and `SideEffect`, for the scroll box under `VerticalScroll`, `HorizontalScroll`, `LazyColumn` and `LazyRow`: the box's hook walks the connections of its node's ancestors, pre outermost first, post innermost first.
- [x] `ScrollState.value` (and `LazyListState`'s first visible item and offset) following `Rscroll_box_get_drawn_offset` every frame while the box glides.
- [x] `animateScrollTo` and `animateScrollToItem` gliding with `Rscroll_box_animate_offset` and returning when the glide settles.
- [x] Headless tests: a header taking part of a wheel step before the list (pre) and the rest after it (post), a glide's steps as `SideEffect`, a scrollbar drag not offered, `value` between targets mid-glide with `autoAdvance` off, `animateScrollTo` returning when settled.
- [x] The spec's sections checked against what was built; `api-coverage.md` updated (the scroll-linked effects row).

## Resolution

Built on 2026-12-01.

- **`Modifier.nestedScroll(connection)`**, **`NestedScrollConnection`** (`onPreScroll(available, source)`, `onPostScroll(consumed, available, source)`) and **`NestedScrollSource`** (`UserInput`, `SideEffect`) in `compose-raven-ui`'s `raven.compose.ui.input.nestedscroll`. `ScrollFollower` installs the box's scroll hook (change 21) when it attaches, so `VerticalScroll`, `HorizontalScroll`, `LazyColumn` and `LazyRow` all offer their scrolling; the node walks its own chain's and its ancestors' connections, pre outermost first, post innermost first, with Compose's direction (negative towards the end), in dp. The glide's steps are `SideEffect`.
- **The drawn position** (change 22): `ScrollState.value` reads `Rscroll_box_get_drawn_offset` once a frame, as do `LazyListState`'s first visible item, offset and layout info (its windowing stays on the target). A follower now tells the host whether its widget is settling, and a gliding box (or a state behind it) keeps the host from idle, so `waitForIdle` and `awaitIdle` see the settled position.
- **Programmatic scrolls**: `Rscroll_box_set_offset` glides (change 22's correction), so Raven gained `Rscroll_box_jump_to_offset` (`e7000e3`); `scrollTo`, the lazy list's jumps and the test actions jump, and `scrollToEnd`, `bringIntoView` and `performScrollTo` snap the boxes they scrolled. `animateScrollTo` glides with `Rscroll_box_animate_offset` and returns once the box and its state have settled (it jumps with no frame clock, as from `runBlocking`); `animateScrollToItem` glides to an item composed now, else jumps.
- **Tests**: `NestedScrollTest` (5): a collapsing header taking 30 of a 48 dp notch before the list and getting 30 back after it at the top, a touch drag and its glide offered as `UserInput` and `SideEffect`, a scrollbar drag not offered, `value` mid-glide with `autoAdvance` off then settled, and `animateScrollTo` gliding and returning once settled. `ScrollStateTest`, `LazyVirtualisationTest` and the ui-test helpers moved to the jump. Every module's `macosArm64Test` passes.
- Spec section 7 (as built) and change 22; `api-coverage.md` (920 of 1,735, the scroll-linked effects row).
