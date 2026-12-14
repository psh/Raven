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

Shape it so an app's own SVG folder could go through it later, without building that now.
