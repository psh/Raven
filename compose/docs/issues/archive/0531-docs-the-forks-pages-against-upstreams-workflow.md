---
status: closed
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: the fork's Pages against upstream's workflow

From [compose-raven documentation](../maps/0528-compose-raven-documentation.md).

## Question

How psh/Raven's GitHub Pages can be deployed from `compose-raven` and hold only the compose-raven
docs, while upstream's `.github/workflows/pages.yml` (which deploys Raven's HTML site and demos on
every push to `main`) stays in the repository unchanged, as merging upstream needs.

Found at charting (2026-12-16): psh/Raven is public, its default branch is `main`, Actions are
enabled, Pages is not yet turned on, and a `github-pages` environment already exists. Once Pages
uses GitHub Actions as its source, a push of the fork's `main` would deploy Raven's site over the
compose docs.

Find out, from GitHub's documentation:

- **The options**: the `github-pages` environment's deployment branch rules (allowing only
  `compose-raven`), disabling one workflow on the fork (`gh workflow disable`, and whether it stays
  disabled across upstream merges), a condition on the repository's owner, or a branch source rather
  than Actions.
- **Workflows on a non-default branch**: whether a workflow file that exists only on `compose-raven`
  runs on pushes there, and whether `workflow_dispatch` works for it.
- **Concurrency**: what happens when both workflows deploy to the one environment.
- **The URL**: what the site's address is (`psh.github.io/Raven/`), and how a site in a sub-path
  affects the generator's base URL.

Recommend the option that needs no change to upstream's files.

## Resolution

Resolved 2026-12-16 by research, from GitHub's documentation and read-only `gh api` calls on
psh/Raven. Findings, the exact commands and a workflow skeleton are on the branch
`research/docs-fork-pages` (`compose/docs/research/docs-fork-pages.md`).

- **Recommendation**: restrict the `github-pages` environment to the branch `compose-raven`
  ("Selected branches and tags"), turn Pages on with GitHub Actions as its source, and deploy from a
  new workflow that exists only on `compose-raven`. Upstream's `pages.yml` stays unchanged.
- **Why it holds**: the branch rule is checked against the run's ref, so `pages.yml` on `main` can
  never deploy. The rule is a repository setting, so upstream merges can't undo it.
- **Order matters**: today nothing deploys only because Pages is off. All 5 `pages.yml` runs on the
  fork's `main` failed at deploy, and the first created the `github-pages` environment with no branch
  rule. Set the rule **before** turning Pages on, then re-check it afterwards.
- **Disabling `pages.yml`** on the fork is optional and only cuts noise (an Emscripten build and a
  failed deploy on every push of `main`). The fork shows a disabled workflow stays disabled across
  upstream changes (`build.yml`, disabled 2026-11-11), but a renamed file would come back active.
- **Rejected**: a repository-owner condition in `pages.yml` (it edits upstream's file), and
  publishing from a branch (both roots hold upstream content, and a push with `GITHUB_TOKEN` doesn't
  start a Pages build).
- **A workflow only on `compose-raven`** runs on pushes there (`compose.yml` already does, 8 runs).
  `workflow_dispatch` has no "Run workflow" button without the file on `main`, but
  `gh workflow run compose-docs.yml --ref compose-raven` works after a first run from a push.
- **Concurrency**: groups are shared across workflows, and `pages.yml` uses `github-pages`, so the
  docs workflow uses its own (e.g. `compose-docs-pages`). Each deploy replaces the whole site.
- **URL**: `https://psh.github.io/Raven/`, base path `/Raven`. The generator takes the base path from
  `actions/configure-pages`' outputs, not hard-coded. Dokka's relative links work in a sub-folder.
- **For the deploy build ticket, in order**: (1) the environment's branch policy and its
  `compose-raven` rule; (2) Pages on with `build_type=workflow`, then re-check the rule; (3) optionally
  disable `pages.yml`; (4) add `.github/workflows/compose-docs.yml` on `compose-raven`. Check: the
  first push deploys the docs, and the next push of `main` doesn't touch the site.
