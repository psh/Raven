---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: scrolling and lazy lists

## Question

How compose-raven offers Compose's scrolling: `Modifier.verticalScroll` and `horizontalScroll` (the yardstick's ninth-largest gap, 5% of files), which reopens section 12's choice of `VerticalScroll {}` and `HorizontalScroll {}` containers; `contentPadding` on `LazyColumn`, `LazyRow` and the lazy grids; scrollbars (`VerticalScrollbar`, `rememberScrollbarAdapter`); `fillParentMaxWidth`; staggered grids; and the scroll state section 12 lacks (`ScrollState.maxValue`, `isScrollInProgress`, `PagerState`'s offsets). Over Raven's scroll box, whose bars are its own. From [Compose parity](../maps/0431-compose-parity.md), proposed by [Compose parity: a yardstick](0432-compose-parity-a-yardstick.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Scrolling and lazy lists](../../spec.md#scrolling-and-lazy-lists-compose-parity),
widening [section 11, change 41](../../spec.md#11-required-raven-changes), with **scroll layer**
added to `compose/GLOSSARY.md`, and filed as
[Scrolling: scroll layers and scrollbars](../0458-scrolling-scroll-layers-and-scrollbars.md) and
[Scrolling: content padding and scroll state](../0459-scrolling-content-padding-and-scroll-state.md);
[Raven: justify, line spacing and slot sizes](../0454-raven-justify-line-spacing-and-slot-sizes.md)
grew to carry this area's Raven change.

- **`verticalScroll` and `horizontalScroll`** are a scroll layer, a ScrollBox at their place in the
  chain, as size layers are: before it sizes the viewport, after it goes on the content, as
  Compose's rule is. `VerticalScroll {}` and `HorizontalScroll {}` stay as extras.
- **Scrollbars are Raven's own**: Compose's scrollbar API compiles and draws nothing, so the user
  sees one bar where the code asks for one. Chosen over a Raven change to hide a box's bars and
  draw a separate scrollbar, large for 0.9%.
- **`contentPadding`**: a Raven ScrollBox content padding, added to change 41 (unbuilt), default 0.
  Chosen over growing the list's spacers and padding every item, which differs for grids.
- **`fillParentMax*`**: change 41's slot fraction, which in a ScrollBox is of the viewport.
- **Scroll state**: `maxValue`, `viewportSize`, `canScroll*`, `isScrollInProgress`, `scrollBy`,
  `animateScrollBy` and `ScrollableState`, polled per frame; no Raven change.
- **Ruled out**, each a section 12 row: staggered grids, snapping and `flingBehavior`,
  `reverseLayout`, `rememberPagerState(initialPageOffsetFraction)`.
