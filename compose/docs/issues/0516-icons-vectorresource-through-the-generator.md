---
status: open
wayfinder: grilling
parent: 0449
blocked_by: []
assignee: null
---

# Icons: vectorResource through the generator

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

Compose's `vectorResource(Res.drawable.x)` reads Android vector XML while the app runs. The yardstick
finds it in 2.4% of files. [Icons: the generator](archive/0501-icons-the-generator.md) splits into a
drawable reader, a drawing and a writer. Should `GenerateResClass`
([`RavenResources.kt`](../../build-logic/src/main/kotlin/RavenResources.kt)) pass
`composeResources/drawable/*.xml` through that same reader and writer, so `vectorResource` returns a
baked vector instead of parsing XML at runtime?

- **Sharing the code.** How does the resources plugin reach the icon generator's reader and writer
  inside `build-logic`?
- **What doesn't fit.** An app's drawable may use what the Material subset rejects: groups, clips,
  strokes, gradients, several colours. Is that a build failure, a fallback to runtime parsing, or a
  wider writer?
- **API.** What does `vectorResource` return, and how does it meet `painterResource` on the same
  file?
- **Embedding.** How does a baked resource sit with `ravenResources { embed }` and the copied
  `resources/` folder?
