# The fork's Pages against upstream's workflow

Research for [0531](../issues/0531-docs-the-forks-pages-against-upstreams-workflow.md), part of
[compose-raven documentation](../issues/0528-compose-raven-documentation.md). Researched 2026-12-16
from docs.github.com, the first-party actions' `action.yml` files, and read-only `gh api` calls
against psh/Raven. Nothing on the repository was changed.

## Recommendation

**Restrict the `github-pages` environment to the `compose-raven` branch, and deploy the docs from a
new workflow file that exists only on `compose-raven`.** Set Pages' source to **GitHub Actions**.
Upstream's `.github/workflows/pages.yml` stays exactly as it is, on `main` and on `compose-raven`.

- The environment's **Selected branches and tags** rule is matched against the run's `GITHUB_REF`.
  A run of `pages.yml` on `main` (`refs/heads/main`) cannot deploy to `github-pages`, whatever its
  YAML says. The rule lives in the repository's settings, not in any file, so upstream merges cannot
  undo it.
- **Also disable `pages.yml` on the fork** (`gh workflow disable pages.yml`). This is optional and
  only cuts noise. The environment rule is the guarantee: it holds even if the workflow is turned
  back on or upstream renames the file. Disabling saves an Emscripten build on every push of `main`
  and the red failed `deploy` job that each such push would otherwise leave. On this fork the
  disabled state has already survived upstream merges: `Build` (`build.yml`) was disabled on
  2026-11-11, upstream has changed `build.yml` several times since, and it has not run once.
- The site's address will be **`https://psh.github.io/Raven/`**: a project site under the base path
  `/Raven`. The generator must use that base path, or only relative links.

Rejected: a condition on the repository owner (it needs an edit to `pages.yml`), and publishing from
a branch (it needs built output committed to a branch, and a commit pushed with `GITHUB_TOKEN` does
not start a Pages build).

## Steps for the build ticket

The order matters. Lock the environment before turning Pages on, so that no push of `main` can
deploy Raven's site in between.

1. **Restrict the environment** (it exists already, created on 2026-11-11 by `pages.yml`'s first
   failed deploy, with `deployment_branch_policy: null`, which means any branch can deploy):

   ```sh
   gh api -X PUT repos/psh/Raven/environments/github-pages \
     -F 'deployment_branch_policy[protected_branches]=false' \
     -F 'deployment_branch_policy[custom_branch_policies]=true'
   gh api -X POST repos/psh/Raven/environments/github-pages/deployment-branch-policies \
     -f name=compose-raven -f type=branch
   ```

   In the UI: Settings, Environments, `github-pages`, Deployment branches and tags, **Selected
   branches and tags**, Add rule, Ref type **Branch**, pattern `compose-raven`. Optionally also set
   `can_admins_bypass` to false. It is `true` today, though bypass only applies to jobs waiting in
   "Pending", so it is not needed for the branch rule to work.
2. **Turn Pages on with GitHub Actions as its source**:
   `gh api -X POST repos/psh/Raven/pages -f build_type=workflow`. In the UI: Settings, Pages, Build and
   deployment, Source, **GitHub Actions**. Then read
   `gh api repos/psh/Raven/environments/github-pages/deployment-branch-policies` again. The docs do not
   say whether turning Pages on touches an environment that already exists. If it does, put back
   `compose-raven` as the only rule.
3. **Optionally disable upstream's workflow on the fork**: `gh workflow disable pages.yml -R psh/Raven`.
4. **Add `.github/workflows/compose-docs.yml` on `compose-raven` only**. It must never be merged to
   `main`, and upstream never sees it. Skeleton (the build steps belong to the generator and pipeline
   tickets):

   ```yaml
   name: compose docs

   on:
     push:
       branches: [compose-raven]
       paths: ['compose/**', '.github/workflows/compose-docs.yml']
     workflow_dispatch:

   permissions:
     contents: read

   concurrency:
     group: compose-docs-pages   # not "github-pages": that is pages.yml's group
     cancel-in-progress: false

   jobs:
     build:
       runs-on: ubuntu-latest
       steps:
         - uses: actions/checkout@v6
         - id: pages
           uses: actions/configure-pages@v5   # outputs base_url / base_path ("/Raven")
         # ... build the guide and Dokka into ./site, with base path ${{ steps.pages.outputs.base_path }}
         - uses: actions/upload-pages-artifact@v4
           with:
             path: site

     deploy:
       needs: build
       runs-on: ubuntu-latest
       permissions:
         pages: write
         id-token: write
       environment:
         name: github-pages
         url: ${{ steps.deployment.outputs.page_url }}
       steps:
         - id: deployment
           uses: actions/deploy-pages@v4
   ```

5. **First run**: push the file to `compose-raven`. A push runs a workflow that is not on the default
   branch, so this starts it. After that one run, `gh workflow run compose-docs.yml --ref compose-raven`
   works too. The "Run workflow" button in the UI will never appear, because the file is not on
   `main`.
6. **Check**: the run's `deploy` job succeeds; `https://psh.github.io/Raven/` serves the docs; the
   next push of `main` either does not run `pages.yml` (if disabled) or fails at its `deploy` job
   without touching the site.

