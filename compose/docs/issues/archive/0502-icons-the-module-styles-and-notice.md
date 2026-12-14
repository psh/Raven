---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: [0497, 0499]
assignee: paul
---

# Icons: the module, styles and NOTICE

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

How the icons reach an app:

- **Module.** Is there an opt-in module (`compose-raven-material-icons-core`), or are the icons part
  of `compose-raven-ui`?
  [The binary findings](0499-icons-what-a-baked-icon-costs-in-a-native-binary.md) say
  unused icons are free in release builds, so the question turns on build time, klib size and
  debug binaries (about 117 bytes per icon).
- **Styles.** Which styles ship? How do `Icons.Default` (an alias of `Filled`) and
  `Icons.AutoMirrored` work under right-to-left with the existing `autoMirror`?
- **Licensing.** Where do the vendored SVGs and the license and NOTICE live, and what does the spec
  say about them?
- **Existing helpers.** What happens to `materialIcon`/`materialPath` from
  [Drawing and colour: ImageVector](0450-drawing-and-colour-imagevector.md)?

## Resolution

Resolved 2026-12-13 by grilling with the user.

- **Module.** A separate opt-in module, `compose-raven-material-icons-core`, named after upstream's
  artifact. It `api`-depends on compose-raven-ui. Keeping it apart keeps the generated files, their
  debug code and the generator task out of every other build. The extended set would be its
  sibling, `compose-raven-material-icons-extended`.
- **`Icons` and the helpers.** A hand-written `Icons.kt` in the module (package
  `raven.compose.material.icons`) mirrors upstream: `Icons` with `Default = Filled`, the objects
  `Filled`, `Outlined`, `Rounded`, `Sharp` and `TwoTone`, and `Icons.AutoMirrored` with the same
  five plus its own `Default`. `materialIcon` and `materialPath` move from foundation into this
  module, where upstream keeps them. Only `ImageVectorTest` used them, and that test moves with them
  or depends on the module.
- **Styles.** All five ship: 245 drawings and 280 getters, counting the deprecated plain twins of
  the 7 AutoMirrored names. Right-to-left needs nothing new: `autoMirror` flips through
  `rememberVectorPainter`'s layout-direction check, and the mirrored text is spliced in at runtime
  ([Icons: the baked ImageVector](0500-icons-the-baked-imagevector.md)).
- **Vendoring and licensing.**
  - The unmodified drawables go in `compose/compose-raven-material-icons-core/icons/<style>/<name>.xml`,
    as the generator's input rather than resources. Upstream's `LICENSE` sits beside them, with a
    `README.md` giving the pin (`google/material-design-icons@10ecc147`) and each file's upstream
    path.
  - `THIRD_PARTY.md` gets a new row in the "included in the repository" table: Apache-2.0, "the
    bundled icons of `compose-raven-material-icons-core`, turned into Kotlin by its build". The
    existing test-fixtures row stays.
  - `NOTICE` doesn't change: it already points at `THIRD_PARTY.md`, and upstream has no NOTICE.
  - The spec section states the license and links that row.
