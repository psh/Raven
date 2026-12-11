---
status: closed
---

# Layout: size layers

Build the size layers of [Layout, arrangements and sizes](../../spec.md#layout-arrangements-and-sizes-compose-parity): `wrapContentSize`, `wrapContentWidth` and `wrapContentHeight` starting a new layer in the chain, and `aspectRatio` as a SizeBox layer, both folded with the decorations of [Modifiers that draw](../../spec.md#modifiers-that-draw-compose-parity). The yardstick finds `aspectRatio` in 3.8% of files, the area's largest gap, and `wrapContent*` in about 1.5%. No Raven change. Built after [Modifiers that draw: decorations](0448-modifiers-that-draw-decorations.md), whose layers it extends. From [Compose parity: layout, arrangements and sizes](0433-compose-parity-layout-arrangements-and-sizes.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `wrapContentSize(align = Alignment.Center, unbounded = false)`, `wrapContentWidth(align, unbounded)` and `wrapContentHeight(align, unbounded)`: the fold starts a new layer, what comes before sizing the outer one and the rest placed inside it at its own size by `align`. A test that `fillMaxSize().wrapContentSize(Alignment.Center)` centres a fixed-size child.
- [x] `aspectRatio(ratio, matchHeightConstraintsFirst = false)`: a SizeBox layer at its place in the chain, with `Rsize_box_set_aspect_ratio`; tests in a `Row`, a `Column` and a `Box`, with a width given, a height given, and neither. Where Raven's SizeBox and Compose's rule differ (which constraint it tries first), say so in the spec.
- [x] Size layers hidden from tests, semantics and screen readers, owned by the node and re-parented as decorations are, mixed with decorations in one chain (`background(c).aspectRatio(1f).padding(8.dp)`).
- [x] Spec section 12: `aspectRatio` and `wrapContentSize` out of the missing-modifiers row; rows in for `requiredSize` and its kin, `zIndex`, `Box(propagateMinConstraints)`, `alignBy`/`FirstBaseline` and `defaultMinSize`, none offered.
- [x] Proved by the yardstick: `aspectRatio` and `wrapContent*` out of the gaps, and how the corpora use it (a file using `aspectRatio`, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- **A Raven change after all.** The ticket planned none, but a SizeBox only placed its child at the ratio and stayed its child's size, so `aspectRatio` couldn't size the node. `Rsize_box_set_aspect_sizing` (spec section 11, change 49, commit `749b5237`) lets it size itself, width first or height first; the default keeps today's behaviour. Its upstream proposal is [on hold](../on-hold/0505-propose-aspect-sizing-upstream.md).
- **`wrapContent*`** is a `WrapSpec` decoration, a hidden `Overlay`. Each decoration now says how it places the layer it holds (`innerPanel`), and a wrap places it at its own size by the alignment, filling on an axis it doesn't name. `unbounded` is taken and changes nothing (a section 12 row).
- **`aspectRatio`** is an `AspectSpec` decoration, a hidden SizeBox with the ratio and its sizing. With nothing in the chain sizing the node (no size, fill, alignment or weight), its placement fills along the first axis, as Compose's `aspectRatio` takes the incoming maximum. So in a Row it takes the width left, and in a Column or Box the width. A section 12 row says it tries no further constraints.
- **Fixed on the way**: the outermost layer's placement now carries the chain's fractions, loose weight and `matchParentSize` wherever they are in it. Before, `background(c).fillMaxWidth(0.5f)` filled the whole width, a bug from [Layout: arrangements, fractions and weights](0456-layout-arrangements-fractions-and-weights.md) that its tests, with no decoration in front, didn't catch. `matchParentSize` is node-wide now, as fill is.
- Section 12: `aspectRatio` and `wrapContentSize` out; rows in for `requiredSize` and its kin, `zIndex`, `Box(propagateMinConstraints)`, `alignBy`/`FirstBaseline`, `defaultMinSize`, `unbounded`, and `aspectRatio`'s constraint order.
- Tests: `SizeLayersTest`, 8 tests: centring in all the room, a width-only wrap, `aspectRatio` in a Column (free, width given, height given), in a Row, height first, in a Box, mixed with a background and padding, and the fraction after a decoration. `test_aspect_sizing` in Raven's `test_layout`.
- Yardstick: `aspectRatio` and every `wrapContent*` present with no gap uses; files with any gap 58.4% → 58.1%.
