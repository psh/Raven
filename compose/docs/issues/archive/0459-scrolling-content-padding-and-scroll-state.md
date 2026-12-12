---
status: closed
---

# Scrolling: content padding and scroll state

Build the rest of [Scrolling and lazy lists](../../spec.md#scrolling-and-lazy-lists-compose-parity): `contentPadding` on the lazy lists and grids, `LazyItemScope`'s `fillParentMax*`, and Compose's scroll state members. The yardstick finds `contentPadding` in about 4.5% of files (`LazyColumn` 3.1%, `LazyVerticalGrid` 1.0%, `LazyRow` 0.4%). Built after [Raven: justify, line spacing and slot sizes](0454-raven-justify-line-spacing-and-slot-sizes.md), which makes a ScrollBox's content padding and its fraction of the viewport. From [Compose parity: scrolling and lazy lists](0440-compose-parity-scrolling-and-lazy-lists.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `contentPadding: PaddingValues` on `LazyColumn`, `LazyRow`, `LazyVerticalGrid` and `LazyHorizontalGrid`, as `Rscroll_box_set_content_padding`, start and end following right-to-left; `LazyListState`'s positions and `layoutInfo` (its `beforeContentPadding` and `afterContentPadding`) counting it, and the windowing's estimates too.
- [x] `fillParentMaxWidth(fraction)`, `fillParentMaxHeight(fraction)` and `fillParentMaxSize(fraction)` in `LazyItemScope` (and the grid's item scope), as the slot fraction of the viewport.
- [x] `ScrollState.maxValue` and `viewportSize`; `canScrollForward`, `canScrollBackward`, `isScrollInProgress`, `scrollBy(delta)` and `animateScrollBy(delta)` on `ScrollState`, `LazyListState` and `LazyGridState`, each implementing `ScrollableState`; polled each frame as `value` is, with `isScrollInProgress` true while the box glides or the user's wheel or finger scrolls it. Tests for each, the glide driven by the test clock.
- [x] Spec section 12: `maxValue` and `isScrollInProgress` out of the `ScrollState` text; rows in for staggered grids, snapping, `reverseLayout` and `rememberPagerState(initialPageOffsetFraction)` not offered.
- [x] Proved by the yardstick: `contentPadding`, `fillParentMaxWidth`, `scrollBy` and `ScrollableState` out of the gaps, and how the corpora use it (a corpus file with a padded `LazyColumn`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **`contentPadding`** on `LazyColumn`, `LazyRow`, `LazyVerticalGrid` and `LazyHorizontalGrid`, third as in Compose (the grids' internal calls now name the arrangement), as Raven's content padding. Its start is given as the left, which Raven's mirror puts on the right under right-to-left.
- **The state's coordinates**: `LazyListState` keeps the box's offset as its scroll position and measures the items' places from where the first starts, after the padding before. So `scrollToItem(0)` shows the padding, and `scrollToItem(i, o)` reads back as `(i, o)`, as in Compose. My first try worked in content coordinates and scrolled the padding away at rest; the tests caught it.
- **The window knows the padding** (`lazyListWindow(padBefore, padAfter)`). It clamps to the items plus the padding, and composes what the view shows, from the padding before the offset. Before, a scroll to the last item stopped the padding short.
- **`layoutInfo`** has `beforeContentPadding` and `afterContentPadding`; `viewportStartOffset` is minus the padding before, and items' offsets are from the scroll position.
- **A grid's cells** share what the padding across leaves.
- **`fillParentMaxWidth`, `fillParentMaxHeight` and `fillParentMaxSize(fraction)`** size the item from the list's size, which the state reads each frame. Raven's slot fraction of the viewport can't reach an item's content inside its item box. Before the list is measured, and in a sticky header, the item fills instead (a section 12 row). The grid's item scope has none, as Compose's hasn't.
- **`ScrollableState`** (foundation.gestures) has `isScrollInProgress`, `canScrollForward`, `canScrollBackward` and `dispatchRawDelta`, with `scrollBy` and `animateScrollBy` as extensions, as in Compose. `ScrollState`, `LazyListState` and `LazyGridState` implement it, each also with an `animateScrollBy` member.
- **`ScrollState.maxValue` and `viewportSize`** are read from the box's children, as Raven reports no content size.
- **`isScrollInProgress`** is true while the box glides or moved since the last frame; the state's own jumps don't count. While it is set and the box's target stays put, the state asks for frames until it clears. A coast moves its target, so it doesn't hold the host. That rule came from `TouchSettingsTest`'s flick, which a first version held past 100 frames under load.
- **`LazyListState.dispatchRawDelta`** reads the box at once, as `ScrollState` does; without that, nothing in a test would frame until the next change.
- Tests: `ContentPaddingTest`, 5 tests: the padding scrolling with the items to the end and back, `layoutInfo`, a padded grid, `fillParentMax*`, a scroll state's extents, scrolling and in-progress through a glide, and a lazy list's `dispatchRawDelta`.
- Full runs: all 1,240 compose tests pass. `TouchSettingsTest`'s trackpad flick still flakes now and then under the heaviest load (every module in parallel), as it did before this ticket; it passes in the foundation suite alone, run twice.
- Later found and fixed (`Rwindow_advance_touch` stepped the coast once, by at most 0.1 s, whatever time it was given): see the commit "Raven: Rwindow_advance_touch steps through all its time". The flick failed 10 times in 10 under CPU load before this ticket too, so it was never this ticket's.
- Yardstick: `contentPadding` no longer restricted on the lists and grids; `fillParentMaxWidth`, `scrollBy`, `animateScrollBy` and `ScrollableState` present; files with any gap 56.0% → 55.9%.
