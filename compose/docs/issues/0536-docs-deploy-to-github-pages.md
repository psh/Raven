---
status: open
---

# Docs: deploy to GitHub Pages

Publish compose-raven's documentation site at `https://psh.github.io/Raven/` from the `compose-raven`
branch, leaving upstream's `.github/workflows/pages.yml` unchanged. Built after
[Docs: the site build](archive/0535-docs-the-site-build.md). Decided in
[Docs: pick the site generator](archive/0532-docs-pick-the-site-generator.md) and
[Docs: the fork's Pages against upstream's workflow](archive/0531-docs-the-forks-pages-against-upstreams-workflow.md)
(whose findings, on `research/docs-fork-pages`, hold the commands and a workflow skeleton), on
[compose-raven documentation](maps/0528-compose-raven-documentation.md).

Docs on Pages are exempt from the hold on releases (the map's Notes).

## Deliverables

- [ ] **First**, the `github-pages` environment's deployment branches set to "Selected branches and
      tags" with `compose-raven` as the only rule. Only then is Pages turned on with GitHub Actions as
      its source, and the rule re-checked afterwards. In the other order, the next push of `main`
      publishes Raven's site and demos.
- [ ] Optionally, `pages.yml` disabled on the fork (`gh workflow disable`), to stop a failing deploy
      on every push of `main`.
- [ ] `.github/workflows/compose-docs.yml`, on `compose-raven` only: on pushes touching `compose/**`
      except `compose/docs/issues/**` and `compose/docs/research/**`, or the workflow itself, and on
      `workflow_dispatch`. One build job on `macos-latest` running `./gradlew docsSite` with the base
      URL from `actions/configure-pages`, then `upload-pages-artifact` and `deploy-pages`, with
      `pages: write`, `id-token: write`, `environment: github-pages` and its own concurrency group
      (`compose-docs-pages`, not `github-pages`).

## Checks

- The first push to `compose-raven` deploys the site; it loads at `https://psh.github.io/Raven/`, with
  the reference at `api/`.
- The next push of `main` doesn't touch the site.
- `gh workflow run compose-docs.yml --ref compose-raven` redeploys.
