---
status: closed
wayfinder: grilling
parent: 0287
blocked_by: []
assignee: Paul Hawke
---

# Layout and direction: custom Layout

## Question

Whether and how compose-raven offers Compose's `Layout(content, modifier) { measurables, constraints -> }` and `Modifier.layout`. It needs a Raven change: custom widgets that take children, a measure callback given the available size, an arrange callback, `Rwidget_measure_child` / `Rwidget_arrange_child`. The smallest change that serves it, the `Constraints` and `Placeable` it can honestly offer, and the sample or test app that needs it. From [compose-raven phase 5 spec](../maps/0204-compose-raven-phase-5-spec.md#not-yet-specified).

## Resolution

- **Fork change: layout callbacks on the custom widget.** `Rcustom_set_layout_callbacks(Rid widget, RCustomMeasureCallback measure, RCustomArrangeCallback arrange, void* user_data)`, with `typedef void (*RCustomMeasureCallback)(Rid widget, float* width, float* height, void* user_data)` and `typedef void (*RCustomArrangeCallback)(Rid widget, float width, float height, void* user_data)`. A custom widget with them holds children. Inside those callbacks only, `Rwidget_measure_child(Rid child, float* width, float* height)` gives a child's desired size, its slot's padding included (`rvn_widget_measure_slot`), and `Rwidget_arrange_child(Rid child, float x, float y, float width, float height)` places it (`rvn_widget_arrange_slot`). Outside them, both are errors. This is Raven's own measure-then-arrange, so there is no lag. It has a C test. A `Canvas` placed from the sizes of the last layout, with no Raven change, would lag a frame whenever a size changed.
- **Two passes, honestly.** Raven measures a widget with no available size and tells it its rectangle only at arrange. So a `Layout`'s measure policy runs twice per layout pass: at Raven's measure, with unbounded constraints, to report the desired size; and at arrange, with `Constraints.fixed` of the rectangle, where its placements are applied. `Measurable.measure(constraints)` gives a `Placeable` whose size is the child's desired size clamped into the constraints, and the child is arranged at that size. Port gap: children don't measure differently under constraints. For example, text asked to be narrower wraps only when it is arranged, and its height doesn't follow.
- **API**: `Layout(content, modifier, measurePolicy)`; `MeasureScope.layout(width, height) { placeable.place(x, y) / placeable.placeRelative(x, y) }`; `Constraints` (`minWidth`, `maxWidth`, `minHeight`, `maxHeight`, `hasBoundedWidth`/`Height`, `Constraints.fixed`); `Measurable.measure`; `Modifier.layoutId` and `Measurable.layoutId`; `Placeable.width` and `height`.
- **Left out**, each with a port-gap row in section 12: intrinsic measurements (`IntrinsicSize`, `minIntrinsicWidth` and the rest), alignment lines, `SubcomposeLayout`, and `Modifier.layout`, which would wrap a widget in an extra container node that compose-raven's modifiers don't make.
- **`BoxWithConstraints { }`**, with `maxWidth`, `maxHeight` and `constraints`. compose-raven can't compose during Raven's layout, so the content is composed with the box's size from the last layout, as snapshot state, and recomposes when it changes. A responsive layout settles one frame late, which the spec says.
- **Proof**: headless tests covering a custom layout placing fixed-size children (a staggered flow), `layoutId`, both passes of the policy, the clamping into constraints, and `BoxWithConstraints` switching layouts across a width after its frame; and the fork change's C test. Batch 15's sample or test app is chosen in [Layout and direction: right-to-left and localisation](../0301-layout-and-direction-right-to-left-and-localisation.md), its last decision ticket.
