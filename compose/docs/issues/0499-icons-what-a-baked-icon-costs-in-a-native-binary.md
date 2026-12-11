---
status: open
wayfinder: research
parent: 0449
blocked_by: []
assignee: null
---

# Icons: what a baked icon costs in a native binary

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

What a baked icon costs a Kotlin/Native app, used and unused:

- **Stripping.** Does the K/N compiler strip an unused icon? That means a top-level
  `val Icons.Filled.Search: ImageVector` (lazy, as upstream writes them) and its `const` SVG strings,
  when the app never touches it, across a module boundary from a klib.
- **Used cost.** What does one icon add when used?
- **Module cost.** What does an app that uses ten icons pay for a module of ~100 icons × 5 styles,
  or of ~2,000 × 5?

Measure with a throwaway spike on a `samples/` app (release binary, macOS arm64), and compare string
constants against builder code. The answer settles whether the extended set can ship the same way,
and whether the core set needs its own module.
