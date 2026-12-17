---
status: closed
---

# Docs: the site build

Build compose-raven's documentation site locally: Zensical for the guide, Dokka for the API reference,
one Gradle task for both. Decided in [Docs: pick the site generator](0532-docs-pick-the-site-generator.md),
on [compose-raven documentation](../maps/0528-compose-raven-documentation.md), from the findings of
[Docs: a site generator for markdown and Dokka](0529-docs-a-site-generator-for-markdown-and-dokka.md)
and [Docs: Dokka across compose-raven's modules](0530-docs-dokka-across-compose-ravens-modules.md)
(the spike's `compose/spikes/dokka/dokka.patch` on `research/docs-dokka-modules` is a starting point).

## Deliverables

- [x] `compose/requirements.txt` pinning Zensical to an exact version, and `compose/mkdocs.yml` with
      `docs_dir: docs/guide`, Material theme settings (light and dark), Kotlin highlighting, Mermaid,
      the `callouts` plugin for GitHub alerts, and strict mode. Nothing Material for MkDocs lacks.
- [x] A placeholder `compose/docs/guide/index.md`, so the site builds before the guide is written,
      with a nav entry to the API reference (`api/index.html`).
- [x] A `raven.dokka` convention plugin in `build-logic`, applied to the 17 public modules except
      `compose-raven-material-icons-extended`; the root aggregates them. Not by init script (Dokka
      can't see the Kotlin plugin across classloaders).
- [x] Hidden: `@InternalComposeRavenApi` declarations (`suppressAnnotatedWith`) and raven-mcp's
      `@CName` C exports (`suppressedFiles`). Left out: `compose-raven-native`, the tools, samples,
      spikes and build-logic.
- [x] External documentation links for AndroidX (developer.android.com's `package-list`) and
      kotlinx (datetime, serialization, coroutines), and source links to GitHub.
- [x] `./gradlew docsSite`: Dokka, then Zensical, into `compose/build/site/` with the reference at
      `api/`. The base URL comes from outside (for `actions/configure-pages` later), with a local
      default.
- [x] A short "Writing the docs" note in `compose/README.md`: installing the requirements,
      `zensical serve`, `./gradlew docsSite`.

## Checks

- `./gradlew docsSite` builds from a clean `compose/build`; a broken guide link fails it.
- The built site has the guide at its root and the reference at `api/`, with no extended icons, no
  internal API and nothing from `docs/issues/`, `adr/` or `research/`.

## As built

Closed 2026-12-16.

- `compose/requirements.txt` pins Zensical 0.1.6; `compose/mkdocs.yml` builds `docs/guide/` into
  `build/site/`, with `site_url: !ENV [SITE_URL, "http://127.0.0.1:8000/"]`. Light and dark follow
  the system, with a toggle.
- `raven.dokka` (build-logic) is applied by 16 modules: the 17 public ones except
  `compose-raven-material-icons-extended`. It hides `@InternalComposeRavenApi` and raven-mcp's
  `Exports.kt`, documents the icons' generated sources, picks up a module's `Module.md` when there is
  one, and links out to AndroidX, kotlinx (coroutines, serialization, datetime) and the sources on
  GitHub (`psh/Raven`, branch `compose-raven`).
- `raven.docs-site`, applied at the root, aggregates every module that applies `raven.dokka` and
  adds `docsGuide` (Zensical, `--strict`; `SITE_URL` is an input) and `docsSite`, which copies Dokka's
  HTML into `build/site/api/`. Zensical comes from `compose/.venv`, `ZENSICAL` or the PATH.
- Measured: a cold `./gradlew docsSite` (libraven included) took 2 min 17 s on this Mac; the site is
  80 MB in 4,817 files, nearly all of it the reference.
- Checked: a broken link and a broken anchor fail the build; `RavenWidget` and the `Rmcp_*` exports
  are absent; AndroidX, kotlinx-datetime and GitHub source links resolve; the guide links to
  `api/index.html`.
- The README has "Writing the docs".
