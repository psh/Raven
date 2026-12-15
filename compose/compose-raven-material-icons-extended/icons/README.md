# Material Icons drawables, the extended set

The extended set of Google's Material Icons, which compose-raven bundles as `Icons.<Style>.<Name>`
beside the core set: 2,080 names in five styles, 10,400 Android vector drawables, 11,090 getters
with the AutoMirrored ones. They aren't in the repository: the `raven.compose-icons` plugin's
`downloadRavenIcons` task fetches them into `build/ravenIcons/drawables/<style>/<stem>.xml` as
[`drawables.txt`](drawables.txt) lists them, by their git blob ids in one `git fetch` (git on the
PATH; about 3 seconds and 2 MB, as 7,703 distinct files), checks each file against its id, and
`generateRavenIcons` bakes them from there. After the first fetch the build is offline, and a clean
build takes them from the build cache.

- **Source**: [`google/material-design-icons`](https://github.com/google/material-design-icons) at
  `10ecc14790612ca8fd164e3f4ffe9c16fc50d5b7`, the core set's pin: every name of androidx's
  `material-icons-extended` 1.7.8, matched to its upstream file by name and style. Each matched
  exactly one file.
- **Left out**: `LeaveBagsAtHome` and `Motorcycle` (10 drawings). androidx has them, but upstream
  at the pin has neither in its Material Icons, only as Material Symbols, a different design, and
  its history has no trace of them.
- **License**: Apache License 2.0, in [`LICENSE`](LICENSE), copied from the same commit. The files
  are used unmodified; only their folders and names differ.
- **Manifest**: as the core set's, a `commit` line and one `<style>/<stem> <category> <blob id>`
  line per file.
- **Layout**: `<style>/<stem>.xml` in the build folder comes from
  `android/<category>/<stem>/<folder>/black/res/drawable/<prefix>_<stem>_24.xml` upstream.

| Here | `<folder>` | `<prefix>` |
|---|---|---|
| `filled/` | `materialicons` | `baseline` |
| `outlined/` | `materialiconsoutlined` | `outline` |
| `rounded/` | `materialiconsround` | `round` |
| `sharp/` | `materialiconssharp` | `sharp` |
| `twotone/` | `materialiconstwotone` | `twotone` |
