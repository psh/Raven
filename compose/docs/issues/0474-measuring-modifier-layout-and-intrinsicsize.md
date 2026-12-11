---
status: open
---

# Measuring: Modifier.layout and IntrinsicSize

Build `Modifier.layout` as a **layout layer** and `IntrinsicSize` as the widget's own size, as [Measuring](../spec.md#measuring-compose-parity) designs them. The yardstick finds `Modifier.layout` in 0.7% of files and `IntrinsicSize` in 0.5%. No Raven change. Built after [Layout: size layers](archive/0457-layout-size-layers.md), whose layers it extends. From [Compose parity: measuring](archive/0435-compose-parity-measuring.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.layout { measurable, constraints -> layout(w, h) { placeable.place(…) } }` in Compose's package: Raven's custom widget with layout callbacks at its place in the chain, holding the rest, its lambda run with `Layout`'s two passes; hidden from tests and screen readers and owned by the node as the other layers are. Tests: an offset by the measured size, a forced size, a padding by a fraction, mixed with decorations.
- [ ] `IntrinsicSize.Min`/`Max` in `width(…)` and `height(…)`: the widget's desired size, with its parent's stretch turned off. A test that `Row(Modifier.height(IntrinsicSize.Min))` with a `fillMaxHeight()` divider between two texts of different heights is as tall as the taller and the divider fills it.
- [ ] Spec section 12: rows in for `IntrinsicSize` being the desired size (`Min` and `Max` the same, no text minimum width, no intrinsic `MeasurePolicy` functions), and for `SubcomposeLayout`, `Layout(contents = …)` and alignment lines not offered; the `Layout` row about constraints checked against what `Modifier.layout` adds.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use it (a corpus file using `Modifier.layout`, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
