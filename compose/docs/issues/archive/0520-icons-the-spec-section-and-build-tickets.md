---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: [0519]
assignee: paul
---

# Icons: the spec section and build tickets

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

The map's last step: write the locked section for bundled Material icons in
[`spec.md`](../../spec.md#drawing-and-colour-compose-parity), and split the build into tickets.

- **Spec.** The section replaces "No bundled icons" and the `vectorResource` row of section 12. It
  gathers what the closed tickets decided and links the THIRD_PARTY row.
- **Build tickets.** How the work splits and in what order. Candidates:
  - the baked `ImageVector` and texture changes in compose-raven-ui, with `PathParser`
  - the generator in `build-logic`
  - vendoring and the module, with `Icons.kt` and the moved helpers
  - the proof from [Icons: proof](0519-icons-proof.md)

  Which can run in parallel? Which close an API-coverage row
  ([`api-coverage.md`](../../api-coverage.md))?
- **Glossary.** Whether any term beyond "Baked vector" needs adding before building starts.

## Resolution

Resolved 2026-12-13 by grilling with the user. The design is written into
[spec section 6, Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity).

- **Spec edits:**
  - Drawing and colour's "No bundled icons" bullet now points at the new section, and its
    `vectorResource` part at [Compose resources: XML drawables](../0518-compose-resources-xml-drawables.md).
  - The "two textures" description is marked *Revised* (lazy, single-colour, shared).
- **Section 12:**
  - The `ColorFilter.tint` row gains the single-colour exception.
  - The "No bundled icons" row becomes "only the core Material icons are bundled".
  - The `vectorResource` row stays.
- **Build tickets:** four, the first two in parallel.
  1. [Drawing: baked ImageVector and shared vector textures](../0521-drawing-baked-imagevector-and-shared-vector-textures.md)
  2. [Icons: the raven.compose-icons generator](../0522-icons-the-raven-compose-icons-generator.md)
  3. [Icons: the core module](../0523-icons-the-core-module.md), after both
  4. [Icons: gallery sample and proof](../0524-icons-gallery-sample-and-proof.md), after the core module

  [Material Icons: the extended module](../0517-material-icons-the-extended-module.md) is now
  `blocked_by` the core module.
- **Not touched:** `api-coverage.md` (no Raven C API is bound) and the glossary ("Baked vector"
  is already there).
