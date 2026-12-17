---
status: open
---

# API: module pages and the landing page

Write the API reference's module pages and landing page, as [Docs: the API reference's KDoc and module pages](archive/0539-docs-the-api-references-kdoc-and-module-pages.md) decided, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md).

## Deliverables

- [ ] A `Module.md` for each of the 17 public modules, headed exactly `# Module <name>`, wired in by
      the `raven.dokka` convention plugin's `includes`: a paragraph on what the module is, its
      dependency line, 3 to 5 links to its main entry points (fully qualified names), and a link to
      its guide page.
- [ ] The landing page, from the root's `includes`: the modules grouped as core (ui, foundation),
      testing (test, ui-test), optional modules, and Raven MCP (compose-raven-mcp, raven-mcp), with a
      link back to the guide.

## Checks

- Every module folder in the reference opens on its overview; every link in them resolves.
