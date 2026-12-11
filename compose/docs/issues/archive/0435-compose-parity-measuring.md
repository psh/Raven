---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: paul
---

# Compose parity: measuring

## Question

How compose-raven offers what lets code react to and take part in measuring: `Modifier.onSizeChanged` and `onGloballyPositioned` on any element (today only `Viewport` reports its size), intrinsics (`IntrinsicSize.Min` and `Max`), `Modifier.layout`, and `SubcomposeLayout`, over Raven's layout and its custom widget layout callbacks (spec section 11, change 28). The yardstick reaches the area in 2% of files (`Modifier.layout`, `onSizeChanged`, `IntrinsicSize`) and `SubcomposeLayout` nowhere: decide those three, and whether `SubcomposeLayout` is ruled out; which section 12 keeps as differences. From [Compose parity](../maps/0431-compose-parity.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Measuring](../../spec.md#measuring-compose-parity), with **layout layer** added
to `compose/GLOSSARY.md`, and filed as
[Measuring: onSizeChanged and onGloballyPositioned](../0473-measuring-onsizechanged-and-ongloballypositioned.md)
and [Measuring: Modifier.layout and IntrinsicSize](../0474-measuring-modifier-layout-and-intrinsicsize.md).
No Raven change.

- **`onSizeChanged` and `onGloballyPositioned`** read the widget's rectangle once a frame after
  layout, only for nodes that ask, with `LayoutCoordinates`' sizes, positions and bounds. Chosen
  over a Raven resize callback, which would save little.
- **`Modifier.layout`** is a layout layer, Raven's custom widget with layout callbacks at its place
  in the chain, running `Layout`'s two passes.
- **`IntrinsicSize`** is the widget's desired size, unstretched: the `Row` and divider idiom works;
  `Min` and `Max` are the same and true intrinsics are not offered.
- **Ruled out**, each a section 12 row: `SubcomposeLayout` (no corpus), `Layout(contents = …)`,
  alignment lines.
