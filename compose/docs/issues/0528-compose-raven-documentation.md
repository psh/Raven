---
status: open
wayfinder: map
---

# compose-raven documentation

## Destination

A plan for compose-raven's own documentation site on psh/Raven's GitHub Pages: a guide for
developers and a Dokka API reference, deployed from the `compose-raven` branch. Every page and every
step of the pipeline is filed as a build ticket, with nothing left to decide.

## Notes

- **Charted** 2026-12-16, with the user.
- **Readers.** Mainly Compose developers (Android or Compose Multiplatform) who want Raven as the
  renderer. The docs assume Kotlin and Compose, and link out to the Kotlin Multiplatform and Compose
  Multiplatform docs rather than teach them. Raven users coming to Kotlin get one page. Newcomers to
  Compose are sent to the official tutorials.
- **The site.** psh/Raven's Pages holds **only** the compose-raven docs, at the root of the site, not
  Raven's HTML site or its WebAssembly demos. It is deployed from `compose-raven`: the code is public
  on that branch, so its docs follow it there.
- **Releases.** Docs on Pages are exempt from the hold on releases. Artifacts are not: Getting
  started documents `publishToMavenLocal` and `includeBuild` as the real route, with a marked place
  for Maven coordinates.
- **Markdown first**, under `compose/docs/`, readable on GitHub before any generator runs.
- **One version**, "latest", which is whatever is on `compose-raven`.
- **API reference**: Dokka over every public module, from the KDoc already written.
- **Terms**: "Kotlin Multiplatform" and "Compose Multiplatform" are kept apart, as
  [the glossary](../../GLOSSARY.md) defines them.
- **Skills**: grilling and domain-modeling for every grilling ticket; research for research tickets.
- **The first outline** (scope, not shape; each page's shape is decided by its own ticket):
  1. What compose-raven is and why.
  2. The layers: Compose Multiplatform and compose-raven side by side, Kotlin Multiplatform under both.
  3. Getting started, local route.
  4. Core concepts: application host, `Window`, the UI thread, nodes and Raven widgets.
  5. Component catalogue: each composable, its Compose equivalent, and the Raven widget under it.
  6. Differences from Compose, from [spec section 12](../spec.md#12-differences-from-compose).
  7. Testing with `compose-raven-test`.
  8. Samples gallery with screenshots.
  9. Optional modules: map, Lottie, OpenGL, Vulkan, XML, navigation, icons.
  10. Raven MCP for Kotlin apps.
  11. Coming from Raven: a page for C and XML users.

## Decisions so far

- [Docs: the fork's Pages against upstream's workflow](archive/0531-docs-the-forks-pages-against-upstreams-workflow.md):
  a branch rule on the `github-pages` environment allows only `compose-raven`, set before Pages is
  turned on; the docs deploy from their own workflow on `compose-raven`, and upstream's `pages.yml`
  stays untouched.

- [Docs: a site generator for markdown and Dokka](archive/0529-docs-a-site-generator-for-markdown-and-dokka.md):
  Zensical, configured by a plain `mkdocs.yml`, with Dokka's HTML copied under `api/`; MkDocs +
  Material is the fallback. Writerside, Docusaurus and Jekyll are rejected.

- [Docs: Dokka across compose-raven's modules](archive/0530-docs-dokka-across-compose-ravens-modules.md):
  Dokka 2.3.1 builds one reference over 17 public modules, internal API hidden by annotation; 66%
  of public declarations have KDoc, every composable among them; the extended icons bloat it.

- [Docs: pick the site generator](archive/0532-docs-pick-the-site-generator.md): Zensical over
  `compose/docs/guide/`, Dokka without the extended icons under `api/`, one strict `docsSite` task,
  deployed from a macOS runner; build tickets [Docs: the site build](0535-docs-the-site-build.md)
  and [Docs: deploy to GitHub Pages](0536-docs-deploy-to-github-pages.md).

- [Docs: prototype the layers page](archive/0533-docs-prototype-the-layers-page.md): the two-stack
  diagram and its table, then the build files, who draws (side by side) and the trade-offs; both
  diagrams as light and dark PNGs for GitHub; build ticket [Docs: the layers page](0537-docs-the-layers-page.md).

## Not yet specified

- **The component catalogue**: written by hand, or generated from the code (KDoc, a sample per
  composable, a mapping table), and how it stays in step as composables are added.
- **Screenshots and samples in CI**: whether the gallery's pictures are captured by a build (headless
  golden images, a macOS runner) or checked in, and how they stay current.
- **KDoc gaps**: how far the 1,427 gaps (mostly constructor properties without `@property`, and
  overrides) and the 190 unresolved KDoc links must be fixed before the reference counts as done,
  and in what order (map, navigation3, xml and vulkan are below half).
- **Module overview pages**: a `Module.md` for each of the 17 public modules, and the reference's
  landing page.
- **The README's future**: what of `compose/README.md` moves into the guide, and what stays for
  contributors.
- **Versioned docs**, once releases start, and Getting started's Maven coordinates.

## Out of scope

- Raven's own HTML site (`docs/*.html`) and its WebAssembly demos: upstream's, deployed by upstream.
- Upstream proposals of any of this documentation.
