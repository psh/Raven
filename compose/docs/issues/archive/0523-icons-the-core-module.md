---
status: closed
blocked_by: [0521, 0522]
---

# Icons: the core module

Vendor the core drawables and build `compose-raven-material-icons-core`, as [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity) designs it. This
comes after [Drawing: baked ImageVector and shared vector textures](0521-drawing-baked-imagevector-and-shared-vector-textures.md)
and [Icons: the raven.compose-icons generator](0522-icons-the-raven-compose-icons-generator.md).
Decided in [Icons: the module, styles and NOTICE](0502-icons-the-module-styles-and-notice.md)
and [Icons: Google's Material SVGs as the source](0497-icons-googles-material-svgs-as-the-source.md),
on [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Deliverables

- [x] The 245 core drawables from `google/material-design-icons@10ecc147`, unmodified, in
      `compose/compose-raven-material-icons-core/icons/<style>/<snake_name>.xml`.
  - [x] Upstream's `LICENSE` sits beside them, with a `README.md` giving the pin and each file's
        upstream path.
- [x] The module, opt-in, `api`-depending on compose-raven-ui, applying `raven.compose-icons`, and
      included in `settings.gradle.kts`.
- [x] A hand-written `Icons.kt` in `raven.compose.material.icons`:
  - [x] `Icons`, with `Default = Filled` and the objects `Filled`, `Outlined`, `Rounded`,
        `Sharp` and `TwoTone`
  - [x] `Icons.AutoMirrored`, with the same five and its own `Default`
- [x] `materialIcon` and `materialPath` moved here from foundation, with `ImageVectorTest` following
      them.
- [x] A `THIRD_PARTY.md` row in the "included in the repository" table. `NOTICE` doesn't change.
- [x] Tests:
  - [x] Every generated icon's baked text and `toSvg()` of its parsed `root` rasterise to the same
        pixels.
  - [x] The getter names match upstream's 280, from a checked-in list taken from `api/current.txt`.
- [x] Measured once and recorded here: identical string literals are kept once in a release binary.
- [x] Spec: [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity) written as built.

## As built

- **Vendored** in `compose/compose-raven-material-icons-core/icons/`:
  - The 245 drawables, downloaded from
    `raw.githubusercontent.com/google/material-design-icons/10ecc147…/android/<cat>/<stem>/<folder>/black/res/drawable/<prefix>_<stem>_24.xml`.
    None failed, and they match the source research's counts: 284 paths, 35 `autoMirrored`, 32
    `fillAlpha`, 31 `strokeAlpha`.
  - Upstream's `LICENSE` from the same commit.
  - A `README.md` with the layout mapping and each stem's category.
- **The module**:
  - It is in `settings.gradle.kts`, with `api(:compose-raven-ui)` and the `raven.compose-icons` and
    Compose compiler plugins.
  - Its tests depend on foundation and compose-raven-test.
  - `Icons.kt` holds `Icons`, `Default`, the five styles and `AutoMirrored` with its five and its
    own `Default`.
  - `MaterialIcon.kt` was moved here from foundation with `git mv`, and its header updated.
  - The 245 generated files compile, each with its file-private `SVG`.
- **A generator fix**: 31 TwoTone paths carry `strokeAlpha="0.3"` with no stroke, which the
  generator had refused as a stroke. A `strokeAlpha` with no stroke colour is now accepted and
  ignored, with a test (build-logic: 20 tests).
- **Added to compose-raven-ui**: `ImageVector.bakedSvg`, `@InternalComposeRavenApi`, so this
  module's tests can read a baked vector's text.
- **Tests** (7, all passing):
  - `CoreIconsTest`:
    - All 280 upstream getters, from `api/current.txt` at `b58645e4` and checked in as
      `UpstreamGetters.kt`. Each is referenced, so a missing one doesn't compile, and each carries
      Compose's name, mirrors only under AutoMirrored, is 24 dp on a 24-unit viewport, and is made
      once.
    - The pixel round trip for every getter at 96 px: the baked text, and an SVG written by the test
      from the parsed `root`, decoded by `Rimage_decode` with **no differing byte**. That covers all
      320 paths of the 280 getters.
    - TwoTone `Home`'s opaque path first, and `Star`'s light layer under its outline.
  - `ImageVectorTest`, moved here from foundation (4).
  - Foundation now has 802 tests and compose-raven-ui 235, all passing, and every module and
    sample compiles.
- **Literals, measured once**: the drawables hold 40 groups of identical drawings (119 files). The
  largest group is clear/close in outlined and twotone, among others. Its six getters' text appears
  **once** in the debug test binary, which references all 280 getters, so Kotlin/Native keeps
  identical literals once. Measured in the debug test binary only; release builds weren't checked.
- **`THIRD_PARTY.md`** has a row in the "included in the repository" table. `NOTICE` doesn't
  change.
- **Spec**: the module's row in the modules table, and an *As built* bullet under
  [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity).
