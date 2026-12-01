---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Lists at scale, continued: lazy pages

## Question

Whether `HorizontalPager` / `VerticalPager` compose only the pages near the one shown (`beyondViewportPageCount`), for pagers of many pages; today every page is composed, over Raven's Carousel, which holds every page as a child. What Raven needs for it, if anything. From [compose-raven phase 5 widgets](../maps/0241-compose-raven-phase-5-widgets.md#not-yet-specified), raised by [Overlays and pagers: Carousel](0242-overlays-and-pagers-carousel.md).

## Resolution

- **Lazy pages, with no Raven change**: every page keeps an empty Box as its Carousel child, so Raven's dots, page count, swipes, keys and autoplay work as before. Content is composed only for the current page ±1, plus `beyondViewportPageCount` more on each side. Raven shows the neighbouring page from the first move of a swipe, so the neighbours are always composed. Raven's page-changed callback runs during event handling, before the frame callback where compose-raven recomposes, so a jump (Home, End, a far dot, the autoplay) composes its page and shows it in the same frame. Raven's Carousel arranges and paints only the page shown and the one coming in, so the empty pages cost a widget each and nothing more.
- **Page state**: `HorizontalPager` and `VerticalPager` gain Compose's `key: ((page: Int) -> Any)? = null` and `beyondViewportPageCount: Int = 0`. A page leaving the window is disposed, so its `remember` is lost, as in Compose. Its `rememberSaveable` is kept by a `SaveableStateHolder` under its key (its index without one) and comes back with it, as lazy list items' does. With keys, pages that move keep their state.
- **Steady size**: Raven sizes the Carousel to its largest child, and an empty Box measures as 0. So each empty page's Box takes the size its page had when last composed, or the average of the pages measured (0 before any are), and a pager that wraps its content keeps its size, as the lazy list's Spacers do.
- **Scale**: one empty Raven widget and one dot per page, which is fine into the thousands. The spec notes to turn `indicators` off for many pages. A Carousel with a virtual page count, for tens of thousands of pages, is a Raven change nothing needs, so there is none and no port-gap row.
- **Proof**: tests through `runRavenTest`: a counter showing only the current page and its neighbours composed (and `beyondViewportPageCount` widening it); a swipe with `performMouseInput` ([Gestures and drag: pointerInput and drag gestures](0288-gestures-and-drag-pointerinput-and-drag-gestures.md)) with the next page already there; Home and End showing their page in the same frame; `rememberSaveable` back on a page that returns; the size held steady. `samples/carousel` is unchanged. Batch 13's sample or test app is chosen in [Lists at scale, continued: Table extras](../0296-lists-at-scale-continued-table-extras.md).
