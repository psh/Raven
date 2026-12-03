---
status: open
---

# Navigation: move compose-raven-navigation3 into compose/navigation

Make `compose/navigation/` the home of compose-raven's navigation modules, as peers, starting with `compose-raven-navigation3`. From [Research: Decompose, Voyager and Circuit under compose-raven](archive/0313-research-decompose-voyager-and-circuit.md). Findings: branch `research/decompose-voyager-and-circuit` (commit `a0218f7`, local), file `compose/docs/research/decompose-voyager-and-circuit.md`.

## Deliverables

- [ ] `compose/compose-raven-navigation3` moved to `compose/navigation/compose-raven-navigation3` with `git mv`. Its Gradle path stays `:compose-raven-navigation3`, set to the new folder with `projectDir` in `settings.gradle.kts`, so `samples/music`'s dependency and the publishing coordinates don't change.
- [ ] Every doc that names the folder (the spec, the roadmap, the README, `api-coverage.md`) says the new one.
- [ ] Every module's `macosArm64Test` passes; `samples/music` builds.
