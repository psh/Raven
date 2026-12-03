---
status: closed
---

# Navigation: move compose-raven-navigation3 into compose/navigation

Make `compose/navigation/` the home of compose-raven's navigation modules, as peers, starting with `compose-raven-navigation3`. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md). Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

## Deliverables

- [x] `compose/compose-raven-navigation3` moved to `compose/navigation/compose-raven-navigation3` with `git mv`. Its Gradle path stays `:compose-raven-navigation3`, set to the new folder with `projectDir` in `settings.gradle.kts`, so `samples/music`'s dependency and the publishing coordinates don't change.
- [x] Every doc that names the folder (the spec, the roadmap, the README, `api-coverage.md`) says the new one.
- [x] Every module's `macosArm64Test` passes; `samples/music` builds.

## Resolution

Built on 2026-12-02. `git mv compose/compose-raven-navigation3 compose/navigation/compose-raven-navigation3`; `settings.gradle.kts` keeps `:compose-raven-navigation3` and sets its `projectDir` to the new folder, so `samples/music`'s `project(":compose-raven-navigation3")` and the publishing coordinates are unchanged. The module's build had no relative paths to fix. The docs name the module, not its folder (the README, the roadmap and `api-coverage.md` needed nothing); the spec's module table and its Navigation 3 section now say where it lives. The module's 15 tests and `samples/music`'s pass, rerun from the new folder.
