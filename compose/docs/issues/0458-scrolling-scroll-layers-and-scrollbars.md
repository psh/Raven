---
status: open
---

# Scrolling: scroll layers and scrollbars

Build `Modifier.verticalScroll` and `horizontalScroll` as **scroll layers**, and Compose's scrollbar API drawing nothing beside Raven's own bars, as [Scrolling and lazy lists](../spec.md#scrolling-and-lazy-lists-compose-parity) designs them. The yardstick finds `verticalScroll` in 5.0% of files, the area's largest gap, `horizontalScroll` in 0.8%, and the scrollbars in 0.9%. No Raven change. Built after [Layout: size layers](archive/0457-layout-size-layers.md), whose layers it extends. From [Compose parity: scrolling and lazy lists](archive/0440-compose-parity-scrolling-and-lazy-lists.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.verticalScroll(state, enabled = true, flingBehavior = null, reverseScrolling = false)` and `horizontalScroll(…)` in Compose's package: the fold starts a ScrollBox layer, what comes before sizing the viewport and the rest on the content inside. Tests that padding after it scrolls with the content, that the state follows and drives it, and that `enabled = false` stops the wheel but not `scrollTo`.
- [ ] A scroll layer hidden from tests and screen readers as a layer, but its scrolling still reachable as the composable's (the test API's scroll actions and the accessible scroll role), mixed with decorations and size layers in one chain.
- [ ] `VerticalScroll {}` and `HorizontalScroll {}` unchanged, and the spec's component table saying they are the same ScrollBox.
- [ ] `VerticalScrollbar(adapter, modifier, reverseLayout, style, interactionSource)`, `HorizontalScrollbar`, `rememberScrollbarAdapter` for `ScrollState`, `LazyListState` and `LazyGridState`, `ScrollbarAdapter`, `ScrollbarStyle` and `LocalScrollbarStyle`: they compile, and the composables emit nothing.
- [ ] Spec section 12: the row "`VerticalScroll {}` / `HorizontalScroll {}` containers" out; rows in for the scrollbars being Raven's own, and for `reverseScrolling` and `flingBehavior` ignored.
- [ ] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, `verticalScroll`, `horizontalScroll` and the scrollbars out of the gaps, and how the corpora use it (a corpus file with `verticalScroll` and a `VerticalScrollbar`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
