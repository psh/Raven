---
status: open
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: null
---

# Compose parity: animation

## Question

How compose-raven offers the rest of Compose's animation: `AnimatedContent` and `Crossfade` (one content leaving as another arrives), `animateContentSize`, `updateTransition` and `rememberInfiniteTransition`, and `animateEnterExit` inside `AnimatedVisibility`. Built on compose-raven's own animations and the render transform `AnimatedVisibility` uses (spec section 11's render transform), and how a size animation reaches Raven's layout. By reach: `AnimatedContent` with `togetherWith`, `animateContentSize`, `Crossfade`, infinite transitions; `updateTransition` and shared elements last. From [Compose parity](0431-compose-parity.md).
