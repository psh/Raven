---
status: open
---

# Lazy lists: stickyHeader

Compose's `stickyHeader` for the lazy lists. Spec: [8: Lazy list extras](../spec.md#lazy-list-extras-phase-5). Planned in [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md).

**Depends on:** [Lazy lists: keys near the view](archive/0342-lazy-lists-keys-near-the-view.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `LazyListScope.stickyHeader(key, contentType) { }`: the header of the current section held at the viewport's start, pushed out by the next one as it arrives.
- [ ] A layer over the list's scroll box holding the stuck header, composed only there while stuck, its place in the list a Spacer of its size.
- [ ] Tests: a header stuck, pushed and released, its `rememberSaveable` kept as it moves between the list and the layer, in `LazyColumn` and `LazyRow`.
- [ ] The spec's sections checked against what was built.
