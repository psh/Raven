---
status: closed
wayfinder: research
parent: 0449
blocked_by: []
assignee: null
---

# Icons: what Raven's SVG reader takes and costs

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

What `Rtexture_create_from_svg` (nanosvg, in `src/render/texture.c` and `icons.c`) actually reads
and what it costs, so a baked icon is written in what Raven parses best:

- **Subset.** Which SVG features does it honour: `currentColor` (and how it's substituted),
  `fill-opacity`, `fill-rule`, `<g transform>`, `clip-path`, number formats?
- **Cost.** Where does the time go for a 24-dp icon: parsing the text, or rasterising at each scale?
- **Copying.** Does it copy the bytes? If so, a static `const` string can be passed without an
  allocation on the Kotlin side.
- **Sharing.** Could the colour and `currentColor` textures share one parse?

The answer says how much of "ready" baking the text really buys.

## Resolution

Resolved 2026-12-10 by research. Findings are on the local branch `research/icons-raven-svg-reader`
(`compose/docs/research/icons-raven-svg-reader.md`, with a nanosvg timing harness beside it).

- **Baking the text saves little.** It removes only Kotlin's `toSvg()` and `encodeToByteArray()`.
  On the C side, parsing a 24-dp icon takes 3–9 µs and rasterising takes 22–65 µs (24–96 px), so
  rasterising is about 85% of a first draw. Raven always copies the bytes and always parses them.
  At scale 0 it keeps its own copy and parses again from the text on every scale step. The parsed
  `NSVGimage` is never kept.
- **Static bytes.** A top-level `ByteArray` (passed with `refTo(0)`), or a C `static const char[]`
  through cinterop as `Ricon_get` stores Lucide, avoids a Kotlin allocation per use. A Kotlin
  `String` constant still allocates through `encodeToByteArray`.
- **What to write.** Write `<svg width height viewBox>`, a compact `<path d>`, and
  `fill="currentColor"` or `#rrggbb` with `fill-opacity`. Add `fill-rule` where needed and explicit
  stroke attributes. Fold each alpha into its path. **Never `<clipPath>`**: nanosvg doesn't read
  clips (nor `<use>`, masks or filters), and `opacity` replaces its group's value rather than
  multiplying it. Shorter path data is the only size that matters, at about 1 µs per 150 bytes.
- **`currentColor`.** Raven's patched nanosvg turns an all-`currentColor` SVG into a white mask that
  widgets tint. An SVG that mixes `currentColor` with other colours stays black.
- **Bigger wins than baking**, none needing a Raven change:
  - Make `VectorPainter`'s colour texture lazy. `Icon` only shows the mask, yet it pays about 40 µs
    to make the colour texture.
  - Use one texture for single-colour icons. Every Material core icon is a black fill.
  - Share textures between call sites with a refcounted cache keyed by vector and mirroring, as
    `Ricon_get` does. Today 50 `Icon(Icons.Filled.Star)` make 50 textures and 50 rescale jobs.
- **A bug found**, filed as [ImageVector clips drawn as black shapes](../0503-imagevector-clips-drawn-as-black-shapes.md).
