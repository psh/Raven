# Material Icons drawables, the extended set

The extended set of Compose's Material Icons, which this module bakes as `Icons.Filled.Visibility` and the rest, on core's `Icons`: 10,415 Android
vector drawables, 11,105 getters with the AutoMirrored ones, matching
`androidx.compose.material:material-icons-extended:1.7.8` exactly.

The drawables aren't in the repository. [`drawables.txt`](drawables.txt) lists each by its git blob
id in androidx's `compose/material/material/icons/generator/raw-icons` at
`b58645e43a2826b782b07dbb925ddd1586701366`. The build fetches them into
`build/ravenIcons/drawables` (git on the PATH) and bakes them from there.

- **License**: Apache License 2.0, in [`LICENSE`](LICENSE), which is `raw-icons/LICENSE.txt` at the
  same commit. The files are used unmodified.
- **The pin, and regenerating the manifest**: see
  [Material icons: the pins and regenerating the manifests](../../docs/material-icons.md). Don't
  edit `drawables.txt` by hand.
