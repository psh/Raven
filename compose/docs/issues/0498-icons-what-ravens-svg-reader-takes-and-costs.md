---
status: open
wayfinder: research
parent: 0449
blocked_by: []
assignee: null
---

# Icons: what Raven's SVG reader takes and costs

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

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
