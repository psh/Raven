---
status: closed
wayfinder: grilling
parent: 0528
blocked_by: [0529, 0530]
assignee: paul
---

# Docs: pick the site generator

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

Which generator builds compose-raven's site, given the findings of
[Docs: a site generator for markdown and Dokka](0529-docs-a-site-generator-for-markdown-and-dokka.md)
and [Docs: Dokka across compose-raven's modules](0530-docs-dokka-across-compose-ravens-modules.md):
where its configuration lives, how the guide and Dokka's output are put together into one site, and
how a writer previews the site locally.

Also settle, from the Dokka findings: whether the extended icons stay in the reference (they make it
314 MB and every page loads an 8.1 MB navigation file) or get a page of their own, and whether the
deploy runs on Linux (no `compose-raven-voyager`) or macOS.

## Resolution

Resolved 2026-12-16 by grilling, with the user.

- **Generator: Zensical**, pinned to an exact version in `compose/requirements.txt`, configured by a
  plain `compose/mkdocs.yml`. Only features Material for MkDocs also has, so MkDocs + Material stays a
  drop-in fallback while Zensical is in beta.
- **Where things live**: `docs_dir` is a guide folder of its own, `compose/docs/guide/`, so
  `issues/`, `adr/` and `research/` can never reach the site and no `exclude_docs` list is needed.
  Which pages go in it is for [Docs: the guide's outline and pages](0534-docs-the-guides-outline-and-pages.md).
- **The API reference**: Dokka's output is copied into the built site's `api/` at build time, never
  checked in. `compose-raven-material-icons-extended` is **left out** of Dokka (it made the reference
  314 MB, with an 8.1 MB navigation file on every page, and its getters have no KDoc); the guide's
  icons page says how names map to `Icons.Filled.X` and links to Google's icon browser. The core icons
  stay in.
- **Building**: one Gradle task, `./gradlew docsSite`, runs Dokka then Zensical into
  `compose/build/site/`. Writers preview with `zensical serve`, or the Gradle task when they need the
  API. CI runs the same task.
- **Links into the API**: relative site paths (`../api/compose-raven-foundation/…`), dead in GitHub's
  file view but right on the site, which is where the guide is read. The build is **strict**: a
  broken link or anchor fails it.
- **The deploy runner: macOS** (`macos-latest`, arm64), the only tested build, with the full
  reference (Voyager included). Linux comes back with the release phase's CI. There is no compose
  CI today (`compose.yml` was dropped "until the release phase"), so this is compose-raven's first job.
- **When it deploys**: pushes to `compose-raven` that touch `compose/**` but not
  `compose/docs/issues/**` or `compose/docs/research/**`, or the workflow file; and manual runs with
  `gh workflow run`.
- **Build tickets filed**: [Docs: the site build](../0535-docs-the-site-build.md), then
  [Docs: deploy to GitHub Pages](../0536-docs-deploy-to-github-pages.md).
