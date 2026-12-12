---
status: closed
---

# Measuring: onSizeChanged and onGloballyPositioned

Build `Modifier.onSizeChanged` and `onGloballyPositioned` with `LayoutCoordinates`, as [Measuring](../../spec.md#measuring-compose-parity) designs them: a node that asks reads its widget's rectangle once a frame after Raven's layout, and calls back when it changed. The yardstick finds `onSizeChanged` in 0.5% of files and `onGloballyPositioned` in 0.3%. No Raven change. From [Compose parity: measuring](0435-compose-parity-measuring.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.onSizeChanged { IntSize -> }` and `onGloballyPositioned { LayoutCoordinates -> }` in Compose's packages, called at first layout and whenever the size (or the position, for the second) changes, read after Raven's layout once a frame; only nodes carrying them are read, and a test's `waitForIdle` waits for them to settle.
- [x] `LayoutCoordinates` with `size`, `positionInRoot()`, `positionInWindow()`, `boundsInRoot()`, `boundsInWindow()` and `isAttached`, in dp as `Constraints` are, under right-to-left unmirrored.
- [x] Tests: a resize reported once, a move reported by `onGloballyPositioned` only, a node leaving the composition no longer read.
- [x] Spec section 12: the row "`Viewport(onSizeChanged)` reports its pixel size; there is no generic `Modifier.onSizeChanged`…" rewritten to what stays (the `Density` part).
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use them written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md).

## As built

- **The API**: `onSizeChanged`, `onGloballyPositioned` and `LayoutCoordinates` (`size`, `isAttached`) in `ui.layout`. `positionInRoot`, `positionInWindow`, `boundsInRoot` and `boundsInWindow` are extensions, as Compose's, since the corpora import `positionInRoot` as a function.
- **Folding**: the elements are node-wide, collected in the folded modifier's `positioned`.
- **Reading**:
  - A node with any joins the host's `positionedNodes` and leaves it on release.
  - Once a frame, after the recomposition (so the callbacks and the density they read are current), each reads its outermost widget's rectangle as the last layout left it, with the window's scale.
  - On a change it calls back: `onSizeChanged` on a new size, `onGloballyPositioned` on any change, and both at first.
  - The root is the window's root node.
- **Idleness**: `isIdle` is false while a rectangle differs from the one reported.
- **Units: pixels, not the dp the ticket said**. Six of the seven corpus files with `onSizeChanged` convert with `with(density) { it.height.toDp() }`, so reporting dp would be wrong by the window's scale on a high-density screen. Sizes and positions are Raven's logical units times `Rwindow_get_scale`, which is `LocalDensity`'s density. A test at UI scale 2 checks both the pixels and the idiom.
- **Ordering**: the first version reported before recomposing. A density change then reached a lambda that still held the old density, so reporting moved to after the recomposition.
- **Section 12**: the old row's "no generic `Modifier.onSizeChanged`" is gone.
- **Tests**: `OnPositionedTest` has 4:
  - a resize reported once, and not again;
  - a move reported to `onGloballyPositioned` only, with `positionInRoot`, `boundsInRoot` and `size`;
  - a node that leaves no longer read, its coordinates detached;
  - sizes in pixels at scale 2, turned back into dp by the density.

  The full compose run: 1,288 tests, none failing.
- **Yardstick**: `onSizeChanged`, `onGloballyPositioned`, `LayoutCoordinates`, `positionInRoot` and `boundsInRoot` are present; files with any gap 47.7% → 47.2%.
