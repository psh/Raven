---
status: closed
---

# Layout: arrangements, fractions and weights

Build the Raven-backed half of [Layout, arrangements and sizes](../../spec.md#layout-arrangements-and-sizes-compose-parity): every `Arrangement`, `FlowRow`'s line arrangement and item alignment, `fillMax*(fraction)`, `weight(fill = false)` and `matchParentSize`. The yardstick finds them in about 10% of files together (`FlowRow`'s 2.6%, `weight(fill)` 2.0%, `Center` 1.8%, fractions 1.8%, `SpaceBetween` 1.6%, `matchParentSize` 1.6%). Built after [Raven: justify, line spacing and slot sizes](0454-raven-justify-line-spacing-and-slot-sizes.md). From [Compose parity: layout, arrangements and sizes](0433-compose-parity-layout-arrangements-and-sizes.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Arrangement.Center`, `End`, `Bottom`, `SpaceBetween`, `SpaceAround`, `SpaceEvenly` and `spacedBy(space, alignment)` with Compose's types, set as the panel's justify (and spacing) on `Row`, `Column`, `LazyRow`, `LazyColumn`, `VerticalScroll`, `HorizontalScroll` and `FlowRow`; tests of each, with a weighted child, and under right-to-left.
- [x] `FlowRow(verticalArrangement, itemVerticalAlignment)`: line spacing and line alignment.
- [x] `fillMaxWidth(fraction)`, `fillMaxHeight(fraction)` and `fillMaxSize(fraction)`: the slot fraction on a cross axis and in `Box`; on a main axis, 1 still as `weight(1f)` and less as the share of the panel.
- [x] `weight(weight, fill = false)` as a loose fill slot.
- [x] `BoxScope.matchParentSize()` as a fill-aligned, unmeasured slot.
- [x] Spec section 12: the rows "`fillMax*` has no fraction argument", "`Arrangement` offers only `Top`/`Start` and `spacedBy`" and "`FlowRow` has one spacing…" out; the main-axis `fillMax*` row kept, saying that a fraction is of the panel.
- [x] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, these out of the gaps, and how the corpora use it (a few of the files it lists for them, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- `Arrangement` has Compose's full set: `Start`, `End`, `Top`, `Bottom`, `Center`, `SpaceBetween`, `SpaceAround`, `SpaceEvenly`, `spacedBy(space)` and `spacedBy(space, alignment)` for either axis. Each is an `Arranged` (spacing and justify), bound as Raven's spacing and justify on `Row`, `Column`, `FlowRow`, `Toolbar`, `VerticalScroll` and `HorizontalScroll`, so the lazy lists too.
- **A scroll container's arrangement** needed Raven's ScrollBox to take a justify, applied while its content is shorter than its view. That is a follow-up to change 41 (commit `8b11e16b`), defaulting to start, with a C test.
- **`FlowRow`**: `verticalArrangement`'s spacing is the gap between lines, 0 by default as in Compose. Before, the items' gap was used for lines too, so the five sample `FlowRow`s that relied on it (music, glass, components) now give `verticalArrangement = spacedBy(...)` with their old gap, and look as they did. `itemVerticalAlignment` is the wrap box's line alignment. `LayoutsTest`'s wrap case now expects no gap between lines.
- **Fractions**: `FillElement` carries a fraction. Across a Row or Column, and in a Box, it is Raven's slot fraction, placed by the parent's alignment as a child of that size is, so a centred Column centres `fillMaxWidth(0.5f)`. On the main axis, 1 is still `weight(1f)` and less is that share of the panel (kept as a section 12 row).
- **`weight(weight, fill)`** on `RowScope` and `ColumnScope`: `fill = false` is a loose fill slot.
- **`BoxScope.matchParentSize()`**: a fill-aligned, unmeasured slot; outside a Box it is ignored with a warning.
- `SlotTarget` gained `fraction`, `loose` and `measured`, with empty defaults for test doubles.
- Tests: `ArrangementsTest`, 10 tests: each arrangement, a weighted child, right-to-left, a Column, a short scrolling column, FlowRow's lines, fractions across and along and in a Box, a loose weight, and `matchParentSize`.
- Yardstick: every `Arrangement`, `FlowRow`, `matchParentSize`, `weight` and `fillMax*` present with no gap uses; files with any gap 59.1% → 58.4%. Layout's remaining 6.0% is size layers (`aspectRatio`, `wrapContent*`), the next tickets, and kept differences.
