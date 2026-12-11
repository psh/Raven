---
status: open
wayfinder: grilling
parent: 0449
blocked_by: [0498]
assignee: null
---

# Icons: the baked ImageVector

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

What a baked icon *is* in `raven.compose.ui.graphics.vector`:

- **Carrying the text.** How does an `ImageVector` carry its pre-written SVG text: an internal field,
  a subclass or a provider? How do `VectorPainter` and `toSvg` prefer it? Given
  [the reader findings](archive/0498-icons-what-ravens-svg-reader-takes-and-costs.md), are the
  bytes a top-level `ByteArray`, a C `static const char[]`, or a `String`?
- **Colour variant.** Is the colour variant baked as well as `currentColor`, or derived from one text?
- **Mirroring.** Is the mirrored variant baked, or is a transform added at runtime?
- **Node tree.** Is `root` still there, built lazily from path data, or left empty?
- **Textures.** Since rasterising dominates, which of the cheaper wins come with bundled icons?
  Options are a lazy colour texture, one texture for single-colour icons, and textures shared
  between call sites through a refcounted cache keyed by vector and mirroring. Are they for every
  `ImageVector`, or only baked ones?
- **Behaviour.** How do equality and `hashCode` behave against a hand-built `ImageVector` of the same
  drawing? What does `tintColor` do to a baked one?
