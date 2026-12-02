---
status: closed
---

# Lazy lists: keys near the view

Map lazy list keys only near the view, so `items(count) { }` over paged data costs only what is near the screen. Spec: [8: Lazy list extras](../spec.md#lazy-list-extras-phase-5). Planned in [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md).

**Depends on:** [Motion: graphicsLayer](archive/0341-motion-graphicslayer.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] A near-range key map (Compose's `NearestRangeKeyIndexMap`): keys computed and mapped only for a range around the first visible item, in blocks of about 100, rebuilt when the view leaves it; `LazyListItems` no longer computes every key in its `init`; duplicate keys checked within the range.
- [x] The anchor kept across inserts looked up in the range, falling back to its index; the pinned (focused) item likewise.
- [x] The size cache limited by count, least recently used first, in place of `retainOnly` over every key.
- [x] Pure tests of the map on plain numbers, and a list of 100,000 paged items through `runRavenTest` with a counter showing only near keys asked for, scrolled and jumped.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`LazyListItems(content, near)`** keeps the keys of `nearRange(near, count)` only: the 100-item block of `near` with one block each side (`LazyKeyBlock`), checked for duplicates there, with `keyNear` (null outside) and `keyOf` (cached inside, asked of the app outside); `indexOf` finds keys in the range. `LazyList` makes new items when `firstVisibleItemIndex` enters another block (a `derivedStateOf` of the block). This replaces the "every key" fix `samples/board` needed, keeping its point: keys asked about by the state are those the items were made with.
- **Sizes**: `LazyPlaces` counts an item outside the range as the estimate without asking for its key; `LazySizes.trimTo(2000)` keeps the most recently measured in place of `retainOnly` over every key.
- **The anchor and the focused item**: looked up in the range, falling back to their index (`pinnedIndex` kept beside `pinnedKey`).
- **Tests**: `LazyKeyRangeTest` (4): the range on plain numbers, items knowing only their range's keys, duplicates checked within the range, and a `LazyColumn` of 100,000 items asking for under 1,000 keys, under 3,000 after a jump to 60,000, and under 1,000 more while scrolling. `LazyListWindowTest`'s size test now covers `trimTo`. Every module's `macosArm64Test` passes (`MapViewTest`'s tile cancellation failed once and passed on a rerun: timing).
