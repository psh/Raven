---
status: open
wayfinder: grilling
parent: 0449
blocked_by: [0519]
assignee: null
---

# Icons: the spec section and build tickets

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

The map's last step: write the locked section for bundled Material icons in
[`spec.md`](../spec.md#drawing-and-colour-compose-parity), and split the build into tickets.

- **Spec.** The section replaces "No bundled icons" and the `vectorResource` row of section 12. It
  gathers what the closed tickets decided and links the THIRD_PARTY row.
- **Build tickets.** How the work splits and in what order. Candidates:
  - the baked `ImageVector` and texture changes in compose-raven-ui, with `PathParser`
  - the generator in `build-logic`
  - vendoring and the module, with `Icons.kt` and the moved helpers
  - the proof from [Icons: proof](archive/0519-icons-proof.md)

  Which can run in parallel? Which close an API-coverage row
  ([`api-coverage.md`](../api-coverage.md))?
- **Glossary.** Whether any term beyond "Baked vector" needs adding before building starts.
