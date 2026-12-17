---
status: open
---

# Docs: the site build

Build compose-raven's documentation site locally: Zensical for the guide, Dokka for the API reference,
one Gradle task for both. Decided in [Docs: pick the site generator](archive/0532-docs-pick-the-site-generator.md),
on [compose-raven documentation](maps/0528-compose-raven-documentation.md), from the findings of
[Docs: a site generator for markdown and Dokka](archive/0529-docs-a-site-generator-for-markdown-and-dokka.md)
and [Docs: Dokka across compose-raven's modules](archive/0530-docs-dokka-across-compose-ravens-modules.md)
(the spike's `compose/spikes/dokka/dokka.patch` on `research/docs-dokka-modules` is a starting point).

## Deliverables

- [ ] `compose/requirements.txt` pinning Zensical to an exact version, and `compose/mkdocs.yml` with
      `docs_dir: docs/guide`, Material theme settings (light and dark), Kotlin highlighting, Mermaid,
      the `callouts` plugin for GitHub alerts, and strict mode. Nothing Material for MkDocs lacks.
- [ ] A placeholder `compose/docs/guide/index.md`, so the site builds before the guide is written,
      with a nav entry to the API reference (`api/index.html`).
- [ ] A `raven.dokka` convention plugin in `build-logic`, applied to the 17 public modules except
      `compose-raven-material-icons-extended`; the root aggregates them. Not by init script (Dokka
      can't see the Kotlin plugin across classloaders).
- [ ] Hidden: `@InternalComposeRavenApi` declarations (`suppressAnnotatedWith`) and raven-mcp's
      `@CName` C exports (`suppressedFiles`). Left out: `compose-raven-native`, the tools, samples,
      spikes and build-logic.
- [ ] External documentation links for AndroidX (developer.android.com's `package-list`) and
      kotlinx (datetime, serialization, coroutines), and source links to GitHub.
- [ ] `./gradlew docsSite`: Dokka, then Zensical, into `compose/build/site/` with the reference at
      `api/`. The base URL comes from outside (for `actions/configure-pages` later), with a local
      default.
- [ ] A short "Writing the docs" note in `compose/README.md`: installing the requirements,
      `zensical serve`, `./gradlew docsSite`.

## Checks

- `./gradlew docsSite` builds from a clean `compose/build`; a broken guide link fails it.
- The built site has the guide at its root and the reference at `api/`, with no extended icons, no
  internal API and nothing from `docs/issues/`, `adr/` or `research/`.
