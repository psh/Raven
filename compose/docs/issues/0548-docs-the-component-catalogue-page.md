---
status: open
---

# Docs: the component catalogue page

Write the guide's Components page as [Docs: the component catalogue](archive/0538-docs-the-component-catalogue.md)
decided, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after
[Docs: the site build](archive/0535-docs-the-site-build.md).

## Deliverables

- [ ] `compose/docs/guide/building-uis/components.md`: every public composable of the public
      modules, one row each (composable linked to its API page, Compose equivalent or "Raven only",
      Raven widget, one sentence), in the decided groups, optional modules last.
- [ ] Facts taken from the code's `WidgetDescriptor`s and KDoc, and spec section 8; no link into the
      spec.
- [ ] **The check**: a Gradle task, run by `docsSite`, that lists the public `@Composable` functions
      of the public modules (from the sources, or Dokka's output) and fails on any missing from the
      page, or any the page names that no longer exist.
- [ ] A note in "Writing the docs" (the README) that a new composable needs its row.

## Checks

- Removing a row fails the build; adding a composable without a row fails it too.
- Every API link resolves in strict mode.
