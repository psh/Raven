---
status: open
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: the fork's Pages against upstream's workflow

From [compose-raven documentation](0528-compose-raven-documentation.md).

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
