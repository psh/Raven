---
status: closed
---

# Drawing: baked ImageVector and shared vector textures

Build the baked vector and the texture changes in compose-raven-ui, as [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity) designs them. This comes
first, in parallel with [Icons: the raven.compose-icons generator](../0522-icons-the-raven-compose-icons-generator.md).
No Raven change. Decided in [Icons: the baked ImageVector](0500-icons-the-baked-imagevector.md),
on [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Deliverables

- [x] `ImageVector` carries an internal `svg: String?` and the colour it stands for. The factory is
      `@InternalComposeRavenApi ImageVector.Companion.baked(name, defaultWidth, defaultHeight,
      viewportWidth, viewportHeight, svg, colour, autoMirror)`, with no `tintColor` and no runtime check.
- [x] `PathParser` and `addPathNodes(String)`, Compose's. A baked vector's `root` is built lazily
      from its text, with each path's `fill-opacity` and `fill-rule="evenodd"` read back.
- [x] Equality as decided: identity first, two baked vectors by their text, a baked vector against a
      hand-built one by `root`. `hashCode` (name, sizes, viewport, `tintColor`, `autoMirror`) never
      reads `root`.
- [x] `VectorPainter`:
  - [x] Uses the baked text when there is one, and `toSvg()` otherwise.
  - [x] Makes the colour texture only when `Image` needs it.
  - [x] A single-colour vector (one RGB, alpha free per path, or a `tintColor`) uses its mask
        alone, tinted with its colour. On `Image`, a `ColorFilter.tint` replaces that colour.
  - [x] Textures are shared through a refcounted cache keyed by (vector, mirrored) and freed at zero.
  - [x] The mirrored text is spliced in at runtime, on a cache miss.
- [x] Tests:
  - [x] parser round trips, even-odd included
  - [x] equality and hash between baked and hand-built vectors
  - [x] `Image` of a single-colour vector drawing black, and the tint replacing it
  - [x] one `Icons`-shaped baked Star at 24 and 96 dp side by side: both sharp, one texture
  - [x] 50 `Icon`s of one vector making one texture
  - [x] a mirrored vector under right-to-left
- [x] Spec: any change to the `ImageVector` paragraphs of section 6 written as built.

## As built

- **`ImageVector`** (`compose-raven-ui`, `graphics/vector/ImageVector.kt`):
  - The constructor is private, taking a lazy root. The old internal constructor stays for
    `Builder`.
  - `svg` and `bakedColour` are internal, and `singleColour` is computed once.
  - `ImageVector.baked(...)` is an `@InternalComposeRavenApi` member of the public companion.
  - A baked `root` is read back with a small regex over `<path>` elements, as `materialPath` writes
    paths, so a baked star equals the star built by hand (`BakedVectorTest`).
- **`PathParser.kt`**: Compose's `PathParser` (`parsePathString`, `addPathNodes`, `toNodes`,
  `clear`; no `toPath`) and the top-level `addPathNodes(String?)`.
  - It reads compact numbers (`-1-2`, `1.5.5`, exponents), packed arc flags, and the implicit
    line-to after a move-to.
  - It throws on an unknown letter or a short command.
- **`VectorPainter`**:
  - Its texture is the mask for a single-colour vector, otherwise the colour texture, made on first
    use.
  - Its `mask` is an inner painter.
  - Its `intrinsicTint` is the single colour.
  - Textures come from `VectorTextures`, a refcounted map in the host's caches keyed by (vector,
    mirrored, mask). The last release closes the bitmap.
  - A baked vector's mirrored text is spliced in by `maskSvg`.
- **`Painter.intrinsicTint`** (`@InternalComposeRavenApi`) is new. Foundation's `Image` uses it as
  the tint when no colour filter is given.
- **A behaviour change for every vector:** the `currentColor` text keeps each solid paint's alpha
  (`fill-opacity` multiplied by the brush's alpha), so the mask matches Compose's `SrcIn` tint.
- **A side effect, written into the spec:** a one-colour `VectorPainter` handed to a widget other
  than `Image` or `Icon` shows its mask in that widget's text colour.
- **Tests:**
  - compose-raven-ui: `PathParserTest` (6) and `BakedVectorTest` (6).
  - foundation: `VectorTexturesTest` (4) covers the 24/96 dp star sharing one texture drawn at
    density ≥ 4, 50 icons making one texture freed with the last, `Image` tinted black or wholly
    red, and a mirrored baked arrow.
  - `ImageVectorTest` gains a multi-colour case, and its first test now expects the mask.
  - Full suites: compose-raven-ui 235 tests and foundation 806, no failures. Every module and
    sample compiles.
- **Spec:** an *As built* bullet under
  [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity).
