---
status: open
---

# Scrolling: content padding and scroll state

Build the rest of [Scrolling and lazy lists](../spec.md#scrolling-and-lazy-lists-compose-parity): `contentPadding` on the lazy lists and grids, `LazyItemScope`'s `fillParentMax*`, and Compose's scroll state members. The yardstick finds `contentPadding` in about 4.5% of files (`LazyColumn` 3.1%, `LazyVerticalGrid` 1.0%, `LazyRow` 0.4%). Built after [Raven: justify, line spacing and slot sizes](archive/0454-raven-justify-line-spacing-and-slot-sizes.md), which makes a ScrollBox's content padding and its fraction of the viewport. From [Compose parity: scrolling and lazy lists](archive/0440-compose-parity-scrolling-and-lazy-lists.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `contentPadding: PaddingValues` on `LazyColumn`, `LazyRow`, `LazyVerticalGrid` and `LazyHorizontalGrid`, as `Rscroll_box_set_content_padding`, start and end following right-to-left; `LazyListState`'s positions and `layoutInfo` (its `beforeContentPadding` and `afterContentPadding`) counting it, and the windowing's estimates too.
- [ ] `fillParentMaxWidth(fraction)`, `fillParentMaxHeight(fraction)` and `fillParentMaxSize(fraction)` in `LazyItemScope` (and the grid's item scope), as the slot fraction of the viewport.
- [ ] `ScrollState.maxValue` and `viewportSize`; `canScrollForward`, `canScrollBackward`, `isScrollInProgress`, `scrollBy(delta)` and `animateScrollBy(delta)` on `ScrollState`, `LazyListState` and `LazyGridState`, each implementing `ScrollableState`; polled each frame as `value` is, with `isScrollInProgress` true while the box glides or the user's wheel or finger scrolls it. Tests for each, the glide driven by the test clock.
- [ ] Spec section 12: `maxValue` and `isScrollInProgress` out of the `ScrollState` text; rows in for staggered grids, snapping, `reverseLayout` and `rememberPagerState(initialPageOffsetFraction)` not offered.
- [ ] Proved by the yardstick: `contentPadding`, `fillParentMaxWidth`, `scrollBy` and `ScrollableState` out of the gaps, and how the corpora use it (a corpus file with a padded `LazyColumn`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
