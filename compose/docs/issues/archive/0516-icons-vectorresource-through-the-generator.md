---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: []
assignee: paul
---

# Icons: vectorResource through the generator

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

Compose's `vectorResource(Res.drawable.x)` reads Android vector XML while the app runs. The yardstick
finds it in 2.4% of files. [Icons: the generator](0501-icons-the-generator.md) splits into a
drawable reader, a drawing and a writer. Should `GenerateResClass`
([`RavenResources.kt`](../../../build-logic/src/main/kotlin/RavenResources.kt)) pass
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

## Resolution

Ruled out of scope 2026-12-13, with the user. The corpora's XML drawables aren't Material-shaped:
of 281, 63 have more than one colour, 54 use groups or strokes, and 26 use clips, gradients or
`aapt` attributes. Baking them would widen the generator's writer and the lazy `root` well past
the Material subset. The gap is also wider than `vectorResource`, since `painterResource` on an
`.xml` drawable fails today too. That is resources parity with decisions of its own, so it moved
to a standalone ticket,
[Compose resources: XML drawables](../0518-compose-resources-xml-drawables.md), with the numbers
and the open choices.
