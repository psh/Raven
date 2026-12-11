---
status: open
---

# Layout: size layers

Build the size layers of [Layout, arrangements and sizes](../spec.md#layout-arrangements-and-sizes-compose-parity): `wrapContentSize`, `wrapContentWidth` and `wrapContentHeight` starting a new layer in the chain, and `aspectRatio` as a SizeBox layer, both folded with the decorations of [Modifiers that draw](../spec.md#modifiers-that-draw-compose-parity). The yardstick finds `aspectRatio` in 3.8% of files, the area's largest gap, and `wrapContent*` in about 1.5%. No Raven change. Built after [Modifiers that draw: decorations](archive/0448-modifiers-that-draw-decorations.md), whose layers it extends. From [Compose parity: layout, arrangements and sizes](archive/0433-compose-parity-layout-arrangements-and-sizes.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `wrapContentSize(align = Alignment.Center, unbounded = false)`, `wrapContentWidth(align, unbounded)` and `wrapContentHeight(align, unbounded)`: the fold starts a new layer, what comes before sizing the outer one and the rest placed inside it at its own size by `align`. A test that `fillMaxSize().wrapContentSize(Alignment.Center)` centres a fixed-size child.
- [ ] `aspectRatio(ratio, matchHeightConstraintsFirst = false)`: a SizeBox layer at its place in the chain, with `Rsize_box_set_aspect_ratio`; tests in a `Row`, a `Column` and a `Box`, with a width given, a height given, and neither. Where Raven's SizeBox and Compose's rule differ (which constraint it tries first), say so in the spec.
- [ ] Size layers hidden from tests, semantics and screen readers, owned by the node and re-parented as decorations are, mixed with decorations in one chain (`background(c).aspectRatio(1f).padding(8.dp)`).
- [ ] Spec section 12: `aspectRatio` and `wrapContentSize` out of the missing-modifiers row; rows in for `requiredSize` and its kin, `zIndex`, `Box(propagateMinConstraints)`, `alignBy`/`FirstBaseline` and `defaultMinSize`, none offered.
- [ ] Proved by the yardstick: `aspectRatio` and `wrapContent*` out of the gaps, and how the corpora use it (a file using `aspectRatio`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
