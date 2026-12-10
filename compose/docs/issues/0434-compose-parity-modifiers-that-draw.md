---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: modifiers that draw

## Question

How compose-raven offers Compose's modifiers that draw: `background`, `border`, `clip(shape)`, `shadow`, `blur`, `rotate`, `scale`, `drawBehind` and `drawWithContent`, and padding whose place in the chain matters. One Raven widget per composable: does a drawing modifier become a property of that widget (Raven's look and style properties), a wrapper widget compose-raven adds around it, or stay `Surface`'s, with what cost to accessibility, testing and layout. The answer shapes the layout, measuring and drawing areas; `Surface`'s place afterwards. The yardstick puts `background` (22% of files) and `border` (8%) first of every gap; `blur` is never reached. Whether `composed {}` fits the design comes with it (the `Modifier.Node` API is out of scope). From [Compose parity](0431-compose-parity.md).