## The findings, question by question

### What the environment's branch rule does

- An environment's "Deployment branches and tags" setting has three options: no restriction,
  protected branches only, or **selected branches and tags**, where "only branches and tags that match
  your specified name patterns can deploy to the environment". "The deployment branch or tag rule is
  matched against the `GITHUB_REF` of the workflow run."
  ([Deployments and environments](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments#deployment-branches-and-tags))
- Deployment protection rules "require specific conditions to pass before a job referencing the
  environment can proceed", and can "restrict the environment to certain branches". (same page)
- Deployment branches are "available for all public repositories". psh/Raven is public.
  (same page)
- GitHub's Pages docs recommend exactly this kind of rule: "We recommend that you add a deployment
  protection rule so that only the default branch can deploy to this environment." Here the allowed
  branch is `compose-raven` rather than the default branch.
  ([Configuring a publishing source](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site#creating-a-custom-github-actions-workflow-to-publish-your-site))
- The REST shape: `deployment_branch_policy: {protected_branches: false, custom_branch_policies: true}`
  on the environment, then one branch policy `{name: "compose-raven", type: "branch"}`.
  ([Environments REST](https://docs.github.com/en/rest/deployments/environments#create-or-update-an-environment),
  [Branch policies REST](https://docs.github.com/en/rest/deployments/branch-policies#create-a-deployment-branch-policy))
- The docs do not say in words what a refused job shows, only that it cannot deploy. The build
  ticket's check (step 6) confirms it on the first push of `main`.
- Admin bypass "force[s] all pending jobs referencing the environment to proceed", and "you can only
  bypass deployment protection rules during workflow execution when a job referencing the
  environment is in a 'Pending' state".
  ([Reviewing deployments](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/review-deployments#bypassing-deployment-protection-rules))

**Weighed**: no file changes, survives every merge, and blocks any workflow, present or future, that
deploys to `github-pages` from another branch. Its one cost is that `pages.yml` still builds on each
push of `main` and fails at deploy, which is what step 3 removes. **Chosen.**

### Disabling one workflow on the fork

- "Disabling a workflow allows you to stop a workflow from being triggered without having to delete
  the file from the repo." `gh workflow disable WORKFLOW` takes a name, ID or file name.
  ([Disabling and enabling a workflow](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/disable-and-enable-workflows))
- The docs say nothing on whether the disabled state survives later changes to the file. The
  read-only API shows that on this fork it does. `GET /repos/psh/Raven/actions/workflows` lists
  `Build` (`.github/workflows/build.yml`) as `disabled_manually`, with its state last changed on
  2026-11-11. `git log origin/main -- .github/workflows/build.yml` shows upstream commits to that file
  on 2026-11-24, -25, -26 and -29, merged into psh/Raven's `main` and pushed since then. No `Build` run
  appears in the run history. A workflow is tracked by its file path, so a rename upstream would show
  up as a new, active workflow.
- Disabling also stops `pages.yml`'s `pull_request` builds on the fork, which nothing here needs.

**Weighed**: no file changes and it lasts, but it is a single switch that anyone can turn back on,
and it does nothing about a renamed or new workflow. Good as a second layer, not enough alone.

### A condition on the repository owner

- `pages.yml`'s `deploy` job already has
  `if: github.event_name != 'pull_request' && github.ref == 'refs/heads/main'`. Stopping it on the fork
  would mean adding something like `&& github.repository_owner == 'oscar-soirey'`.

**Weighed**: it works, but it changes upstream's file. The fork then carries a conflict-prone diff
on every merge, or upstream has to accept a fork-specific change. The map rules out upstream
proposals. **Rejected.**

### Publishing from a branch instead of Actions

- "The source branch can be any branch in your repository, and the source folder can either be the
  root of the repository (`/`) on the source branch or a `/docs` folder."
  ([Configuring a publishing source](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site#about-publishing-sources))
- `compose-raven`'s root is the whole Raven repository, and its `/docs` folder is upstream's HTML
  site. So the built docs would need a branch of their own (for example `compose-docs-site`), with
  Dokka and generator output committed into it by a workflow.
- "Commits pushed by a GitHub Actions workflow that uses the `GITHUB_TOKEN` do not trigger a GitHub
  Pages build." (same page) That push would need a personal access token or a deploy key stored as a
  secret.
- Even then, "your GitHub Pages site will always be deployed with a GitHub Actions workflow run"
  (same page). The `github-pages` environment would still need its branch rule to keep `pages.yml`'s
  `actions/deploy-pages` out. When Pages creates the environment through a branch build, "the source
  branch will be added as a protection rule"
  ([Managing environments](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments)),
  but this environment already exists.

**Weighed**: a generated-output branch, a long-lived secret, and still the environment rule. More
moving parts, nothing gained. **Rejected.**

### A workflow that exists only on `compose-raven`

- `push` "runs your workflow when you push a commit or tag ... This includes workflows that are not
  merged into the default branch."
  ([Events that trigger workflows, push](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#push))
  This fork shows it too: `compose.yml` existed only on `compose-raven` (it is not on `main`) and ran
  8 times, all on `push` to `compose-raven`.
- `workflow_dispatch`: "This event will only trigger a workflow run if the workflow file exists on
  the default branch." But also: "On the GitHub UI, the 'Run workflow' button will be present if the
  workflow file exists on the default branch. Once a workflow has run at least once, you can dispatch
  it against any branch or tag via the GitHub API or GitHub CLI."
  ([Events that trigger workflows, workflow_dispatch](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#workflow_dispatch))
  The CLI form is `gh workflow run WORKFLOW --ref BRANCH`
  ([Manually running a workflow](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/manually-run-a-workflow)).
  The docs disagree a little: the same how-to also says "your workflow must be in the default
  branch". The reading that fits both is that there is no UI button, and the API/CLI works once a
  push has run the workflow once. Plan on a push as the first run, and treat manual dispatch as a
  convenience.
- `pages.yml` itself is harmless on `compose-raven`. Its `push` trigger is `branches: [main]`, and
  its `deploy` job requires `github.ref == 'refs/heads/main'`.

### Concurrency when both workflows deploy to the one environment

- Concurrency groups are shared across workflows in the repository: a job waits while "another job
  or workflow using the same concurrency group in the repository is in progress", and group names
  "must be unique across workflows to avoid canceling in-progress jobs or runs from other workflows".
  By default "any existing `pending` job or workflow in the same concurrency group will be canceled"
  when a newer one queues.
  ([Control workflow concurrency](https://docs.github.com/en/actions/how-tos/write-workflows/choose-when-workflows-run/control-workflow-concurrency))
- `pages.yml`'s `deploy` uses `group: github-pages`. If the docs workflow used the same group, a
  `pages.yml` run queued behind a pending docs deploy would cancel the docs deploy. Hence the
  separate group `compose-docs-pages` in the skeleton.
- A repository has a "maximum of one pages site per repository"
  ([What is GitHub Pages?](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages)),
  and "GitHub Pages does not associate a specific workflow to the GitHub Pages settings. However, the
  GitHub Pages settings will link to the workflow run that most recently deployed your site."
  ([Configuring a publishing source](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site#publishing-with-a-custom-github-actions-workflow))
  Each deploy publishes one whole artifact, so if two workflows could both deploy, the last one wins
  and replaces the other's site. With the branch rule, `pages.yml` never reaches that point, so the
  race does not arise.

### The URL and the generator's base URL

- A project site's default address is `http(s)://<owner>.github.io/<repositoryname>`
  ([What is GitHub Pages?](https://docs.github.com/en/pages/getting-started-with-github-pages/what-is-github-pages)):
  here `https://psh.github.io/Raven/`.
- The site therefore sits under the sub-path `/Raven`. Root-relative links (`/guide/...`) and asset
  URLs would break unless the generator is given that base. `actions/configure-pages` reports it:
  outputs `base_url` (e.g. `https://octocat.github.io/my-repo`), `base_path` (e.g. `/my-repo`),
  `origin` and `host`
  ([configure-pages action.yml](https://github.com/actions/configure-pages/blob/main/action.yml)).
  Feed `base_path` (or `base_url`) to the generator's site URL setting rather than hard-coding it, so
  a later custom domain (base path `""`) needs no change. Dokka's HTML output uses relative links, so
  it can sit in a sub-folder of the site as long as the guide links to it relatively.
- `actions/deploy-pages` outputs `page_url` ("URL to deployed GitHub Pages") and deploys the artifact
  named `github-pages` by default
  ([deploy-pages action.yml](https://github.com/actions/deploy-pages/blob/main/action.yml)).

## What the read-only API showed (2026-12-16)

| Check | Result |
|---|---|
| `GET repos/psh/Raven` | public, fork of `oscar-soirey/Raven`, default branch `main`, `has_pages: false` |
| `GET repos/psh/Raven/pages` | 404 (Pages not turned on) |
| `GET repos/psh/Raven/actions/permissions` | Actions enabled, all actions allowed |
| `GET repos/psh/Raven/environments` | one environment, `github-pages`, created 2026-11-11T22:06:35Z, `protection_rules: []`, `deployment_branch_policy: null`, `can_admins_bypass: true` |
| `GET .../environments/github-pages/deployment-branch-policies` | 404 (no custom policy, as expected while the policy is `null`) |
| `gh workflow list --all` | `Build` disabled_manually; `compose` (`compose.yml`, only on `compose-raven`), `Web demos and website` (`pages.yml`) and `Browser backend` (`web.yml`) active |
| `pages.yml` runs | 5 runs, all `push` to `main`, all failed at the `deploy` job's "Deploy website and demos" step (Pages off); the first created the `github-pages` environment |
| `github-pages` deployments | 5, all from `main`, the latest 2026-12-16 |

So today nothing is deployed only because Pages is off. As soon as Pages is on with Actions as its
source and the environment has no branch rule, the next push of `main` would put Raven's site and
demos at `psh.github.io/Raven/`. That is why step 1 comes before step 2.
