---
status: open
wayfinder: research
parent: 0528
blocked_by: []
assignee: null
---

# Docs: Dokka across compose-raven's modules

From [compose-raven documentation](0528-compose-raven-documentation.md).

## Question

How Dokka produces one API reference for compose-raven, and what the KDoc already gives it:

- **Setup.** Dokka 2 (the Gradle plugin's current form) on this multi-module, Kotlin/Native-only
  build (`macosArm64`, `linuxX64`): aggregating every public module into one reference, whether it
  runs on a Linux CI runner without the macOS target, and how long it takes.
- **Which modules are public**: which of `compose/`'s modules an app depends on, and which are
  internal (e.g. `compose-raven-native`, which apps never see) and should be left out or hidden.
- **Coverage.** How much of each public module's API has KDoc, and what is missing, measured (Dokka's
  undocumented-declaration report, or a count) on a throwaway spike, not guessed.
- **Linking.** Linking from markdown pages into Dokka's pages, and from Dokka out to the Compose
  runtime's and kotlinx's own API docs.
- **Module and package docs**: where Dokka takes a module's overview page from, and whether the
  existing `README.md`s can serve.

The answer feeds [Docs: pick the site generator](0532-docs-pick-the-site-generator.md) and the fog's
"KDoc gaps".
