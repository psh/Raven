---
status: open
wayfinder: grilling
parent: 0431
blocked_by: [0434]
assignee: null
---

# Compose parity: measuring

## Question

How compose-raven offers what lets code react to and take part in measuring: `Modifier.onSizeChanged` and `onGloballyPositioned` on any element (today only `Viewport` reports its size), intrinsics (`IntrinsicSize.Min` and `Max`), `Modifier.layout`, and `SubcomposeLayout`, over Raven's layout and its custom widget layout callbacks (spec section 11, change 28). The yardstick reaches the area in 2% of files (`Modifier.layout`, `onSizeChanged`, `IntrinsicSize`) and `SubcomposeLayout` nowhere: decide those three, and whether `SubcomposeLayout` is ruled out; which section 12 keeps as differences. From [Compose parity](0431-compose-parity.md).
