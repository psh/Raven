---
status: closed
---

# Layout: custom Layout and BoxWithConstraints

Compose's `Layout` over the custom widget's layout callbacks, and `BoxWithConstraints`. Spec: [6: Custom layout](../spec.md#custom-layout-phase-5) and section 12. Planned in [Layout and direction: custom Layout](archive/0300-layout-and-direction-custom-layout.md).

**Depends on:** [Raven: custom widget layout callbacks](archive/0362-raven-custom-widget-layout-callbacks.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [x] `Layout(content, modifier, measurePolicy)`: the policy run at Raven's measure with unbounded constraints (the desired size) and at arrange with `Constraints.fixed` of the rectangle (its placements applied).
- [x] `MeasureScope.layout(width, height) { }`, `Placeable.place` / `placeRelative`, `Placeable.width`/`height`, `Constraints` (`minWidth` … `hasBoundedWidth`/`Height`, `Constraints.fixed`), `Measurable.measure` giving the child's desired size clamped into the constraints, `Modifier.layoutId` and `Measurable.layoutId`.
- [x] `BoxWithConstraints { }` with `maxWidth`, `maxHeight` and `constraints`, composed with the box's size from the last layout and recomposed when it changes.
- [x] Tests: a staggered flow of fixed-size children, `layoutId`, both passes of the policy, clamping, and `BoxWithConstraints` switching layouts across a width after its frame.
- [x] The spec's sections checked against what was built.

## Resolution

Built on 2026-12-02.

- **`Layout(content, modifier, measurePolicy)`** (`compose-raven-ui`, `raven.compose.ui.layout`) over a Custom widget with `Rcustom_set_layout_callbacks`: the policy (kept on the node) runs at Raven's measure with unbounded `Constraints()`, for the desired size, and at arrange with `Constraints.fixed` of the rectangle, whose placement block arranges the children (`Rwidget_arrange_child`).
- **The API**: `Constraints` (bounds, `hasBoundedWidth`/`Height`, `hasFixedWidth`/`Height`, `constrainWidth`/`Height`, `fixed`, `Infinity`), `Measurable.measure` (`Rwidget_measure_child`, clamped), `Placeable` with `width`/`height` and `PlacementScope.place`/`placeRelative`, `MeasureResult`, `MeasureScope.layout` and `layoutDirection`, `MeasurePolicy`, `Modifier.layoutId` (folded onto the node) and `Measurable.layoutId`.
- **`BoxWithConstraints`** (`compose-raven-foundation`): a box whose follower reads its rectangle once a frame, its content composed with those fixed constraints (`minWidth`, `maxWidth`, `minHeight`, `maxHeight`, `constraints`); `Dp.Infinity` added for before the first layout.
- **Tests**: `CustomLayoutTest` (3): a staggered flow of five fixed-size children wrapping at 100 dp, its desired height from the unbounded pass; children found by `layoutId`, both passes seen, a child clamped to 60; `BoxWithConstraints` switching from "wide" to "narrow" when its width drops below 300 dp. Every module's `macosArm64Test` passes.
