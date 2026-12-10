---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: scrolling and lazy lists

## Question

How compose-raven offers Compose's scrolling: `Modifier.verticalScroll` and `horizontalScroll` (the yardstick's ninth-largest gap, 5% of files), which reopens section 12's choice of `VerticalScroll {}` and `HorizontalScroll {}` containers; `contentPadding` on `LazyColumn`, `LazyRow` and the lazy grids; scrollbars (`VerticalScrollbar`, `rememberScrollbarAdapter`); `fillParentMaxWidth`; staggered grids; and the scroll state section 12 lacks (`ScrollState.maxValue`, `isScrollInProgress`, `PagerState`'s offsets). Over Raven's scroll box, whose bars are its own. From [Compose parity](0431-compose-parity.md), proposed by [Compose parity: a yardstick](archive/0432-compose-parity-a-yardstick.md).
