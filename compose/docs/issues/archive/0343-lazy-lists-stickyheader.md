---
status: closed
---

# Lazy lists: stickyHeader

Compose's `stickyHeader` for the lazy lists. Spec: [8: Lazy list extras](../spec.md#lazy-list-extras-phase-5). Planned in [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md).

**Depends on:** [Lazy lists: keys near the view](archive/0342-lazy-lists-keys-near-the-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `LazyListScope.stickyHeader(key, contentType) { }`: the header of the current section held at the viewport's start, pushed out by the next one as it arrives.
- [x] A layer over the list's scroll box holding the stuck header, composed only there while stuck, its place in the list a Spacer of its size.
- [x] Tests: a header stuck, pushed and released, its `rememberSaveable` kept as it moves between the list and the layer, in `LazyColumn` and `LazyRow`.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`LazyListScope.stickyHeader(key, contentType) { }`**: `LazyListItems` records the headers' indices. The stuck header is the last at or before the first visible item, once past its own place (`firstVisibleItemScrollOffset > 0`, or a later item first), pushed back by the next header's offset when it is closer than the stuck header's size (`layoutInfo`).
- **The layer**: a list with headers is a `Box` holding its scroll box (filling it) and the layer; its modifier is split by `splitAroundWidget`, so a test tag stays on the scroll box. A list without headers is unchanged.
- **State**: each header in the window is movable content keyed by its key (holding its `SaveableStateProvider`), called in its list slot or in the layer; while stuck, its slot is a `Spacer` of its measured size (`LazyListState.sizeOf`). `rememberSaveable` and `remember` both survive the move.
- **Tests**: `StickyHeaderTest` (3): a header stuck, pushed 10 dp by the next and released back to its place (and the next section's holding the start), its saved state moving between the list and the layer, and a `LazyRow`'s headers. Every module's `macosArm64Test` passes.
