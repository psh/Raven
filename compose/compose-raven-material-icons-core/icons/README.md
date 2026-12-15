# Material Icons drawables

The core set of Google's Material Icons, which compose-raven bundles as `Icons.<Style>.<Name>`: 49
names in five styles, 245 Android vector drawables. They aren't in the repository: the
`raven.compose-icons` plugin's `downloadRavenIcons` task fetches them into
`build/ravenIcons/drawables/<style>/<stem>.xml` as [`drawables.txt`](drawables.txt) lists them,
checks each against its SHA-256, and `generateRavenIcons` bakes them into Kotlin from there. They
are fetched once: after that the build is offline, and a clean build takes them from the build
cache.

- **Source**: [`google/material-design-icons`](https://github.com/google/material-design-icons) at
  `10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7`, from `raw.githubusercontent.com`. They are byte for
  byte the files androidx generated `material-icons-core` 1.7.8 from.
- **License**: Apache License 2.0, in [`LICENSE`](LICENSE), copied from the same commit. The files
  are used unmodified; only their folders and names differ.
- **Manifest**: `drawables.txt` has the commit and one `<style>/<stem> <category> <sha256>` line
  per file. To add an icon, add its lines with the SHA-256 of upstream's file.
- **Layout**: `<style>/<stem>.xml` in the build folder comes from
  `android/<category>/<stem>/<folder>/black/res/drawable/<prefix>_<stem>_24.xml` upstream.

| Here | `<folder>` | `<prefix>` |
|---|---|---|
| `filled/` | `materialicons` | `baseline` |
| `outlined/` | `materialiconsoutlined` | `outline` |
| `rounded/` | `materialiconsround` | `round` |
| `sharp/` | `materialiconssharp` | `sharp` |
| `twotone/` | `materialiconstwotone` | `twotone` |
