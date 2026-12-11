---
status: open
---

# Layout: arrangements, fractions and weights

Build the Raven-backed half of [Layout, arrangements and sizes](../spec.md#layout-arrangements-and-sizes-compose-parity): every `Arrangement`, `FlowRow`'s line arrangement and item alignment, `fillMax*(fraction)`, `weight(fill = false)` and `matchParentSize`. The yardstick finds them in about 10% of files together (`FlowRow`'s 2.6%, `weight(fill)` 2.0%, `Center` 1.8%, fractions 1.8%, `SpaceBetween` 1.6%, `matchParentSize` 1.6%). Built after [Raven: justify, line spacing and slot sizes](archive/0454-raven-justify-line-spacing-and-slot-sizes.md). From [Compose parity: layout, arrangements and sizes](archive/0433-compose-parity-layout-arrangements-and-sizes.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Arrangement.Center`, `End`, `Bottom`, `SpaceBetween`, `SpaceAround`, `SpaceEvenly` and `spacedBy(space, alignment)` with Compose's types, set as the panel's justify (and spacing) on `Row`, `Column`, `LazyRow`, `LazyColumn`, `VerticalScroll`, `HorizontalScroll` and `FlowRow`; tests of each, with a weighted child, and under right-to-left.
- [ ] `FlowRow(verticalArrangement, itemVerticalAlignment)`: line spacing and line alignment.
- [ ] `fillMaxWidth(fraction)`, `fillMaxHeight(fraction)` and `fillMaxSize(fraction)`: the slot fraction on a cross axis and in `Box`; on a main axis, 1 still as `weight(1f)` and less as the share of the panel.
- [ ] `weight(weight, fill = false)` as a loose fill slot.
- [ ] `BoxScope.matchParentSize()` as a fill-aligned, unmeasured slot.
- [ ] Spec section 12: the rows "`fillMax*` has no fraction argument", "`Arrangement` offers only `Top`/`Start` and `spacedBy`" and "`FlowRow` has one spacing…" out; the main-axis `fillMax*` row kept, saying that a fraction is of the panel.
- [ ] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, these out of the gaps, and how the corpora use it (a few of the files it lists for them, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
