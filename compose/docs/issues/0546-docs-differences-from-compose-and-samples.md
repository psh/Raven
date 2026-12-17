---
status: open
---

# Docs: Differences from Compose and Samples

Write the guide's Reference pages, as [Docs: the guide's outline and pages](archive/0534-docs-the-guides-outline-and-pages.md) placed them, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md).

## Deliverables

- [ ] `guide/reference/differences-from-compose.md`: the table **moved** from `spec.md` section 12, its
      single source from now on. Each row's "Section" column relinked to a guide page or the API
      reference (none into `spec.md`). The rule moves with it: a row comes out when its gap closes,
      and one goes in for each difference kept.
- [ ] `spec.md` section 12 becomes a pointer to the page; links to it across `compose/docs/` fixed.
- [ ] `guide/reference/samples.md`: every sample, a line on what it shows, the modules it uses, its
      `launch-*` command. No screenshots yet
      ([Docs: screenshots of the samples](archive/0540-docs-screenshots-of-the-samples.md)).
- [ ] The API reference in the nav, pointing at `api/`.

## Checks

- Every row of the old table is in the new page; no link into `spec.md` from the guide.
