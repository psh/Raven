---
status: in-progress
wayfinder: prototype
parent: 0528
blocked_by: []
assignee: paul
---

# Docs: prototype the layers page

From [compose-raven documentation](0528-compose-raven-documentation.md).

## Question

How should the page that compares the layers look and read? It sets the vocabulary every other page
uses, so it comes first.

Make a rough draft, in markdown with a diagram, to react to: Compose Multiplatform's stack (Compose
runtime, compose-ui on Skia, foundation, Material) beside compose-raven's (Compose runtime,
`compose-raven-native`, `compose-raven-ui`, `compose-raven-foundation`, the optional modules, Raven
and its backends), with Kotlin Multiplatform beneath both. Show what is shared (the runtime,
navigation, lifecycle, resources) and what is replaced, and where the reader links out to the Kotlin
and Compose docs. The [glossary](../../GLOSSARY.md) and [spec](../spec.md) hold the terms and the
modules.
