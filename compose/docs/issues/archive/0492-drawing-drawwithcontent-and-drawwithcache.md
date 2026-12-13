---
status: closed
---

# Drawing: drawWithContent and drawWithCache

Build `Modifier.drawWithContent` with `ContentDrawScope`, and `drawWithCache`, as [drawWithContent](../../spec.md#drawwithcontent-compose-parity) designs them: a behind and an over decoration around the own widget, the lambda's two halves split at `drawContent()`. The yardstick finds `drawWithContent` in 1.0% of files, `drawWithCache` 0.5%, `ContentDrawScope` 0.3%. No Raven change. Built after [Modifiers that draw: decorations](0448-modifiers-that-draw-decorations.md), whose decorations it adds to. From [Compose parity: drawWithContent](0487-compose-parity-drawwithcontent.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.drawWithContent { }` and `ContentDrawScope` (`DrawScope` with `drawContent()`) in Compose's packages: the behind custom widget drawing the calls before `drawContent()`, and the over custom widget in an Overlay layer (fill-aligned, no size, not hit-testable, hidden from screen readers and test finders) drawing the calls after it.
- [x] `Modifier.drawWithCache { }` with `CacheDrawScope` (`size`, `onDrawBehind`, `onDrawWithContent`): the cache block re-run on a size change or a read state's change, otherwise kept.
- [x] Tests (headless pixels): a badge drawn over a child, a scrim over content, a gradient cached across frames and rebuilt on resize, a click through the over widget reaching the content.
- [x] Spec section 12: the missing `drawWithContent` row out; a row in for content drawn even when `drawContent()` isn't called.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **`Modifier.drawWithContent`** and **`drawWithCache`** (in `raven.compose.ui`, beside `drawBehind`).
  - `ContentDrawScope` (in `graphics.drawscope`) is a `DrawScope`, now open, with `drawContent()`.
  - `CacheDrawScope` has `size`, `layoutDirection`, `onDrawBehind` and `onDrawWithContent`, and `DrawResult`.
- **The decoration**, `ContentDrawDecoration`, planned as a drawing decoration:
  - An `Overlay` holding a behind canvas, the inner layer (held at index 1), then an over canvas.
  - The over canvas is the decoration's own widget, so taking out the inner layer leaves it.
  - Both canvases are hidden from screen readers, take no clicks, and have no size of their own.
- **The split**:
  - Each canvas runs the lambda. A `muted` `DrawScope` hands Raven a null painter, and every `Rdraw_` call returns on one, so a half draws nothing.
  - The behind canvas draws until `drawContent()`, the over canvas from it.
  - The lambda runs twice a frame, and the content is drawn whether or not `drawContent()` is called (section 12).
- **`drawWithCache`**: the block runs under a snapshot observer for a size, and is kept until the size changes or what it read changes. Its drawing is read the same way, so state it reads repaints.
- **Tests**: `DrawWithContentTest` has 5:
  - pixels on headless Vulkan: a badge over a white child, a half-dark scrim over it, and a drawing behind the content where the content isn't;
  - a gradient's cache kept across frames and built once more after a resize;
  - a real mouse click through the over canvas reaching a clickable content.

  The full run: 1,346 tests, none failing.
- **Yardstick**: `drawWithContent`, `drawWithCache` and `ContentDrawScope` are present; files with any gap 43.2% → 42.7%.
  - Two corpus uses do more than draw around the content: one scales an image inside `drawIntoCanvas`, one records the content into a `GraphicsLayer`. Neither is offered, so they stay gaps of their own.
