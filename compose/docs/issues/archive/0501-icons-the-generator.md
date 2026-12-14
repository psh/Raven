---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: [0497, 0500]
assignee: paul
---

# Icons: the generator

From [Compose parity: Material Icons](../0449-compose-parity-material-icons.md).

## Question

The Gradle side:

- **Form.** Is it a `build-logic` plugin and task beside `RavenXml.kt`, written in Kotlin on the JVM,
  or a tool in `compose/tools`?
- **Input.** What does it take in: the vendored folder's layout, a name list, the styles? Should
  it read Android vector drawables instead of SVGs? Per
  [the source findings](0497-icons-googles-material-svgs-as-the-source.md), the drawables
  match upstream exactly, are cleaner, and carry `autoMirrored`.
- **Sharing.** Drawings identical across styles: is their text shared?
- **Output.** What does it emit: one file per icon or per style, in the package
  `androidx.compose.material.icons…` or Raven's, with the `Icons.Filled.X` extension properties?
- **Normalising.** How does it turn SVG into the baked form that
  [Icons: the baked ImageVector](0500-icons-the-baked-imagevector.md) fixes?
- **Build and tests.** How is it kept incremental and cacheable, and how is it tested (golden files,
  or an SVG-in, baked-text-out round trip against `toSvg`)?
- **Even-odd fill.** The generator must read a drawable's `android:fillType="evenOdd"` and write
  `fill-rule="evenodd"`, and its tests must cover it with a fixture, even though no core icon uses
  it. That keeps the core module compatible with the extended set. Upstream's `material-icons-extended` 1.7.8 sources (generated from the same drawables) hold 11,100 icons and 28,759 paths, checked 2026-12-13. All are black `materialPath` fills, with no groups, clips, strokes or explicit colours. 421 are AutoMirrored. Alphas are 0.3 on 1,758 paths, plus 0.2, 0.87 and 0.9 in four TwoTone icons. **72 paths use the even-odd fill rule**, which core never does.

Shape it so an app's own SVG folder could go through it later, without building that now.

## Resolution

Resolved 2026-12-13 by grilling with the user.

- **Form.** A precompiled plugin, `raven.compose-icons.gradle.kts`, with its code in `RavenIcons.kt`
  in `build-logic`. It runs in the JVM inside Gradle, as `GenerateResClass` does, not as a native
  tool or a `compose/tools` script.
  - The task is a `@CacheableTask`. Its inputs are the source folder (relative paths), the package
    and the namespace. It regenerates the whole set on any change.
  - Inside, it is split into **reader → drawing → writer**. The drawing is a plain list of (path
    data, alpha, fill rule) plus `autoMirrored`. Only the Android vector-drawable reader is built
    now, and an SVG reader can be added later without touching the writer.
- **Input.** The vendored Android vector drawables, as
  [the source findings](0497-icons-googles-material-svgs-as-the-source.md) recommend, in a flattened
  `<style>/<snake_name>.xml` layout (`filled/arrow_back.xml`).
  - The files stay unmodified, and a README maps each back to its path at the pin.
  - There is no name list: every file in the folder is generated, so which names ship is a
    vendoring decision.
- **No sharing in source.** Identical drawings across styles each get their own string literal.
  Kotlin/Native keeps one copy of identical literals in a binary. That is to be measured once and
  recorded in the build ticket, not assumed. The extended set can revisit sharing if klib size
  calls for it.
- **Output.** One file per getter, in upstream's shape:
  - It sits in Raven's package `raven.compose.material.icons.<style>`
    (`raven/compose/material/icons/filled/Search.kt`).
  - The getter is `public val Icons.Filled.Search: ImageVector`, with a private cached backing field
    (`_search`), so the instance is stable and equality hits its identity fast path.
  - Names go from snake to Pascal case, with upstream's rule for a leading digit (`_3dRotation`).
  - An `autoMirrored` drawable becomes `Icons.AutoMirrored.<Style>.X` with `autoMirror = true`, and
    also a deprecated plain `Icons.<Style>.X` with mirroring off and a `ReplaceWith`, as upstream
    does: 280 getters for core.
  - Where the `Icons` objects live and which styles ship stay with
    [Icons: the module, styles and NOTICE](../0502-icons-the-module-styles-and-notice.md). The
    generator takes a package.
- **Normalising.** Each drawable becomes
  `<svg width="24" height="24" viewBox="0 0 24 24"><path d="…" fill="currentColor"[ fill-opacity][ fill-rule="evenodd"]/>…</svg>`,
  passed to the baked factory with black as its colour.
  - `pathData` is copied verbatim with whitespace collapsed, and path order is kept.
  - `xmlns`, the white `fillColor` and `tint` are dropped.
  - `fillAlpha` becomes `fill-opacity`, and `fillType="evenOdd"` becomes `fill-rule="evenodd"`.
    Even-odd is required although core never uses it, so the module is compatible with the extended
    set.
  - Strokes, `<group>`, `<clip-path>`, gradients, a second fill colour or an unknown attribute fail
    the build, naming the file. Nothing is silently dropped.
- **Tests, in four layers:**
  1. JVM unit tests of the reader and writer on fixture drawables: plain, TwoTone 0.3 and an odd
     alpha, **even-odd**, `autoMirrored`, a leading-digit name, and every rejection.
  2. Golden generated files compared byte for byte: `Filled.Search`,
     `AutoMirrored.Filled.ArrowBack` with its deprecated twin, a TwoTone icon, and the even-odd
     fixture.
  3. A TestKit functional test: the output is wired into `nativeMain`, and a second run is up to
     date or comes from the cache.
  4. A native test in the icons module: every generated icon's baked text and `toSvg()` of its
     lazily parsed `root` rasterise to the same pixels, and the getter names match upstream's 280
     from a checked-in `api/current.txt` list.
- **`vectorResource`** is now a ticket of its own,
  [Icons: vectorResource through the generator](../0516-icons-vectorresource-through-the-generator.md).
  An app's own SVG folder stays in the map's fog.
