---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Lists at scale, continued: lazy list extras

## Question

Which of the lazy list extras to design for `LazyColumn` / `LazyRow`, over [Lists at scale: the lazy list window](0233-lists-at-scale-the-lazy-list-window.md): `stickyHeader`, `Modifier.animateItem`, prefetching ahead of the scroll, and a DSL that keeps intervals and asks for keys and content by index only near the view, so `items(count) { }` over paged data costs only what is on screen (today every key is computed each time the content changes, for the key map). From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **Keys near the view**: as Compose's `NearestRangeKeyIndexMap` does, keys are computed and mapped by index only for a range around the first visible item (blocks of about 100), and the map is rebuilt when the view leaves the range. `LazyListItems` stops computing every key in its `init`. Duplicate keys are checked within the range only, as in Compose. The anchor that keeps the first visible item in place across inserts is looked up in the range and falls back to its index when it isn't there. The size cache is limited by count, dropping the least recently used sizes, instead of `retainOnly` over every key. So `items(count) { }` over paged data costs only what is near the screen. [Lists at scale, continued: lazy grids](../0295-lists-at-scale-continued-lazy-grids.md) shares the map.
- **`stickyHeader(key, contentType) { }`**: the header of the current section (the last one at or before the first visible item) sits at the top of the viewport, and the next header pushes it up as it arrives, as in Compose. The list's scroll box is wrapped with a layer over it. While a header is stuck, it is composed only in that layer, so its state isn't split across two compositions, and its place in the list is a Spacer of its size.
- **`Modifier.animateItem(fadeInSpec, placementSpec, fadeOutSpec)`**, built on batch 12's render transform (spec section 11, change 25; [Raven: render transform](../0338-raven-render-transform.md)) and opacity. An item that moves glides from its old place to its new one, an inserted item fades in, and a removed item stays composed while it fades out, taking no input, as an exiting `AnimatedVisibility` does. Only the items composed near the view animate, as in Compose, and a null spec turns its part off. Batch 13's build depends on batch 12's render transform.
- **No prefetching**: compose-raven composes on the UI thread within the frame and already keeps one item beyond each edge, so composing ahead would only move the cost. There is no `LazyListPrefetchStrategy`, which gets a port-gap row in section 12, and the spec's "Not yet" line goes.
- **Proof**: pure tests of the near-range map on plain numbers, like the lazy list window's own tests, and list tests through `runRavenTest`: 100,000 paged items with a counter showing only near keys were asked for, a header stuck and pushed, and `animateItem` partway through with `autoAdvance` off. Batch 13's sample or test app is chosen in [Lists at scale, continued: Table extras](../0296-lists-at-scale-continued-table-extras.md), its last decision ticket.
