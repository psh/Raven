---
status: open
---

# Measuring: onSizeChanged and onGloballyPositioned

Build `Modifier.onSizeChanged` and `onGloballyPositioned` with `LayoutCoordinates`, as [Measuring](../spec.md#measuring-compose-parity) designs them: a node that asks reads its widget's rectangle once a frame after Raven's layout, and calls back when it changed. The yardstick finds `onSizeChanged` in 0.5% of files and `onGloballyPositioned` in 0.3%. No Raven change. From [Compose parity: measuring](archive/0435-compose-parity-measuring.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.onSizeChanged { IntSize -> }` and `onGloballyPositioned { LayoutCoordinates -> }` in Compose's packages, called at first layout and whenever the size (or the position, for the second) changes, read after Raven's layout once a frame; only nodes carrying them are read, and a test's `waitForIdle` waits for them to settle.
- [ ] `LayoutCoordinates` with `size`, `positionInRoot()`, `positionInWindow()`, `boundsInRoot()`, `boundsInWindow()` and `isAttached`, in dp as `Constraints` are, under right-to-left unmirrored.
- [ ] Tests: a resize reported once, a move reported by `onGloballyPositioned` only, a node leaving the composition no longer read.
- [ ] Spec section 12: the row "`Viewport(onSizeChanged)` reports its pixel size; there is no generic `Modifier.onSizeChanged`…" rewritten to what stays (the `Density` part).
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md).
