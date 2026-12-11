---
status: open
---

# Drawing: drawWithContent and drawWithCache

Build `Modifier.drawWithContent` with `ContentDrawScope`, and `drawWithCache`, as [drawWithContent](../spec.md#drawwithcontent-compose-parity) designs them: a behind and an over decoration around the own widget, the lambda's two halves split at `drawContent()`. The yardstick finds `drawWithContent` in 1.0% of files, `drawWithCache` 0.5%, `ContentDrawScope` 0.3%. No Raven change. Built after [Modifiers that draw: decorations](archive/0448-modifiers-that-draw-decorations.md), whose decorations it adds to. From [Compose parity: drawWithContent](archive/0487-compose-parity-drawwithcontent.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.drawWithContent { }` and `ContentDrawScope` (`DrawScope` with `drawContent()`) in Compose's packages: the behind custom widget drawing the calls before `drawContent()`, and the over custom widget in an Overlay layer (fill-aligned, no size, not hit-testable, hidden from screen readers and test finders) drawing the calls after it.
- [ ] `Modifier.drawWithCache { }` with `CacheDrawScope` (`size`, `onDrawBehind`, `onDrawWithContent`): the cache block re-run on a size change or a read state's change, otherwise kept.
- [ ] Tests (headless pixels): a badge drawn over a child, a scrim over content, a gradient cached across frames and rebuilt on resize, a click through the over widget reaching the content.
- [ ] Spec section 12: the missing `drawWithContent` row out; a row in for content drawn even when `drawContent()` isn't called.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
