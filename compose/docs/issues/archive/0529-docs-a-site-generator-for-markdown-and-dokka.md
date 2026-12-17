---
status: closed
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: a site generator for markdown and Dokka

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

Which static site generator suits compose-raven's docs, comparing MkDocs Material, Writerside,
Jekyll and Docusaurus (and any close rival the research turns up), on:

- **Markdown that stays readable on GitHub**: plain files under `compose/docs/`, relative links that
  work both on GitHub and on the site, little or no generator-only syntax.
- **Hosting Dokka beside the guide**: Dokka's HTML under a sub-path (e.g. `/api/`), links from guide
  pages into it, and one search or two.
- **Building in GitHub Actions** for GitHub Pages: setup, run time, licence, and whether it is still
  maintained (Writerside's status in particular).
- **Search, navigation, code highlighting for Kotlin, dark mode, diagrams** (Mermaid).
- **How Kotlin projects do it**: what kotlinx, Ktor, Koin, Arrow, Compose Multiplatform libraries and
  similar use, and why.

The answer feeds [Docs: pick the site generator](0532-docs-pick-the-site-generator.md).

## Resolution

Resolved 2026-12-16 by research, with a local test build on Zensical 0.1.6. The findings, a
comparison table and sources are on the branch `research/docs-site-generator`
(`compose/docs/research/docs-site-generator.md`).

- **Recommendation: Zensical** (MIT), from the Material for MkDocs team, configured by a plain
  `mkdocs.yml` with Material's theme settings. Dokka 2 writes into `api/` under the docs, and the
  nav links to `api/index.html`. Clikt deploys exactly this way to GitHub Pages
  (`pip install zensical`, `zensical build --clean`, `deploy-pages`).
- **Not plain MkDocs + Material**: Material for MkDocs has ended feature work and gets critical fixes
  only until 2027-05-05; MkDocs 1.x hasn't released since 2024-08, and MkDocs 2.0 doesn't work with
  Material.
- **Zensical's status**: its dependable release line began at 0.1.0 (2026-11-05); 0.1.6 is from
  2026-12-08, and PyPI still marks it Beta. Keeping `mkdocs.yml` rather than `zensical.toml` leaves
  MkDocs + Material as a fallback.
- **Markdown stays readable on GitHub** (tested): relative `.md` links become site URLs, GitHub
  alerts (`> [!NOTE]`) render with the `callouts` plugin, Kotlin is highlighted, Mermaid fences work,
  and broken links and anchors are reported.
- **Dokka beside the guide** (tested): `api/` is copied verbatim and kept out of the guide's search,
  so there are two searches, the guide's and Dokka's own. No surveyed project merges them.
- **Rejected**: Writerside (its markdown doesn't work on GitHub: attributes, `<tabs>`, bare-name
  links, a `.tree` table of contents); Docusaurus (parses `.md` as MDX unless opted out, Node, only
  Algolia search is official); Jekyll (Pages pins 3.10.0, Jekyll 4 stalled since 2025-01, no
  dark-mode toggle in Just the Docs). VitePress and Starlight offer nothing better.
- **Kotlin practice**: Coil, Circuit, Decompose, SQLDelight, OkHttp, Okio, Wire, Accompanist and
  Landscapist use MkDocs Material with Dokka under the site; Clikt has moved to Zensical. Koin, Kotest
  and Arrow use Docusaurus. Ktor, kotlinx.coroutines and JetBrains' KMP docs use Writerside, for
  JetBrains' own pipelines.
- **Caveat, CI**: the build declares only the host's target, and the modules use cinterop, so Dokka on
  an Ubuntu runner covers only `linuxX64`; `macosArm64` needs a macOS runner. Dokka's run time, not
  the generator's (0.05 s), dominates the job.
- **Caveat, links**: guide links into `api/` point at generated files, so they are dead in GitHub's
  file view with any generator. Accept that, or use absolute site URLs.
- **Caveat, scope**: `compose/docs/` also holds `issues/`, `adr/`, `research/` and working notes. Keep
  them off the site with `exclude_docs`, or put the guide in its own subdirectory.
