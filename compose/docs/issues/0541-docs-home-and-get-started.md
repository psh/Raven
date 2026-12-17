---
status: open
---

# Docs: Home and Get started

Write the guide's Home page and its Get started section, as [Docs: the guide's outline and pages](archive/0534-docs-the-guides-outline-and-pages.md) placed them, on [compose-raven documentation](maps/0528-compose-raven-documentation.md). Built after [Docs: the site build](archive/0535-docs-the-site-build.md). The layers page is [Docs: the layers page](0537-docs-the-layers-page.md).

## Deliverables

- [ ] `guide/index.md`, **Home**: what compose-raven is and why, a minimal `hello` app, where to go next.
- [ ] `guide/get-started/getting-started.md`: the route that works today (`publishToMavenLocal` or
      `includeBuild`), the toolchain (JDK 17, CMake, MoltenVK on macOS, the X11 headers on Linux), a
      first window, running it; a marked place for Maven coordinates.
- [ ] `guide/get-started/coming-from-raven.md`: for C and XML users, how Raven's concepts map to
      compose-raven, and the XML translator (`compose-raven-xml`, `raven-xml2compose`).

## Checks

- Following Getting started on a clean machine produces a running window.
- Strict build passes; links to Kotlin Multiplatform and Compose docs are live.
