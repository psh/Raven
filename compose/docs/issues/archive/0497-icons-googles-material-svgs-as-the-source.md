---
status: closed
wayfinder: research
parent: 0449
blocked_by: []
assignee: null
---

# Icons: Google's Material SVGs as the source

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

Where the vendored SVGs come from, and what they look like:

- **Source and version.** Which upstream source and version gives each of the five styles for exactly
  the names in `material-icons-core`? Candidates are the `material-design-icons` repository's SVGs,
  Material Symbols, or another.
- **Mapping.** Does every core name map one-to-one onto a file per style? Which icons are
  `AutoMirrored`?
- **Uniformity.** Is the drawing consistent across files? Check the viewport, whether files are
  path-only or carry other elements, `fill-opacity` (TwoTone's 0.3 layer), transforms and stray
  `fill` attributes.
- **License.** What license text and NOTICE do Apache-2.0 SVGs vendored into this repository need?

Record the core name list, the source pin (repository, commit or tag), and the anomalies a generator
must handle.

## Resolution

Resolved 2026-12-10 by research. Findings, with the full name table, are on the local branch
`research/icons-material-svg-source` (`compose/docs/research/icons-material-svg-source.md`). Nothing
was vendored.

- **The core set is 49 names, the same in all 5 styles: 245 drawings.** The list comes from
  androidx `CoreIcons.kt` at `b58645e4`, the last commit before the icon projects were removed.
  1.7.8 is the final release.
  - 7 of the names are AutoMirrored: `ArrowBack`, `ArrowForward`, `ExitToApp`,
    `KeyboardArrowLeft`, `KeyboardArrowRight`, `List` and `Send`.
  - Each of those 7 also has a deprecated plain getter with mirroring off, using the same paths.
  - That makes 280 getters, checked against the 1.7.8 sources jar and `api/current.txt`.
- **Pin: `google/material-design-icons` at `10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7`.** Its
  classic icon folders last changed at `3912baec` (2023-03-23). Every core name has exactly one
  file per style.
- **The recommendation is to vendor the Android vector-drawable XML, not the SVGs.**
  - The drawables are byte-for-byte what androidx generated `material-icons-core` from: 0
    differences across all 280.
  - They contain only `<vector>` and `<path>`, always on a 24-unit viewport, with SVG-compatible
    path data.
  - They are the only form that marks `autoMirrored`.
  - The SVGs draw the same pixels (0 differing at 192 px) but are messier. They have 219
    `fill="none"` paths and 15 rects, `<circle>`s, a `<polygon>`, mixed `opacity` and
    `fill-opacity`, and no mirroring flag.
  - This departs from the map's "Google's SVGs", so the choice is now part of
    [Icons: the generator](0501-icons-the-generator.md).
  - Material Symbols doesn't fit: it has no TwoTone style, a different viewBox, and redrawn shapes.
- **What a generator must handle in the drawables:**
  - Ignore the white `fillColor` and the `tint` attribute.
  - Write `fillAlpha="0.3"` (TwoTone only, on 32 paths) as `fill-opacity`.
  - Keep path order. TwoTone's 0.3 layer comes first, except in `home`.
  - Read `autoMirrored`.
  - Accept relative arcs (5 files).
  - A zero-length segment is harmless.
  - No `fillType`, groups, clips or transforms appear.
  - Many drawings are identical across styles, so their text can be shared.
- **License.** The files are Apache-2.0, with no upstream NOTICE or headers. Vendor them unmodified
  with upstream's `LICENSE` and a README giving the source and pin, as
  `compose-raven-foundation/src/nativeTest/resources/icons/google/` does. Add a `THIRD_PARTY.md`
  row. Raven's `NOTICE` already points there.
