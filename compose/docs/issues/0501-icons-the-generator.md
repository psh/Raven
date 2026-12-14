---
status: open
wayfinder: grilling
parent: 0449
blocked_by: [0497, 0500]
assignee: null
---

# Icons: the generator

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

The Gradle side:

- **Form.** Is it a `build-logic` plugin and task beside `RavenXml.kt`, written in Kotlin on the JVM,
  or a tool in `compose/tools`?
- **Input.** What does it take in: the vendored folder's layout, a name list, the styles? Should
  it read Android vector drawables instead of SVGs? Per
  [the source findings](archive/0497-icons-googles-material-svgs-as-the-source.md), the drawables
  match upstream exactly, are cleaner, and carry `autoMirrored`.
- **Sharing.** Drawings identical across styles: is their text shared?
- **Output.** What does it emit: one file per icon or per style, in the package
  `androidx.compose.material.icons…` or Raven's, with the `Icons.Filled.X` extension properties?
- **Normalising.** How does it turn SVG into the baked form that
  [Icons: the baked ImageVector](archive/0500-icons-the-baked-imagevector.md) fixes?
- **Build and tests.** How is it kept incremental and cacheable, and how is it tested (golden files,
  or an SVG-in, baked-text-out round trip against `toSvg`)?
- **Even-odd fill.** The generator must read a drawable's `android:fillType="evenOdd"` and write
  `fill-rule="evenodd"`, and its tests must cover it with a fixture, even though no core icon uses
  it. That keeps the core module compatible with the extended set. Upstream's `material-icons-extended` 1.7.8 sources (generated from the same drawables) hold 11,100 icons and 28,759 paths, checked 2026-12-13. All are black `materialPath` fills, with no groups, clips, strokes or explicit colours. 421 are AutoMirrored. Alphas are 0.3 on 1,758 paths, plus 0.2, 0.87 and 0.9 in four TwoTone icons. **72 paths use the even-odd fill rule**, which core never does.

Shape it so an app's own SVG folder could go through it later, without building that now.
