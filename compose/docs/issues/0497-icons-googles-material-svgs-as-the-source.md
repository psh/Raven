---
status: open
wayfinder: research
parent: 0449
blocked_by: []
assignee: null
---

# Icons: Google's Material SVGs as the source

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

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
