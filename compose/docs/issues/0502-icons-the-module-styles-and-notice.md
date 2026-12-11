---
status: open
wayfinder: grilling
parent: 0449
blocked_by: [0497, 0499]
assignee: null
---

# Icons: the module, styles and NOTICE

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

How the icons reach an app:

- **Module.** Is there an opt-in module (`compose-raven-material-icons-core`), or are the icons part
  of `compose-raven-ui`?
  [The binary findings](archive/0499-icons-what-a-baked-icon-costs-in-a-native-binary.md) say
  unused icons are free in release builds, so the question turns on build time, klib size and
  debug binaries (about 117 bytes per icon).
- **Styles.** Which styles ship? How do `Icons.Default` (an alias of `Filled`) and
  `Icons.AutoMirrored` work under right-to-left with the existing `autoMirror`?
- **Licensing.** Where do the vendored SVGs and the license and NOTICE live, and what does the spec
  say about them?
- **Existing helpers.** What happens to `materialIcon`/`materialPath` from
  [Drawing and colour: ImageVector](archive/0450-drawing-and-colour-imagevector.md)?
