---
status: closed
wayfinder: map
---

# Compose parity: Material Icons

> **Off hold (2026-12-10)**, as a map of its own. It was a grilling ticket of
> [Compose parity](0431-compose-parity.md), set aside with
> [Compose parity: Material 3](../on-hold/0439-compose-parity-material-3.md); icons stand apart from
> Material's theme and components, so they restart here. It overturns the "no bundled icons" of
> [Icons and resources: vector icons](../archive/0207-icons-and-resources-vector-icons.md).

## Destination

A locked spec section, in [`spec.md`](../../spec.md#drawing-and-colour-compose-parity), for bundled
Material icons, plus the build tickets that carry it out, with nothing left to decide. Covered: Compose's
`Icons.Default`, `Filled`, `Outlined`, `Rounded`, `Sharp`, `TwoTone` and `AutoMirrored`, over the
`material-icons-core` set (49 names × 5 styles), **precompiled at build time** by a Gradle generator as close to ready as
Raven allows.

## Notes

- **Why**: the yardstick finds `Icons.*` in 10.9% of files, the largest gap left in drawing and
  colour. Mostly core icons (`Search`, `ArrowBack`, `MoreVert`, `Add`, `Close`, `Done`, `Settings`,
  `Star`, `Refresh`).
- **The path today** ([Drawing and colour: ImageVector](../archive/0450-drawing-and-colour-imagevector.md)):
  `ImageVector` is converted by `toSvg()` to SVG text twice, once in its own colours and once in
  `currentColor` for `Icon`'s mask. That text goes to `Rtexture_create_from_svg` at scale 0
  (nanosvg), which draws it again at every size and density. So the last thing that can be baked
  without a Raven change is the SVG text.
- **Settled at charting** (2026-12-10, with the user):
  - The precompiled form is an `ImageVector` that carries its SVG text, baked at build time, so
    `toSvg` is skipped. `Icons.Filled.Search` stays a real `ImageVector`, for API parity.
  - The source is Google's Apache-2.0 SVGs, vendored into the repository as a checked-in input.
    Gradle generates from them offline, with no network at build time.
  - The scope is the core set in every style. The extended set is out of scope (see below).
  - The generator is reusable (a `ravenIcons { }`-style task beside
    [`RavenXml.kt`](../../../build-logic/src/main/kotlin/RavenXml.kt)), but only Material icons are in
    scope here.
- **Built for the extended set too.** The core module ships alone, but everything it uses (the
  generator, the baked text, `PathParser`, the tests) must also handle what the extended set has
  beyond core: the even-odd fill rule (72 paths), alphas other than 0.3, and 421 AutoMirrored
  icons. Details are in [Icons: the extended set](../archive/0504-icons-the-extended-set.md).
- Nothing is released beyond the local machine. Vendoring and NOTICE are for the repository's own
  correctness, not a release.
- Each session calls the `grilling` and `domain-modeling` skills for grilling tickets. New terms
  (a baked icon, the generator) go in [`GLOSSARY.md`](../../../GLOSSARY.md) as they settle.
- No corpus code comes into the repository.

## Decisions so far

<!-- one line per closed ticket -->

- [Icons: Google's Material SVGs as the source](../archive/0497-icons-googles-material-svgs-as-the-source.md): the core set is 49 names × 5 styles (245 drawings, 7 AutoMirrored), pinned at `material-design-icons@10ecc147`. The Android vector drawables are the cleaner input, a choice now open in the generator ticket. They are Apache-2.0, added with a `THIRD_PARTY.md` row and no NOTICE change.
- [Icons: what a baked icon costs in a native binary](../archive/0499-icons-what-a-baked-icon-costs-in-a-native-binary.md): release builds strip unused icons entirely, even across klibs. A used icon costs about 1.9 KB as a `const` string and 2.6 KB as builder code, so the string form wins. The extended set's cost is build time and debug size, not release size.
- [Icons: what Raven's SVG reader takes and costs](../archive/0498-icons-what-ravens-svg-reader-takes-and-costs.md): baking the text saves only `toSvg`. The cost is rasterising, so the wins are a lazy colour texture, one texture per single-colour icon, and textures shared between call sites; never write `<clipPath>`.
- [Icons: the baked ImageVector](../archive/0500-icons-the-baked-imagevector.md): a baked vector is a plain `ImageVector` that carries one `const` `currentColor` SVG text and its single colour, through an opt-in `ImageVector.baked(...)`. Mirroring is spliced in at runtime, `root` is parsed lazily (adding `PathParser`), and equality stays structural without hashing `root`. The texture wins (lazy colour, single-colour mask, shared refcounted cache) apply to every `ImageVector`.
- [Icons: the generator](../archive/0501-icons-the-generator.md): a cacheable JVM task in `build-logic` (`raven.compose-icons`), split into reader, drawing and writer. It reads the vendored drawables, every file in a flattened `<style>/<name>.xml`, and writes one upstream-shaped getter file each in `raven.compose.material.icons.<style>`, deprecated AutoMirrored twins included. Path data is copied verbatim, even-odd is kept, anything outside the subset fails the build, and it is tested in four layers.
- [Icons: the module, styles and NOTICE](../archive/0502-icons-the-module-styles-and-notice.md): an opt-in `compose-raven-material-icons-core` module holding a hand-written `Icons.kt` (upstream's objects and `Default` aliases) and the moved `materialIcon`/`materialPath`. All five styles ship, with AutoMirrored. The drawables are vendored in the module with `LICENSE` and `README`, under a new THIRD_PARTY row, with no NOTICE change.
- [Icons: proof](../archive/0519-icons-proof.md): the yardstick scanner classifies icons by name (vendored names present, upstream's extended names "extended module", an app's own names ignored), and the target is no gap but the extended one. A new `samples/icons` gallery has search, style, size (18 to 96 dp) and right-to-left controls over a lazy grid, with eight preview tests and a texture-sharing test. The requirements doc gets a "Bundled Material icons" section.
- [Icons: the spec section and build tickets](../archive/0520-icons-the-spec-section-and-build-tickets.md): written into [spec section 6, Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity), with four build tickets: [Drawing: baked ImageVector and shared vector textures](../archive/0521-drawing-baked-imagevector-and-shared-vector-textures.md) and [Icons: the raven.compose-icons generator](../archive/0522-icons-the-raven-compose-icons-generator.md) in parallel, then [Icons: the core module](../archive/0523-icons-the-core-module.md), then [Icons: gallery sample and proof](../archive/0524-icons-gallery-sample-and-proof.md).
- [Icons: download the drawables at build time](../archive/0525-icons-download-the-drawables-at-build-time.md): revisits the vendoring above after the map closed. The drawables leave the repository; a checked-in manifest pins the commit and each file's SHA-256, and the plugin downloads them into the build folder, where the generator reads them.
- [Icons: manifests from an androidx version](../archive/0526-icons-manifests-from-an-androidx-version.md): the drawables come from androidx's `raw-icons`, what 1.7.x was generated from, and each module's manifest is written from its pinned artifact version and commit by `updateRavenIconsManifest`; both modules now match 1.7.8 exactly.
- [Icons: the gallery shows the extended set](../archive/0527-icons-the-gallery-shows-the-extended-set.md): `samples/icons` shows core and extended, a checkbox for each, from a catalog generated from the manifests.

## Not yet specified

<!-- clear: the map is closed -->

## Out of scope

- **XML drawables and an app's own SVGs** ([Icons: vectorResource through the generator](../archive/0516-icons-vectorresource-through-the-generator.md)): the corpora's 281 drawables need much more than the Material writer allows (several colours, groups, strokes, clips, gradients), and `painterResource` on XML fails too. That is resources parity, now [Compose resources: XML drawables](../0518-compose-resources-xml-drawables.md).
- **The extended set** ([Icons: the extended set](../archive/0504-icons-the-extended-set.md)): nothing about it is left to decide, so it is execution past the core destination. It is now a build ticket outside the map, [Material Icons: the extended module](../archive/0517-material-icons-the-extended-module.md). The yardstick finds 23 of about 95 icon-using files reaching past core.
- **Baking past SVG text** (a raster, or a parsed path form Raven reads directly). A raster loses
  sharpness at each density, and a parsed form needs a Raven change. This was ruled out at charting.
- **Material 3's theme and components**: [Compose parity: Material 3](../on-hold/0439-compose-parity-material-3.md),
  still on hold.
