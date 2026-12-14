---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: [0498]
assignee: paul
---

# Icons: the baked ImageVector

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

What a baked icon *is* in `raven.compose.ui.graphics.vector`:

- **Carrying the text.** How does an `ImageVector` carry its pre-written SVG text: an internal field,
  a subclass or a provider? How do `VectorPainter` and `toSvg` prefer it? Given
  [the reader findings](0498-icons-what-ravens-svg-reader-takes-and-costs.md), are the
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

## Resolution

Resolved 2026-12-13 by grilling with the user. A **baked vector** (now in
[`GLOSSARY.md`](../../../GLOSSARY.md)) is a plain `ImageVector` that carries its SVG text.

- **Carrying the text.** An `internal val svg: String?` on `ImageVector`, with no subclass or
  provider. `VectorPainter` uses it when it is set and calls `toSvg()` otherwise. The text is a
  `const` String: it is the smallest in a release binary and stripped when unused. It is encoded only
  when the texture cache misses (once per distinct icon), so the allocation doesn't matter. The
  other forms lose: a top-level `ByteArray` is set up per file, and a C array needs cinterop per set.
- **The factory.** `@InternalComposeRavenApi fun ImageVector.Companion.baked(name, defaultWidth,
  defaultHeight, viewportWidth, viewportHeight, svg: String, colour: Color, autoMirror: Boolean)`
  sits in compose-raven-ui and is public so the icons module can reach it. It trusts its text:
  checking the text is the generator's job.
- **One text, in `currentColor`.** Only the `currentColor` text is baked, with the vector's one
  colour recorded beside it (black for Material). Its colour drawing is the same mask tinted with
  that colour. **Single-colour** means every paint is one RGB, with alpha free per path and folded
  into it, so TwoTone's 0.3 layer counts. The generator rejects a drawing with a genuine second
  colour; none exists in the core set.
- **Mirroring at runtime.** No mirrored text is baked. When the cache misses for the mirrored key,
  the baked text is wrapped in `<g transform="matrix(-1 0 0 1 w 0)">` just after the `<svg>` header.
- **`root` is lazy.** It is built on first access by parsing the baked path data with a Kotlin port
  of Compose's `PathParser`. `addPathNodes(String)` becomes public API, which adds to parity.
  Release builds strip the parser unless something touches `root`.
- **Equality.** It stays structural, as in Compose:
  - Identity is checked first.
  - Two baked vectors compare by their text.
  - A baked vector against a hand-built one compares `root`, which parses it.
  - `hashCode` leaves `root` out for every vector (name, sizes, viewport, `tintColor`,
    `autoMirror`), so hashing never parses. The cost is cache collisions among hand-built vectors
    with an empty name, which fall back to a deep `equals`.
- **`tintColor`.** The factory takes none, so a baked vector is always `Unspecified`, as Compose's
  Material icons are. One rule covers every vector's colour: `tintColor` when it is specified,
  otherwise the recorded colour (or the one solid paint, for a hand-built vector).
- **Textures, for every `ImageVector`:**
  - The colour texture is lazy: `Image` makes it on first use, and `Icon` never does.
  - A single-colour vector uses one texture: the mask, tinted with its colour. On `Image`, a
    `ColorFilter.tint(F)` replaces that colour, as Compose's default `SrcIn` does. A multi-colour
    vector keeps the multiply it has today.
  - Textures are shared through a refcounted cache keyed by (vector, mirrored) and freed at zero
    references, as `Ricon_get` does.
