---
status: open
---

# Docs: Optional modules

Write the guide's Optional modules section, as [Docs: the guide's outline and pages](archive/0534-docs-the-guides-outline-and-pages.md) placed it, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md).

## Deliverables

- [ ] `guide/modules/navigation.md`: Navigation 3 (`compose-raven-navigation3`), Decompose, Circuit
      and Voyager (macOS only), and back handling.
- [ ] `guide/modules/maps.md`, `guide/modules/lottie.md`, `guide/modules/opengl-and-vulkan.md`.
- [ ] `guide/modules/raven-mcp.md`: the usage parts of `compose/docs/mcp.md` (enabling it, tools,
      the UI tools, `RAVEN_MCP`), moved over; `mcp.md` keeps the design and points to the page.
- [ ] Each page names its module and dependency line and links to its API reference.

## Checks

- Strict build passes; `mcp.md` and the page don't repeat each other.
