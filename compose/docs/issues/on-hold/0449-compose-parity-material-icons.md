---
status: on-hold
wayfinder: grilling
parent: 0431
blocked_by: [0438]
assignee: null
---

# Compose parity: Material Icons

> **On hold (2026-12-10).** Set aside with [Compose parity: Material 3](0439-compose-parity-material-3.md): the aim for now is a familiar Compose experience in compose-raven's own vocabulary, not a bridge to Material. Icons can be built separately from Material's theme and components, so this comes off hold on its own.

## Question

Whether compose-raven offers Compose's bundled Material Icons, and which. The yardstick finds `Icons.*` in 10.9% of files, the largest gap in drawing and colour: `Icons.Default`, `Filled`, `Outlined` and `AutoMirrored`, mostly icons from `material-icons-core` (`Search`, `ArrowBack`, `MoreVert`, `Add`, `Close`, `Done`, `Settings`, `Star`, `Refresh`) with a few from the extended set (`Visibility`, `VisibilityOff`). With `ImageVector` in place ([Drawing and colour](../../spec.md#drawing-and-colour-compose-parity)), the question is whether to ship them as `ImageVector`s generated from Google's Apache-2.0 SVGs: an opt-in module or not, the core set alone or more, which styles (`Rounded`, `Sharp`, `TwoTone`), how `AutoMirrored` follows right-to-left, and the NOTICE that goes with them. It overturns the "no bundled icons" of [Icons and resources: vector icons](../archive/0207-icons-and-resources-vector-icons.md). From [Compose parity](../maps/0431-compose-parity.md).
