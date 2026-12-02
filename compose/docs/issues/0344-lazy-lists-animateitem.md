---
status: open
---

# Lazy lists: animateItem

Compose's `Modifier.animateItem` for the lazy lists, over the render transform. Spec: [8: Lazy list extras](../spec.md#lazy-list-extras-phase-5). Planned in [Lists at scale, continued: lazy list extras](archive/0293-lists-at-scale-continued-lazy-list-extras.md).

**Depends on:** [Lazy lists: stickyHeader](archive/0343-lazy-lists-stickyheader.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `LazyItemScope.animateItem(fadeInSpec, placementSpec, fadeOutSpec)`: a moved item gliding from its old place over `Rwidget_set_render_transform` (change 25), an inserted one fading in, a removed one kept composed while it fades out and taking no input; a null spec turning its part off; only items composed near the view animating.
- [ ] Tests with `autoAdvance` off: a move, an insert and a removal partway through, and an item removed again mid-fade.
- [ ] The spec's sections checked against what was built.
