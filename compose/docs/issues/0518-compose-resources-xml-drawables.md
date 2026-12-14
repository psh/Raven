---
status: open
---

# Compose resources: XML drawables

Android vector XML in `composeResources/drawable/` doesn't work in compose-raven today.
`vectorResource` is missing, and `painterResource(Res.drawable.x)` on an `.xml` file hands it to
Raven's image decoder, which can't read it. Compose Multiplatform returns a vector painter there.
Ruled out of [Compose parity: Material Icons](maps/0449-compose-parity-material-icons.md) by
[Icons: vectorResource through the generator](archive/0516-icons-vectorresource-through-the-generator.md).
This may need a map of its own.

What the yardstick corpora show (2026-12-13):

- 281 XML drawables: kotlinconf-app 255, compose-multiplatform 20, hammer-editor 6.
- 32 `vectorResource(` calls, plus `painterResource` on the same resources.
- 63 have more than one colour, and 54 use groups or strokes.
- 26 use clip paths, gradients or `aapt` inline attributes.

Open choices:

- **Build time or runtime.** Bake each XML file through the Material icon generator's reader, drawing
  and writer split ([Icons: the generator](archive/0501-icons-the-generator.md)) into a baked vector
  that `Res.drawable.x` carries, or read the XML into an `ImageVector` while the app runs, as Compose
  does?
- **How wide the writer goes.** The Material writer accepts only flat, single-colour paths. App
  drawables need groups, transforms, strokes, several colours and gradients, and a lazy `root` that
  reads them back ([Icons: the baked ImageVector](archive/0500-icons-the-baked-imagevector.md)).
- **Clips.** nanosvg ignores them
  ([ImageVector clips drawn as black shapes](0503-imagevector-clips-drawn-as-black-shapes.md)): do
  they warn, fail, or wait for a Raven change?
- **API.** `vectorResource(DrawableResource)`, `painterResource` on XML, `painterResource(path)` on
  an `.xml` path, and copying or embedding the files.
- **An app's own SVG folder** through the same generator belongs with this too.
