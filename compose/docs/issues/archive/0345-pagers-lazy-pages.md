---
status: closed
---

# Pagers: lazy pages

Pagers compose only the pages near the one shown. Spec: [8: Pagers](../spec.md#pagers-phase-5) and section 12. Planned in [Lists at scale, continued: lazy pages](archive/0294-lists-at-scale-continued-lazy-pages.md).

**Depends on:** [Lazy lists: animateItem](archive/0344-lazy-lists-animateitem.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] Every page an empty Box as its Carousel child; content composed for the current page ±1 plus `beyondViewportPageCount` on each side.
- [x] `key: ((page: Int) -> Any)? = null` and `beyondViewportPageCount: Int = 0` on both pagers; a page leaving the window disposed, its `rememberSaveable` kept by a `SaveableStateHolder` under its key (its index without one).
- [x] An empty page's Box taking the size its page last had, or the average of those measured.
- [x] Tests: a counter of composed pages, a swipe with `performMouseInput` finding the next page ready, Home and End showing their page in the same frame, `rememberSaveable` coming back, the size held; `samples/carousel` unchanged.
- [x] The spec's sections checked against what was built; `api-coverage.md`'s Carousel row updated.

## Resolution

Built on 2026-12-02 (`pager/Pager.kt`).

- **`HorizontalPager` and `VerticalPager`** gain `beyondViewportPageCount: Int = 0` and `key: ((page: Int) -> Any)? = null` (before `content`). Every page is an empty Box among the Carousel's children, keyed by its key; content is composed for the current page ±(1 + `beyondViewportPageCount`), across the ends with `loop`, inside a `SaveableStateHolder` provider under the key.
- **Sizes**: a composed page's desired size is recorded once a frame; an empty page's Box takes the size its page last had, or the average of those measured.
- **Tests**: `LazyPagesTest` (5): the pages composed around the one shown (and with `beyondViewportPageCount`), a mouse swipe finding the next page ready, End and Home showing their page, a page's `rememberSaveable` coming back under its key, and a pager sized by its pages keeping its size. `PagerTest`'s page-count test and `samples/carousel`'s first test now expect only the near pages composed (the sample itself is unchanged). Every module's `macosArm64Test` passes.
- Spec section 8 (Pagers) and `api-coverage.md`'s Carousel row.
