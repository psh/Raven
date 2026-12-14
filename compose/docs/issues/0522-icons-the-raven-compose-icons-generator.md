---
status: open
---

# Icons: the raven.compose-icons generator

Build the generator in `build-logic`, as [Bundled Material icons](../spec.md#bundled-material-icons-compose-parity) designs it. This comes first, in parallel with
[Drawing: baked ImageVector and shared vector textures](archive/0521-drawing-baked-imagevector-and-shared-vector-textures.md),
since its tests check generated text, not compiled icons. Decided in
[Icons: the generator](archive/0501-icons-the-generator.md), on [Compose parity: Material Icons](maps/0449-compose-parity-material-icons.md).

## Deliverables

- [ ] The `raven.compose-icons` precompiled plugin, with its code in `RavenIcons.kt`.
  - [ ] It is a `@CacheableTask`, with the source folder (relative paths), package and namespace as
        inputs, and adds its output to `nativeMain`.
  - [ ] It regenerates everything on any change.
- [ ] Reader → drawing → writer:
  - [ ] An Android vector-drawable reader. It reads `pathData`, `fillAlpha`, `fillType` and
        `autoMirrored`, ignores the white `fillColor` and `tint`, and fails on anything else
        (stroke, `<group>`, `<clip-path>`, gradient, a second colour, an unknown attribute), naming
        the file.
  - [ ] A writer that produces
        `<svg width height viewBox><path d fill="currentColor"[ fill-opacity][ fill-rule="evenodd"]/>…</svg>`.
        Path data is verbatim with whitespace collapsed, in path order.
- [ ] Output: one file per getter in `<package>.<style>`.
  - [ ] Each is `public val Icons.<Style>.<Name>: ImageVector` with a cached backing field, built by
        `ImageVector.baked`.
  - [ ] Names go from snake to Pascal case, with upstream's leading-digit rule.
  - [ ] Each `autoMirrored` drawable is emitted twice: as `Icons.AutoMirrored.<Style>.<Name>`, and
        as the deprecated plain getter with a `ReplaceWith`.
- [ ] Tests:
  - [ ] JVM unit tests on fixtures: plain, TwoTone 0.3 and an odd alpha, **even-odd**,
        `autoMirrored`, a leading-digit name, and every rejection.
  - [ ] Golden files: `Filled.Search`, `AutoMirrored.Filled.ArrowBack` with its deprecated twin, a
        TwoTone icon, and the even-odd fixture.
  - [ ] A TestKit functional test: the output is wired into `nativeMain`, and a second run is up to
        date or comes from the cache.
