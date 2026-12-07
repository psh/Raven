---
status: open
---

# The raven plugin installs the whole repository

Installing the plugin from a local clone (`/plugin marketplace add /path/to/Raven`, then
`/plugin install raven@raven`) copies the plugin's source, the repository's root, into
`~/.claude/plugins/cache/raven/raven/<version>/`. On this machine that was 16 GB, measured on
2026-12-07: `.claude/` 11 GB (agent worktrees), `compose/` 3.6 GB (Gradle builds), `build/` 991 MB
and `bindings/` 627 MB. Found in
[Verify the skills with the raven plugin installed](archive/0189-verify-the-skills-with-the-raven-plugin-installed.md).

The plugin needs only `skills/raven/` and `.claude-plugin/`. Whether the copy leaves out what
`.gitignore` leaves out, and whether a plugin rooted in a subfolder (`plugins/raven/`, with
`skills/raven/` moved into it or linked) avoids the copy, decides the fix. The root was chosen in
[The raven agent skill](archive/0181-the-raven-agent-skill.md), because the repository's root is
what the marketplace names.

## Deliverables

- [ ] What the install copies, and why: a clean clone against a clone with builds.
- [ ] The plugin installed from a local clone takes megabytes, not gigabytes, with `claude plugin validate .` still passing.
- [ ] `agent-skills.md` ("Shipped as a plugin") and the README updated if the layout changes.
