---
status: closed
---

# Icons: the raven.compose-icons generator

Build the generator in `build-logic`, as [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity) designs it. This comes first, in parallel with
[Drawing: baked ImageVector and shared vector textures](0521-drawing-baked-imagevector-and-shared-vector-textures.md),
since its tests check generated text, not compiled icons. Decided in
[Icons: the generator](0501-icons-the-generator.md), on [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Deliverables

- [x] The `raven.compose-icons` precompiled plugin, with its code in `RavenIcons.kt`.
  - [x] It is a `@CacheableTask`, with the source folder (relative paths), package and namespace as
        inputs, and adds its output to `nativeMain`.
  - [x] It regenerates everything on any change.
- [x] Reader → drawing → writer:
  - [x] An Android vector-drawable reader. It reads `pathData`, `fillAlpha`, `fillType` and
        `autoMirrored`, ignores the white `fillColor` and `tint`, and fails on anything else
        (stroke, `<group>`, `<clip-path>`, gradient, a second colour, an unknown attribute), naming
        the file.
  - [x] A writer that produces
        `<svg width height viewBox><path d fill="currentColor"[ fill-opacity][ fill-rule="evenodd"]/>…</svg>`.
        Path data is verbatim with whitespace collapsed, in path order.
- [x] Output: one file per getter in `<package>.<style>`.
  - [x] Each is `public val Icons.<Style>.<Name>: ImageVector` with a cached backing field, built by
        `ImageVector.baked`.
  - [x] Names go from snake to Pascal case, with upstream's leading-digit rule.
  - [x] Each `autoMirrored` drawable is emitted twice: as `Icons.AutoMirrored.<Style>.<Name>`, and
        as the deprecated plain getter with a `ReplaceWith`.
- [x] Tests:
  - [x] JVM unit tests on fixtures: plain, TwoTone 0.3 and an odd alpha, **even-odd**,
        `autoMirrored`, a leading-digit name, and every rejection.
  - [x] Golden files: `Filled.Search`, `AutoMirrored.Filled.ArrowBack` with its deprecated twin, a
        TwoTone icon, and the even-odd fixture.
  - [x] A TestKit functional test: the output is wired into `nativeMain`, and a second run is up to
        date or comes from the cache.

## As built

- **`build-logic/src/main/kotlin/RavenIcons.kt`**:
  - `RavenIconsExtension` (`source`, `packageName`, `namespace`) and `GenerateRavenIcons`, a
    `@CacheableTask` whose inputs are the source folder (relative paths), package and namespace.
  - The **reader** (`readDrawable`) parses the drawable with a DOM parser, doctypes refused. It
    allows only `<path>` children with `pathData`, `fillColor` (white in any spelling, which is
    dropped), `fillAlpha` and `fillType`, and the `<vector>` attributes `width`, `height`,
    `viewportWidth`, `viewportHeight`, `tint` and `autoMirrored`. Everything else is an
    `IconException` naming the file and why: groups, clip paths, strokes, `aapt:attr` gradients, a
    second colour, unknown attributes, a bad alpha or fill type.
  - The **drawing** is `IconDrawing` with its `IconPath`s.
  - The **writer**:
    - `bakedSvg` produces the decided subset.
    - `iconSources` makes one file per getter, sorted, and collects every failure before throwing a
      single `GradleException`.
    - Getters cache in `_name` and keep their SVG in a file-private `const val SVG`.
  - The deprecated plain twin of an AutoMirrored icon carries upstream's message and a `ReplaceWith`
    with its import.
- **`raven.compose-icons.gradle.kts`**:
  - The defaults are `icons/`, `raven.compose.material.icons`, and `<package>.Icons` as the
    namespace.
  - The output, `build/generated/ravenIcons/kotlin`, is added to `nativeMain`.
- **`kotlinTextLiteral`** in `RavenResources.kt` became `internal`, so both generators share it.
- **Tests**, 19 in build-logic, all passing:
  - `RavenIconsTest` (9): the reader and writer on fixtures, every rejection, the full failure
    list, names, file layout, and the golden files.
  - `RavenIconsPluginTest` (3, TestKit): wired into `nativeMain` and up to date the second time, a
    changed drawable regenerated and a clean build `FROM_CACHE`, and a bad drawable failing the
    build.
  - The fixtures are **stand-ins drawn for the tests**, not Google's files: search, arrow_back
    (`autoMirrored`), a TwoTone star at 0.3, an even-odd frame, and `3d_box` at 0.87. The real
    drawables arrive with [Icons: the core module](../0523-icons-the-core-module.md), whose pixel
    test covers them.
  - Golden files are in `src/test/resources/icons/golden`; `RAVEN_UPDATE_GOLDEN=1` rewrites them for
    review.
- **Not yet proved:** that the generated files compile. That waits for the core module, which
  needs the `Icons` objects.
