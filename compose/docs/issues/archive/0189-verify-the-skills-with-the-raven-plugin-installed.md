---
status: closed
---

# Verify the skills with the raven plugin installed

[Verify the skills on Raven's samples](0182-verify-the-skills-on-samples.md) read the `raven` skill
by hand. This runs the same six skills (`diagnosing-bugs`, `pr`, `prototype`, `tdd`, `triage`,
`implement`) on `examples/notes` in a fresh session with the plugin installed from the repository's
root, to show that an agent finds the skill through its description, with nothing pointing at it.
Asked for on 2026-11-24.

**Depends on:** [Verify the skills on Raven's samples](0182-verify-the-skills-on-samples.md).

## Deliverables

- [x] The plugin installed from the local marketplace (`.claude-plugin/`), noted as the steps a user takes.
- [x] Each skill run in C, Python and Rust in a new session, noting whether the `raven` skill loaded unprompted and at which step.
- [x] Where it didn't load, the description or the one-line `CLAUDE.md` pointer fixed, and run again.
- [x] The table in `agent-skills.md` updated with the result.

## Settled when started (2026-12-03)

Grilled with Paul before any run:

- **Where**: a copy of notes outside Raven's repository, so an agent can't come on
  `skills/raven/` by searching. There's one project per language, `notes-c`, `notes-py` and
  `notes-rs` in `~/Projects/raven-notes-trial/`, each a git repository with no remote. Raven came
  from a Raven SDK beside them (`cmake --install build/shared`, plus `libraven_mcp`): headers,
  libraries, `raven_preview`, and the Python modules and Rust crates.
- **What each project tells the agent**: how to build, run and test, and nothing about previews,
  driving or the skill. The issue tracker was set up as `setup-matt-pocock-skills` would set it up:
  a `CLAUDE.md` with only its `## Agent skills` block, and `docs/agents/`. There was no Raven
  pointer in the first pass.
- **Who ran them**: `claude -p` on Opus 5.5, `bypassPermissions`, one fresh session per skill and
  language, with stream-json transcripts. The skills that ask the user were told up front to
  decide themselves. Each run stopped after its first Raven step (`implement` after its test went
  green). Each skill's three languages ran in parallel, with an MCP port and an app name each.
- **What counts**: a `Skill` call to `raven:raven`. Reading the file, or doing without, are
  separate outcomes.
- **The tasks**:
  - `tdd`: a Clear all button.
  - `diagnosing-bugs`: a planted bug in its own commit, Delete removing the note above.
  - `triage`: 0001, "the same note can be added twice".
  - `implement`: 0002, "Escape clears the note field".
  - `prototype`: three layouts.
  - `pr`: a Clear all branch.

  0182's own tasks (the "No notes" count, Delete with nothing selected) were already built, so
  these replaced them.

## Resolution

Done on 2026-12-07.

- **The install, as a user does it**, from the README: `/plugin marketplace add /path/to/Raven`,
  then `/plugin install raven@raven`. (The CLI's `claude plugin marketplace add` and
  `claude plugin install` do the same.) It installs at user scope, and the skill is listed as
  `raven:raven` in the next session. Edits to `skills/raven/` reach the next session without
  reinstalling. The install copies the whole repository, 16 GB here, which is
  [0415](../0415-the-raven-plugin-installs-the-whole-repository.md).
- **First pass, with the description "Raven apps: preview, drive and test a Raven UI in C, any
  language Raven binds, or Kotlin through compose-raven"**: 5 of 18 loaded it.

  | Skill | C | Python | Rust |
  |---|---|---|---|
  | `tdd` | did without | did without | did without |
  | `diagnosing-bugs` | did without | did without | did without |
  | `triage` | did without | did without | did without |
  | `implement` | step 5, after `tdd` | step 4, after `tdd` | did without (grepped the headers) |
  | `prototype` | step 3 | step 3 | step 3 |
  | `pr` | did without | did without | did without |

  - **Copied from the project**: the agents copied the project's own test (`tdd`, `triage`, the
    `diagnosing-bugs` reproduction) and got it right in 3 to 6 tool calls.
  - **Loaded where the project didn't show the way**: previews, and an Escape key the code didn't
    handle yet. Python said why: "and the Raven skill since this is a Raven UI".
  - **What was lost without it**: `pr`'s before and after previews. C and Rust gave test runs
    instead, and Python found `Rwindow_save_preview` by searching the bindings.
- **The fix**: a description that says when to use it. It now reads *"Raven apps, in C, any
  language Raven binds, or Kotlin through compose-raven. Use whenever a task touches a Raven app's
  UI: writing or running its UI tests, reproducing a bug the user sees, driving the running app, or
  previews and screenshots (a PR's before and after, variants to compare)."* `gen_skill.py` and the
  manifests changed with it.
- **Second pass**:
  - **The misses**: 12 of the 13 loaded it:
    - `tdd` and `triage` at step 3;
    - `diagnosing-bugs` and `implement` (Rust) at step 2;
    - `pr` (C, Rust) at step 4.
  - **The controls**: both loaded it, `implement` (C) at step 2 and `prototype` (C) at step 3. One
    `prototype` session made no API call at all and was run again.
  - **The last miss, `pr` in Python**, missed again. It loaded at step 4 once its `CLAUDE.md`
    had the one line *"This is a Raven app: the `raven` skill covers its UI tests, driving it, and
    previews."* The README now gives that line for an app where the skill isn't picked up.
- **Loaded, then what**:
  - **`pr` changed**: every second-pass run rendered previews.
  - **`diagnosing-bugs` and `triage` didn't**: they still reproduced with a headless test, not
    through `ui.*` on the running app. The skill allows that ("a regression test that reproduces a
    bug: headless"), so the guidance was left as it is.
- **[agent-skills.md](../../agent-skills.md#verified-on-the-samples)**: the table has a "Found by
  itself" column, with what made the difference. The quoted description at the top was updated.
- **Cost**: 35 sessions, about $16. The transcripts and `judge.py`, which finds the step, are in
  `~/Projects/raven-notes-trial/`, outside the repository.
- **Not here**: Kotlin (compose-raven) wasn't run, as 0157 decided for its samples.
- **Seen besides**: in print mode, `/pr` isn't taken as a command ("`/pr` isn't a command in this
  session"), so the agent loads `mattpocock-skills:pr` itself. The other five skills' commands
  worked.
