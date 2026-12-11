---
status: closed
---

# Scrolling: scroll layers and scrollbars

Build `Modifier.verticalScroll` and `horizontalScroll` as **scroll layers**, and Compose's scrollbar API drawing nothing beside Raven's own bars, as [Scrolling and lazy lists](../../spec.md#scrolling-and-lazy-lists-compose-parity) designs them. The yardstick finds `verticalScroll` in 5.0% of files, the area's largest gap, `horizontalScroll` in 0.8%, and the scrollbars in 0.9%. No Raven change. Built after [Layout: size layers](0457-layout-size-layers.md), whose layers it extends. From [Compose parity: scrolling and lazy lists](0440-compose-parity-scrolling-and-lazy-lists.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.verticalScroll(state, enabled = true, flingBehavior = null, reverseScrolling = false)` and `horizontalScroll(…)` in Compose's package: the fold starts a ScrollBox layer, what comes before sizing the viewport and the rest on the content inside. Tests that padding after it scrolls with the content, that the state follows and drives it, and that `enabled = false` stops the wheel but not `scrollTo`.
- [x] A scroll layer hidden from tests and screen readers as a layer, but its scrolling still reachable as the composable's (the test API's scroll actions and the accessible scroll role), mixed with decorations and size layers in one chain.
- [x] `VerticalScroll {}` and `HorizontalScroll {}` unchanged, and the spec's component table saying they are the same ScrollBox.
- [x] `VerticalScrollbar(adapter, modifier, reverseLayout, style, interactionSource)`, `HorizontalScrollbar`, `rememberScrollbarAdapter` for `ScrollState`, `LazyListState` and `LazyGridState`, `ScrollbarAdapter`, `ScrollbarStyle` and `LocalScrollbarStyle`: they compile, and the composables emit nothing.
- [x] Spec section 12: the row "`VerticalScroll {}` / `HorizontalScroll {}` containers" out; rows in for the scrollbars being Raven's own, and for `reverseScrolling` and `flingBehavior` ignored.
- [x] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, `verticalScroll`, `horizontalScroll` and the scrollbars out of the gaps, and how the corpora use it (a corpus file with `verticalScroll` and a `VerticalScrollbar`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **The scroll layer is a decoration** (`ScrollSpec`): a Raven ScrollBox around the rest of the chain, laid out as a scrolling Column or Row (its `innerPanel`). Unlike the other decorations it keeps the pointer and the ScrollBox's role, so the wheel, a finger, a screen reader and a test scroll the composable.
- **Its state**: the ui module can't see `ScrollState`, so `ScrollLayerElement` carries the state and two functions: one makes the follower (foundation's `ScrollFollower`), one points it at the state. The host reads the layer's follower once a frame, settles it and waits for it to idle, as a node's (`followedLayers`).
- **`enabled = false`** installs a scroll hook that takes every scroll the user makes; the state's `scrollTo` still moves it. Raven's scrollbar drag and keys aren't offered to the hook, so they still scroll (a section 12 row). Enabled, the box offers its scrolling to `nestedScroll` connections as `VerticalScroll` does.
- **Tests' scrolling**: `RavenNode.scrollWidget` is a node's first scroll layer, else its own widget; `FoundNode.performScrollBy` uses it.
- **`FlingBehavior`**: an empty interface in `foundation.gestures`, taken and ignored, as is `reverseScrolling`.
- **Scrollbars**: `VerticalScrollbar`, `HorizontalScrollbar`, `ScrollbarAdapter`, `rememberScrollbarAdapter` for the three states, `ScrollbarStyle`, `defaultScrollbarStyle()` and `LocalScrollbarStyle` compile and emit nothing. No `interactionSource`, as compose-raven has no `InteractionSource` yet and no corpus passes one (a section 12 row).
- `VerticalScroll {}` and `HorizontalScroll {}` unchanged; the component table says they are the same ScrollBox.
- Tests: `ScrollLayersTest`, 6 tests: the padding after the scroll scrolls with the content, the state follows the user (a test's scroll, and the wheel), disabled stops the wheel but not the state, horizontally, mixed with a size layer and a background, and the scrollbars emitting nothing. All 1,235 compose tests pass.
- Yardstick: `verticalScroll`, `horizontalScroll` and the scrollbar API present with no gap uses; files with any gap 58.1% → 56.0%.
