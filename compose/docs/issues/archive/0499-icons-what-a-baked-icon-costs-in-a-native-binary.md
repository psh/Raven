---
status: closed
wayfinder: research
parent: 0449
blocked_by: []
assignee: null
---

# Icons: what a baked icon costs in a native binary

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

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

## Resolution

Resolved 2026-12-10 by research and a spike. The findings, number tables and a reproducible spike
(`compose/spikes/icon-cost/`) are on the local branch `research/icons-native-binary-cost`
(`compose/docs/research/icons-native-binary-cost.md`). Setup: Kotlin 2.4.21, macOS arm64, synthetic
Material-shaped icons averaging 630 characters each.

- **Unused icons cost nothing in a release binary**, in either form, even from another module's
  klib.
  - Release binaries compile every module as one program.
  - Kotlin/Native's dead-code pass (`DCE.kt`) drops unreferenced getters, and a lazy `_x` backing
    field doesn't keep them alive.
  - A string constant is emitted only if code that uses it survives.
  - An app using 10 icons gets the same binary whether the module holds 10 icons or 10,000.
- **What a used icon costs:**

  | Form | One icon | 10 icons | 100 icons |
  |---|---|---|---|
  | `const` SVG string | about 1.9 KB | +21.5 KB | +193 KB |
  | String with the app's experimental `latin1Strings` option | about 1.3 KB | +14.2 KB | +129 KB |
  | Builder code | about 2.6 KB | +42.9 KB | +281 KB |

  The builder form's first icon costs 16.8 KB more, because it pulls in `PathBuilder` and
  `PathNode`.
- **Debug builds are the exception.** Unused strings are dropped, but about 117 bytes of code
  remain per icon in both forms. That is about 1.1 MB for a 10,000-icon module. The release cache
  strips unused icons too (32 bytes in all).
- **Build cost for 10,000 icons:**

  | Form | Generated sources | klib | Compile |
  |---|---|---|---|
  | String | 12.6 MB | 37 MB | 11 s |
  | Builder | 24.2 MB | 88 MB | 36 s |

- **For the map:**
  - The string form wins on every measure.
  - The extended set can ship the same way as the core set. What decides it is build time, klib
    size and debug binaries, not release size.
