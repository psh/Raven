---
status: open
---

# Layout: custom Layout and BoxWithConstraints

Compose's `Layout` over the custom widget's layout callbacks, and `BoxWithConstraints`. Spec: [6: Custom layout](../spec.md#custom-layout-phase-5) and section 12. Planned in [Layout and direction: custom Layout](archive/0300-layout-and-direction-custom-layout.md).

**Depends on:** [Raven: custom widget layout callbacks](archive/0362-raven-custom-widget-layout-callbacks.md), the ticket before it in phase 5's implementation sequence.

## Deliverables

- [ ] `Layout(content, modifier, measurePolicy)`: the policy run at Raven's measure with unbounded constraints (the desired size) and at arrange with `Constraints.fixed` of the rectangle (its placements applied).
- [ ] `MeasureScope.layout(width, height) { }`, `Placeable.place` / `placeRelative`, `Placeable.width`/`height`, `Constraints` (`minWidth` … `hasBoundedWidth`/`Height`, `Constraints.fixed`), `Measurable.measure` giving the child's desired size clamped into the constraints, `Modifier.layoutId` and `Measurable.layoutId`.
- [ ] `BoxWithConstraints { }` with `maxWidth`, `maxHeight` and `constraints`, composed with the box's size from the last layout and recomposed when it changes.
- [ ] Tests: a staggered flow of fixed-size children, `layoutId`, both passes of the policy, clamping, and `BoxWithConstraints` switching layouts across a width after its frame.
- [ ] The spec's sections checked against what was built.
