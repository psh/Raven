---
status: open
---

# Drawing: baked ImageVector and shared vector textures

Build the baked vector and the texture changes in compose-raven-ui, as [Bundled Material icons](../spec.md#bundled-material-icons-compose-parity) designs them. This comes
first, in parallel with [Icons: the raven.compose-icons generator](0522-icons-the-raven-compose-icons-generator.md).
No Raven change. Decided in [Icons: the baked ImageVector](archive/0500-icons-the-baked-imagevector.md),
on [Compose parity: Material Icons](maps/0449-compose-parity-material-icons.md).

## Deliverables

- [ ] `ImageVector` carries an internal `svg: String?` and the colour it stands for. The factory is
      `@InternalComposeRavenApi ImageVector.Companion.baked(name, defaultWidth, defaultHeight,
      viewportWidth, viewportHeight, svg, colour, autoMirror)`, with no `tintColor` and no runtime check.
- [ ] `PathParser` and `addPathNodes(String)`, Compose's. A baked vector's `root` is built lazily
      from its text, with each path's `fill-opacity` and `fill-rule="evenodd"` read back.
- [ ] Equality as decided: identity first, two baked vectors by their text, a baked vector against a
      hand-built one by `root`. `hashCode` (name, sizes, viewport, `tintColor`, `autoMirror`) never
      reads `root`.
- [ ] `VectorPainter`:
  - [ ] Uses the baked text when there is one, and `toSvg()` otherwise.
  - [ ] Makes the colour texture only when `Image` needs it.
  - [ ] A single-colour vector (one RGB, alpha free per path, or a `tintColor`) uses its mask
        alone, tinted with its colour. On `Image`, a `ColorFilter.tint` replaces that colour.
  - [ ] Textures are shared through a refcounted cache keyed by (vector, mirrored) and freed at zero.
  - [ ] The mirrored text is spliced in at runtime, on a cache miss.
- [ ] Tests:
  - [ ] parser round trips, even-odd included
  - [ ] equality and hash between baked and hand-built vectors
  - [ ] `Image` of a single-colour vector drawing black, and the tint replacing it
  - [ ] one `Icons`-shaped baked Star at 24 and 96 dp side by side: both sharp, one texture
  - [ ] 50 `Icon`s of one vector making one texture
  - [ ] a mirrored vector under right-to-left
- [ ] Spec: any change to the `ImageVector` paragraphs of section 6 written as built.
