---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: paul
---

# Compose parity: a zero-insets WindowInsets

## Question

Whether compose-raven ships `WindowInsets` that are always zero (`WindowInsets.safeDrawing`, `statusBars`, `only`, `WindowInsetsSides`, `windowInsetsPadding`) so common code that calls them compiles: all four corpora of the yardstick do, from 4% of files. Insets as behaviour stay out of scope (Android-only); the question is whether a stub that does nothing is honest enough, and where it lives. From [Compose parity](../maps/0431-compose-parity.md), proposed by [Compose parity: a yardstick](0432-compose-parity-a-yardstick.md). `asPaddingValues` (0.7% of files) belongs here too, by [Compose parity: layout, arrangements and sizes](0433-compose-parity-layout-arrangements-and-sizes.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Window insets](../../spec.md#window-insets-compose-parity), and filed as
[Window insets: zero on the desktop](../0479-window-insets-zero-on-the-desktop.md). No Raven change.

- **Honest enough**: desktop Compose's own system insets are zero, so compose-raven ships Compose's
  whole insets API with every system inset zero, and an app's own `WindowInsets(…)` working.
- **Where**: `raven.compose.foundation.layout`, as Compose's; `asPaddingValues` with it.
- **The map's Out of scope** now names insets as behaviour (system bars, the IME taking room), not
  the API.
