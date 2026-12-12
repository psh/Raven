---
status: closed
---

# Measuring: Modifier.layout and IntrinsicSize

Build `Modifier.layout` as a **layout layer** and `IntrinsicSize` as the widget's own size, as [Measuring](../../spec.md#measuring-compose-parity) designs them. The yardstick finds `Modifier.layout` in 0.7% of files and `IntrinsicSize` in 0.5%. No Raven change. Built after [Layout: size layers](0457-layout-size-layers.md), whose layers it extends. From [Compose parity: measuring](0435-compose-parity-measuring.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.layout { measurable, constraints -> layout(w, h) { placeable.place(…) } }` in Compose's package: Raven's custom widget with layout callbacks at its place in the chain, holding the rest, its lambda run with `Layout`'s two passes; hidden from tests and screen readers and owned by the node as the other layers are. Tests: an offset by the measured size, a forced size, a padding by a fraction, mixed with decorations.
- [x] `IntrinsicSize.Min`/`Max` in `width(…)` and `height(…)`: the widget's desired size, with its parent's stretch turned off. A test that `Row(Modifier.height(IntrinsicSize.Min))` with a `fillMaxHeight()` divider between two texts of different heights is as tall as the taller and the divider fills it.
- [x] Spec section 12: rows in for `IntrinsicSize` being the desired size (`Min` and `Max` the same, no text minimum width, no intrinsic `MeasurePolicy` functions), and for `SubcomposeLayout`, `Layout(contents = …)` and alignment lines not offered; the `Layout` row about constraints checked against what `Modifier.layout` adds.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use it (a corpus file using `Modifier.layout`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **`Modifier.layout`** (in `ui.layout`) is `LayoutLayerElement`, planned as a decoration: `LayoutLayerDecoration`, a hidden `R_WIDGET_CUSTOM` holding the rest of the chain.
  - Its lambda is kept by widget (`layerPolicies`) as a one-child `MeasurePolicy`, run by its own layout callbacks through `Layout`'s `runPolicy`, whose errors go to the host.
  - Measure is unbounded. An unbounded result (the corpora's `layout(constraints.maxWidth, …)`, used by all three files with it) counts as none, so the parent decides.
  - Arrange is under constraints up to the size given. The first version fixed them, as `Layout`'s arrange does, which stretched the measured content to the layer's size and broke an offset by it.
- **`IntrinsicSize.Min` and `Max`** (in `foundation.layout`), through `width`, `height`, `requiredWidth` and `requiredHeight`, are a node-wide `IntrinsicSizeElement`.
  - It clears a fill earlier on its axis (a later fill or size clears it).
  - `resolve` turns the parent's stretch into a start alignment, keeping any other alignment.
  - A Row is already as tall as its tallest child in Raven, so the idiom works.
- **Section 12**:
  - intrinsics as the desired size;
  - the measure pass's unbounded maximum;
  - `Layout`'s and `Modifier.layout`'s two passes;
  - `SubcomposeLayout`, `Layout(contents = …)` and alignment lines not offered;
  - `requiredWidth` and `requiredHeight` taking an `IntrinsicSize` only.
- **Tests**: `LayoutLayerTest` has 6:
  - an offset by the measured size;
  - a forced size;
  - a padding by a fraction;
  - mixed with a background and padding;
  - the fill-the-parent idiom placing by the size given;
  - an intrinsic-height Row in a 300-unit Box, as tall as its taller text with its divider filling it.

  The full compose run: 1,294 tests, none failing.
- **Yardstick**: `Modifier.layout` and `IntrinsicSize` are present; files with any gap 47.2% → 46.9%.
