---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: a zero-insets WindowInsets

## Question

Whether compose-raven ships `WindowInsets` that are always zero (`WindowInsets.safeDrawing`, `statusBars`, `only`, `WindowInsetsSides`, `windowInsetsPadding`) so common code that calls them compiles: all four corpora of the yardstick do, from 4% of files. Insets as behaviour stay out of scope (Android-only); the question is whether a stub that does nothing is honest enough, and where it lives. From [Compose parity](0431-compose-parity.md), proposed by [Compose parity: a yardstick](archive/0432-compose-parity-a-yardstick.md). `asPaddingValues` (0.7% of files) belongs here too, by [Compose parity: layout, arrangements and sizes](archive/0433-compose-parity-layout-arrangements-and-sizes.md).
