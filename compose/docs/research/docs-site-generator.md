# Research: a site generator for compose-raven's docs

Answers [0529](../issues/0529-docs-a-site-generator-for-markdown-and-dokka.md), for
[0532](../issues/0532-docs-pick-the-site-generator.md). Researched 2026-12-16.

## Recommendation

**Zensical, driven by a plain `mkdocs.yml` with the Material theme settings; Dokka's HTML copied in
under `api/` as a separate, self-contained site.**

- Zensical is the successor to Material for MkDocs, by the same team, MIT, and reads `mkdocs.yml`
  directly. Material for MkDocs itself is in maintenance mode (critical fixes only, until
  2027-05-05) and MkDocs 1.x is unmaintained, so starting on MkDocs + Material today means a forced
  move within a year. Keeping the config as `mkdocs.yml` (not `zensical.toml`) keeps MkDocs 1.6 +
  Material 9.8 as a fallback if Zensical stumbles.
- It needs the least generator-only syntax of the candidates: relative `.md` links, GitHub alerts
  (`> [!NOTE]`, via the natively supported `callouts` plugin), fenced `mermaid` blocks and standard
  tables all render the same on GitHub and on the site. Tested locally with Zensical 0.1.6 (see
  [the experiment](#local-experiment-zensical-016)).
- It is what the Kotlin libraries closest to compose-raven do: Coil, Circuit, Decompose, SQLDelight,
  OkHttp, Okio, Wire and Accompanist use MkDocs Material with Dokka under `api/`; Clikt has already
  moved the same setup to Zensical.
- Search: one Zensical search for the guide, Dokka's own search inside `api/`. Nobody in the
  surveyed projects merges the two.

Not recommended: **Writerside** (alive as a plugin and Docker builder, but its Markdown is not
GitHub-readable), **Docusaurus** (MDX by default, Node toolchain, no official local search),
**Jekyll** (workable, but GitHub Pages' built-in Jekyll is 3.10 and Jekyll 4 has had no release
since January 2025; weaker theme for docs).

Caveats that hold whatever the generator (for the deploy-workflow ticket):

- compose-raven's build declares **only the host's target** (`raven.native-target.gradle.kts`:
  `macosArm64()` on macOS, `linuxX64()` on Linux), and its modules use cinterop. Kotlin/Native can
  only produce Apple klibs on Linux "without cinterop dependencies"
  ([Kotlin/Native target support](https://kotlinlang.org/docs/native-target-support.html)). So
  Dokka on an `ubuntu-latest` runner documents the `linuxX64` source sets only; documenting
  `macosArm64` needs a macOS runner. For a common API that is likely fine, but it should be decided.
- Dokka is not yet applied anywhere in `compose/` (no `dokka` in any build script), and running it
  will need the cinterop klibs, so Dokka's run time, not the site generator's, dominates the job.
- Links from guide pages into `api/` point at generated files that are not in the repo, so they are
  dead on GitHub's file view whatever the generator. Options: accept that, or link API pages by
  absolute site URL.
- `compose/docs/` also holds `issues/`, `adr/`, `research/` and working notes; these must be kept off
  the site (`exclude_docs`, which Zensical 0.1.6 honours in the experiment below) or the guide moved
  into a subdirectory.

## Comparison

| | Zensical (Material successor) | MkDocs 1.6 + Material 9.8 | Writerside | Docusaurus 3.10 | Jekyll (+ Just the Docs) |
|---|---|---|---|---|---|
| Status, Dec 2026 | Active; 0.1.0 "dependable release line" 2026-11-05, 0.1.6 on 2026-12-08; PyPI says Beta | Material: maintenance only to 2027-05-05. MkDocs 1.x: last release 1.6.1 (2024-08), repo closed to outside contributions; MkDocs 2.0 incompatible with Material | Standalone IDE retired 2025-03; free IDE plugin and Docker builder still updated (builder 2026.11.0531) | Active (3.10.2, 2026-07) | Jekyll 4.4.1 (2025-01), no release since; Pages' built-in build pins Jekyll 3.10.0 |
| Licence | MIT | MIT (both) | Free to use, proprietary | MIT | MIT |
| Toolchain in Actions | `pip install zensical`, `zensical build` (Python 3.11+); build of a small site in well under a second | `pip install mkdocs-material` | `JetBrains/writerside-github-action` (Docker) + checker action | Node, `npm ci`, `npm run build` | Ruby + Bundler, or Pages' built-in build |
| Markdown readable on GitHub | Yes: relative `.md` links, GitHub alerts (callouts), mermaid fences | Yes, but admonitions are `!!! note` unless a callouts plugin is added | No: `{style="note"}`, `<tabs>`, links and images by bare file name resolved across the tree, TOC in `.tree` XML | Mostly; `.md` parsed as MDX unless `markdown.format: "detect"`; admonitions `:::note` | Yes with `jekyll-relative-links` (on by default on Pages); Just the Docs wants front matter for nav order |
| Dokka under `/api/` | Copy into `docs/api/`; copied verbatim, nav entry `api/index.html` | Same (Coil, Circuit, OkHttp do this) | Not designed for it; copy into output after build | Put in `static/api/`; links need care (only Markdown links are rewritten) | Copy into `_site/api/` after build |
| Search | Built-in client-side engine, offline-capable; does not index the copied `api/` | Built-in lunr search | Built-in; Algolia optional | Official: Algolia DocSearch only; local search via community plugins | Just the Docs: built-in lunr |
| Kotlin highlighting | Pygments (tested) | Pygments | Yes (JetBrains) | Prism, Kotlin in the default bundle | Rouge, has Kotlin |
| Dark mode | Palette toggle with `prefers-color-scheme` | Same | Yes | Yes, default | Just the Docs: one `color_scheme`, no built-in toggle |
| Mermaid | Native; one `superfences` custom fence | Same | Yes, ` ```mermaid ` | `@docusaurus/theme-mermaid` + `markdown.mermaid: true` | Just the Docs: opt-in `mermaid:` config |
| Used by Kotlin projects | Clikt | Coil, Circuit, Decompose, SQLDelight, OkHttp, Okio, Wire, Accompanist, Landscapist | Kotlin docs, KMP/Compose Multiplatform docs, kotlinx.coroutines guide, Ktor | Koin, Kotest, Arrow | none found among those surveyed |

Close rivals looked at briefly: **VitePress** (renders GitHub alerts, Shiki highlighting, but
Mermaid is not in its Markdown guide and 2.0 is still alpha) and **Starlight** (Astro; uses its own
`:::` aside syntax and URL-path links in its authoring guide). Neither beats Zensical on GitHub
readability, and no surveyed Kotlin library uses them.

## Evidence

### Material for MkDocs, MkDocs and Zensical

- Material for MkDocs: "Feature development has ended." Critical bugs and security fixes "through
  May 5, 2027"; Zensical 0.1 begins "a dependable release line" on 2026-11-05; Zensical is "fully
  Open Source, licensed under MIT"; it "can natively read mkdocs.yml"; "a subset of plugins is
  supported". —
  [Material blog, Zensical](https://squidfunk.github.io/mkdocs-material/blog/2025/11/05/zensical/)
- MkDocs 2.0 "is incompatible with Material for MkDocs", has no plugin system, new TOML config, "no
  migration path"; MkDocs 1.x "no releases in the past 18 months"; since 2026-10-02 the repository
  is closed to outside contributions. —
  [Material blog, MkDocs 2.0](https://squidfunk.github.io/mkdocs-material/blog/2026/02/18/mkdocs-2.0)
- PyPI release dates (queried 2026-12-16): `zensical` 0.1.0 on 2026-11-05 through 0.1.6 on
  2026-12-08, MIT, Python >=3.11, "Development Status :: 4 - Beta"; `mkdocs-material` 9.8.2 on
  2026-11-19; `mkdocs` 1.6.1 on 2024-08-30, then only 2.0 dev releases. —
  [pypi.org/project/zensical](https://pypi.org/project/zensical/),
  [mkdocs-material](https://pypi.org/project/mkdocs-material/), [mkdocs](https://pypi.org/project/mkdocs/)
- Zensical's Pages workflow: `actions/configure-pages`, `checkout`, `setup-python`,
  `pip install zensical`, `zensical build --clean`, upload `site`, `deploy-pages`. —
  [Zensical, publish your site](https://zensical.org/docs/publish-your-site/)
- Plugin compatibility: `search` on by default with a new engine (not lunr); `callouts`,
  `offline`, `awesome-nav`, `redirects`, `tags`, `macros` supported with caveats; `gen-files`
  unsupported; unlisted plugins are ignored. `hooks` is not supported. —
  [Zensical, MkDocs plugins](https://zensical.org/compatibility/plugins/),
  [configuration](https://zensical.org/compatibility/configuration/)
- Search is client-side, "a completely new search engine that we've written from scratch", works
  offline. — [Zensical, search](https://zensical.org/docs/setup/search/)
- Mermaid: "Zensical will automatically initialize the JavaScript runtime when a page includes a
  `mermaid` code block", given the `pymdownx.superfences` custom fence. —
  [Zensical, diagrams](https://zensical.org/docs/authoring/diagrams/)
- Dark mode: palette entries with `media = "(prefers-color-scheme: …)"`. —
  [Zensical, colors](https://zensical.org/docs/setup/colors/)
- MkDocs link model (which Zensical keeps): link to "the relative path to the Markdown document",
  e.g. `../about/license.md`; non-Markdown files in the docs directory are copied "unaltered". —
  [MkDocs, writing your docs](https://www.mkdocs.org/user-guide/writing-your-docs/)

### Local experiment (Zensical 0.1.6)

A throwaway project shaped like `compose/docs/` (a `mkdocs.yml` with `theme: name: material`,
`docs_dir: docs`, `exclude_docs: issues/`, a nav entry `API: api/index.html`, a fake Dokka tree in
`docs/api/`), built with `zensical build --clean`:

- Relative links `guide/getting-started.md`, `../spec.md` became `guide/getting-started/`,
  `../../spec/`; links to `../api/sub/window.html` kept as `../../api/sub/window.html`.
- `docs/api/` was copied verbatim into `site/api/`; `search.json` held only the Markdown pages, so
  Dokka keeps its own search.
- `exclude_docs: issues/` kept `issues/` off the site, and a link into it was reported as "page
  does not exist", as was a link to a missing page and a missing anchor: link checking works.
- `> [!NOTE]` stayed a plain blockquote until `plugins: [search, callouts]` was added; then it
  rendered as an admonition, with no extra package installed.
- ` ```kotlin ` was highlighted by Pygments; ` ```mermaid ` produced a `mermaid` block.
- The build took 0.05 s; nothing beyond `pip install zensical` was installed (no
  `mkdocs-material`, no callouts package).

### Writerside

- Standalone IDE closed; "the Writerside plugin for JetBrains IDEs will remain available for free";
  "will continue receiving some updates, bug fixes, and support for the foreseeable future". —
  [JetBrains Platform, Sunsetting Writerside IDE](https://platform.jetbrains.com/t/sunsetting-writerside-ide/874)
- Release 2026.02.8644 supports IDEs up to 2025.3; Docker builder `jetbrains/writerside-builder`. —
  [Writerside 2026.02.8644 release notes](https://www.jetbrains.com/help/writerside/8644.html.md)
- The GitHub Pages guide names builder 2026.11.0531 as current, and needs `writerside.cfg`, a
  `.tree` file and an instance id, built by `JetBrains/writerside-github-action@v4`, checked by
  `JetBrains/writerside-checker-action@v1`. —
  [Writerside, deploy to GitHub Pages](https://www.jetbrains.com/help/writerside/deploy-docs-to-github-pages.html)
- Writerside "supports injecting semantic markup elements directly into Markdown" (`<tabs>`,
  `<code-block>`), and links point at the topic's HTML name. —
  [Writerside, markup reference](https://www.jetbrains.com/help/writerside/markup-reference.html).
  In practice (kotlinx.coroutines' `docs/topics/coroutines-basics.md`) links use bare file names such
  as `extensions.md` resolved across the whole Kotlin docs tree, images by bare file name, and
  `{style="note"}` / `{width="700"}` attributes: none of these work on GitHub. —
  [kotlinx.coroutines docs/topics](https://github.com/Kotlin/kotlinx.coroutines/tree/master/docs/topics)
- Mermaid: "insert a code block and set the language to `mermaid`". —
  [Writerside, Mermaid diagrams](https://www.jetbrains.com/help/writerside/mermaid-diagrams.html)

### Docusaurus

- "Since all doc files are parsed using MDX, anything that looks like HTML is actually JSX";
  CommonMark is opt-in ("experimental") via `.md` + `markdown.format: "detect"`; unescaped `{` and
  `<` break MDX. — [Docusaurus, MDX and React](https://docusaurus.io/docs/markdown-features/react)
- Relative `.md` file links are resolved and rewritten. —
  [Docusaurus, links](https://docusaurus.io/docs/markdown-features/links)
- Missing static files referenced by hard-coded paths "will not be detected at compilation time". —
  [Docusaurus, static assets](https://docusaurus.io/docs/static-assets)
- Only Algolia DocSearch is official; local search is community plugins. —
  [Docusaurus, search](https://docusaurus.io/docs/search)
- Mermaid needs `@docusaurus/theme-mermaid` and `markdown.mermaid: true`. —
  [Docusaurus, diagrams](https://docusaurus.io/docs/markdown-features/diagrams)
- Kotlin is in prism-react-renderer's default bundle. —
  [prism-react-renderer languagesToBundle](https://github.com/FormidableLabs/prism-react-renderer/blob/master/packages/generate-prism-languages/index.ts)
- Latest release v3.10.2, 2026-07-10. — [Docusaurus releases](https://github.com/facebook/docusaurus/releases)

### Jekyll

- Pages' default plugins "cannot be disabled" and include `jekyll-relative-links`; unsupported
  plugins need a local or custom build. —
  [GitHub Docs, about GitHub Pages and Jekyll](https://docs.github.com/en/pages/setting-up-a-github-pages-site-with-jekyll/about-github-pages-and-jekyll)
- `github-pages` gem v233 (2026-11-03) pins `jekyll` 3.10.0, `kramdown` 2.4.0, `rouge` 3.30.0,
  `jekyll-relative-links` 0.6.1. —
  [pages-gem dependencies.rb](https://github.com/github/pages-gem/blob/master/lib/github-pages/dependencies.rb)
- Jekyll's latest release is v4.4.1 (2025-01-29). — [Jekyll releases](https://github.com/jekyll/jekyll/releases)
- Just the Docs: built-in search; Mermaid opt-in ("consuming the theme as a gem leaves mermaid
  disabled"); `color_scheme` is "dark", "light" or custom, one per site. —
  [just-the-docs `_config.yml`](https://github.com/just-the-docs/just-the-docs/blob/main/_config.yml)

### Dokka

- Dokka Gradle plugin v2: `dokkaGenerate`; output in `build/dokka/html`, configurable with
  `dokkaPublications.html { outputDirectory }`; multi-project aggregation by
  `dependencies { dokka(project(":x")) }` in the aggregating project; supports build and
  configuration cache. — [Kotlin docs, Dokka Gradle](https://kotlinlang.org/docs/dokka-gradle.html)
- HTML output is static, must be served by a web server, and has its own header search;
  `customStyleSheets`, `customAssets`, `footerMessage` and FreeMarker `templatesDir` customise it. —
  [Kotlin docs, Dokka HTML](https://kotlinlang.org/docs/dokka-html.html)
- Latest Dokka v2.3.1, 2026-12-08. — [Dokka releases](https://github.com/Kotlin/dokka/releases)
- Sub-path hosting works in practice: `https://ajalt.github.io/clikt/api/`,
  `https://coil-kt.github.io/coil/api/`, `https://slackhq.github.io/circuit/api/0.x/` all serve
  Dokka (HTTP 200, checked 2026-12-16), Clikt's with Dokka's dark mode.
- Apple klibs on Linux only "without cinterop dependencies"; otherwise a macOS host. —
  [Kotlin/Native target support](https://kotlinlang.org/docs/native-target-support.html)

### How Kotlin projects do it

Generator identified from each project's repo (config files) and, where noted, the live site's
`<meta name="generator">`, both checked 2026-12-16.

| Project | Generator | Dokka placement |
|---|---|---|
| [Clikt](https://github.com/ajalt/clikt) | Zensical (`zensical.toml`; site says `zensical-0.1.2`) | Dokka `outputDirectory` = `docs/api`, aggregated with `dokka(project(...))`; [workflow](https://github.com/ajalt/clikt/blob/master/.github/workflows/docs.yml) runs `./gradlew dokkaGenerate`, `pip install zensical`, `zensical build --clean`, deploys `site` with `deploy-pages` |
| [Coil](https://github.com/coil-kt/coil) | MkDocs Material 9.8.2 | `assemble_docs.sh`: `rm -rf docs/api`, `./gradlew dokkaGenerate` |
| [Circuit](https://github.com/slackhq/circuit) | MkDocs 1.6.1 + Material 9.7.6 | nav entry `'API': api/0.x/index.html` |
| [Decompose](https://github.com/arkivanov/Decompose), [SQLDelight](https://github.com/sqldelight/sqldelight), [OkHttp](https://github.com/square/okhttp), [Okio](https://github.com/square/okio), [Wire](https://github.com/square/wire), [Accompanist](https://github.com/google/accompanist), [Landscapist](https://github.com/skydoves/landscapist) | MkDocs Material (`mkdocs.yml`) | under the MkDocs site |
| [Koin](https://insert-koin.io) | Docusaurus 3.8.0 (site meta); Markdown in `koin/docs/` | separate |
| [Kotest](https://kotest.io) | Docusaurus 3.9.2 (`documentation/docusaurus.config.js`) | separate |
| [Arrow](https://github.com/arrow-kt/arrow-website) | Docusaurus (`docusaurus.config.js`) | separate |
| [Ktor](https://github.com/ktorio/ktor-documentation) | Writerside (`ktor.tree`, `cfg/`, `topics/`) | api.ktor.io, separate |
| [Kotlin Multiplatform / Compose Multiplatform docs](https://github.com/JetBrains/kotlin-multiplatform-dev-docs) | Writerside (`writerside.cfg`, `mpd.tree`) | kotlinlang.org/api, separate |
| [kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines) | Writerside topics (`docs/writerside.cfg`, `docs/kc.tree`) published on kotlinlang.org | kotlinlang.org/api, separate |

The pattern: single libraries with a GitHub Pages site (the Square/Cash/Slack/Coil family) use
MkDocs Material with Dokka in `docs/api/`; JetBrains' own docs use Writerside because they feed
kotlinlang.org and ktor.io, which are built by JetBrains' own pipeline; projects with a marketing
site (Koin, Kotest, Arrow) use Docusaurus.
