---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: layout, arrangements and sizes

## Question

How compose-raven offers Compose's arrangements and sizing modifiers: `Arrangement.Center`, `End`, `Bottom`, `SpaceBetween`, `SpaceAround` and `SpaceEvenly` on `Row`, `Column`, `FlowRow` and the lazy layouts; `fillMaxWidth(fraction)` and its kin; `aspectRatio`, `wrapContentSize`, `requiredSize` and its kin; `zIndex`; and, from the yardstick, `weight(fill)`, `matchParentSize` and `FlowRow`'s second arrangement. By reach, `aspectRatio`, `fillMax*(fraction)`, the missing arrangements, `weight(fill)` and `matchParentSize` come first; `required*`, `zIndex`, `SpaceAround` and `Bottom` are barely reached (candidates to rule out). What Raven's panels already do (alignment, justification, spacing), what needs a Raven change, and how section 12's rows on `fillMax*` along a main axis behaving as `weight(1f)` resolve. From [Compose parity](0431-compose-parity.md).
