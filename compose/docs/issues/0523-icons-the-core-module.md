---
status: open
blocked_by: [0521, 0522]
---

# Icons: the core module

Vendor the core drawables and build `compose-raven-material-icons-core`, as [Bundled Material icons](../spec.md#bundled-material-icons-compose-parity) designs it. This
comes after [Drawing: baked ImageVector and shared vector textures](archive/0521-drawing-baked-imagevector-and-shared-vector-textures.md)
and [Icons: the raven.compose-icons generator](archive/0522-icons-the-raven-compose-icons-generator.md).
Decided in [Icons: the module, styles and NOTICE](archive/0502-icons-the-module-styles-and-notice.md)
and [Icons: Google's Material SVGs as the source](archive/0497-icons-googles-material-svgs-as-the-source.md),
on [Compose parity: Material Icons](maps/0449-compose-parity-material-icons.md).

## Deliverables

- [ ] The 245 core drawables from `google/material-design-icons@10ecc147`, unmodified, in
      `compose/compose-raven-material-icons-core/icons/<style>/<snake_name>.xml`.
  - [ ] Upstream's `LICENSE` sits beside them, with a `README.md` giving the pin and each file's
        upstream path.
- [ ] The module, opt-in, `api`-depending on compose-raven-ui, applying `raven.compose-icons`, and
      included in `settings.gradle.kts`.
- [ ] A hand-written `Icons.kt` in `raven.compose.material.icons`:
  - [ ] `Icons`, with `Default = Filled` and the objects `Filled`, `Outlined`, `Rounded`,
        `Sharp` and `TwoTone`
  - [ ] `Icons.AutoMirrored`, with the same five and its own `Default`
- [ ] `materialIcon` and `materialPath` moved here from foundation, with `ImageVectorTest` following
      them.
- [ ] A `THIRD_PARTY.md` row in the "included in the repository" table. `NOTICE` doesn't change.
- [ ] Tests:
  - [ ] Every generated icon's baked text and `toSvg()` of its parsed `root` rasterise to the same
        pixels.
  - [ ] The getter names match upstream's 280, from a checked-in list taken from `api/current.txt`.
- [ ] Measured once and recorded here: identical string literals are kept once in a release binary.
- [ ] Spec: [Bundled Material icons](../spec.md#bundled-material-icons-compose-parity) written as built.
