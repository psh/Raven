---
status: open
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: a site generator for markdown and Dokka

From [compose-raven documentation](0528-compose-raven-documentation.md).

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
