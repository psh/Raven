---
status: open
---

# Pagers: lazy pages

Pagers compose only the pages near the one shown. Spec: [8: Pagers](../spec.md#pagers-phase-5) and section 12. Planned in [Lists at scale, continued: lazy pages](archive/0294-lists-at-scale-continued-lazy-pages.md).

**Depends on:** [Lazy lists: animateItem](archive/0344-lazy-lists-animateitem.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] Every page an empty Box as its Carousel child; content composed for the current page ±1 plus `beyondViewportPageCount` on each side.
- [ ] `key: ((page: Int) -> Any)? = null` and `beyondViewportPageCount: Int = 0` on both pagers; a page leaving the window disposed, its `rememberSaveable` kept by a `SaveableStateHolder` under its key (its index without one).
- [ ] An empty page's Box taking the size its page last had, or the average of those measured.
- [ ] Tests: a counter of composed pages, a swipe with `performMouseInput` finding the next page ready, Home and End showing their page in the same frame, `rememberSaveable` coming back, the size held; `samples/carousel` unchanged.
- [ ] The spec's sections checked against what was built; `api-coverage.md`'s Carousel row updated.
