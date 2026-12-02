---
status: open
---

# Lazy lists: keys near the view

Map lazy list keys only near the view, so `items(count) { }` over paged data costs only what is near the screen. Spec: [8: Lazy list extras](../spec.md#lazy-list-extras-phase-5). Planned in [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md).

**Depends on:** [Motion: graphicsLayer](archive/0341-motion-graphicslayer.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] A near-range key map (Compose's `NearestRangeKeyIndexMap`): keys computed and mapped only for a range around the first visible item, in blocks of about 100, rebuilt when the view leaves it; `LazyListItems` no longer computes every key in its `init`; duplicate keys checked within the range.
- [ ] The anchor kept across inserts looked up in the range, falling back to its index; the pinned (focused) item likewise.
- [ ] The size cache limited by count, least recently used first, in place of `retainOnly` over every key.
- [ ] Pure tests of the map on plain numbers, and a list of 100,000 paged items through `runRavenTest` with a counter showing only near keys asked for, scrolled and jumped.
- [ ] The spec's sections checked against what was built.
