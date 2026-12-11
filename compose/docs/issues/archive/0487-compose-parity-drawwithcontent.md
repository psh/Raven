---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: drawWithContent

## Question

Whether compose-raven offers `Modifier.drawWithContent { drawContent(); … }` (1.0% of files), with `ContentDrawScope` (0.3%) and `drawWithCache` (0.5%), and what Raven change it takes. Raven's custom widget paints only before its children, so drawing over a composable's content (a badge, a scrim, a fade at an edge) needs a paint-over hook in Raven, or a decoration drawn above the own widget. `drawBehind` already draws in a decoration ([Modifiers that draw](../../spec.md#modifiers-that-draw-compose-parity)). Decide the hook's shape (a paint-after callback on the custom widget, or an overlay decoration over the own widget), whether `drawContent()` can be called anywhere but first or last, and whether `drawWithCache` is the same with a remembered cache. From [Compose parity](../maps/0431-compose-parity.md), graduated from its fog, first raised by [Compose parity: modifiers that draw](0434-compose-parity-modifiers-that-draw.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, drawWithContent](../../spec.md#drawwithcontent-compose-parity), and filed as
[Drawing: drawWithContent and drawWithCache](../0492-drawing-drawwithcontent-and-drawwithcache.md).
No Raven change.

- **Two decorations**: a behind custom widget (as `drawBehind`'s) and an over custom widget in an
  Overlay layer, sizeless, not hit-testable and hidden, the lambda split at `drawContent()`. Chosen
  over a Raven paint-after hook, exact but a Raven change for 1.0% of files.
- **`drawWithCache`** runs its cache block again only on a size or read-state change.
- **Kept as a difference**: content is drawn even when `drawContent()` isn't called.
