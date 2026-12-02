---
status: closed
---

# Lazy lists: animateItem

Compose's `Modifier.animateItem` for the lazy lists, over the render transform. Spec: [8: Lazy list extras](../spec.md#lazy-list-extras-phase-5). Planned in [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md).

**Depends on:** [Lazy lists: stickyHeader](archive/0343-lazy-lists-stickyheader.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `LazyItemScope.animateItem(fadeInSpec, placementSpec, fadeOutSpec)`: a moved item gliding from its old place over `Rwidget_set_render_transform` (change 25), an inserted one fading in, a removed one kept composed while it fades out and taking no input; a null spec turning its part off; only items composed near the view animating.
- [x] Tests with `autoAdvance` off: a move, an insert and a removal partway through, and an item removed again mid-fade.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02 (`LazyItemAnimation.kt`, `LazyList.kt`, `LazyListState.kt`).

- **`LazyItemScope.animateItem(fadeInSpec, placementSpec, fadeOutSpec)`**, a scope member (no-op outside a lazy list), registering the item with its list's `LazyItemAnimator` and reading its offset and alpha once a frame through `graphicsLayer { }`; a null spec turns its part off.
- **Moves and inserts**: `LazyListState.settle` reports the composed items' places; an item that moved glides from where it is drawn now (old place minus new, plus a glide under way) to zero, an item whose key is new where the list knew its keys fades in.
- **Removals**: once an item asks to animate, the list's items are movable content, each reading its place from a per-key holder the list updates while the item is in it. A removal is found in composition (an item composed last time, gone from the list where it was, with a fade out) so its composition is kept: a ghost slot of no size where it was holds its movable content while it fades, then goes; the state maps the scroll box's children past the ghosts. The animations run in a `LaunchedEffect`'s scope.
- **`items(list)`** reads a `SnapshotStateList` through its immutable snapshot (`toList()`, without copying), so items made from it keep their data: without it, a ghost recomposed with the list's new item at its index.
- **Tests**: `AnimateItemTest` (4), with `autoAdvance` off: a move with both items partway, an insert fading in, a removal fading before it goes, and an item removed again mid-fade-in. Every module's `macosArm64Test` passes.
