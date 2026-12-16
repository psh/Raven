---
status: closed
---


> **Revised (2026-12-15)** by [Icons: manifests from an androidx version](0526-icons-manifests-from-an-androidx-version.md):
> the drawables now come from androidx's `raw-icons`, and the manifests are written from a pinned
> artifact version and commit.
# Icons: download the drawables at build time

> **Revised (2026-12-15)** by [Material Icons: the extended module](0517-material-icons-the-extended-module.md):
> the files are now fetched as git blobs by id, and the manifest lists blob ids, not SHA-256s.

Stop vendoring the 245 core Material drawables in `compose-raven-material-icons-core/icons/`:
download them during the build into the build folder and bake them from there. This revisits the
vendoring decision of [Icons: the module, styles and NOTICE](0502-icons-the-module-styles-and-notice.md)
on [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md), and is the way
[Material Icons: the extended module](0517-material-icons-the-extended-module.md), with about
ten thousand files, will take its drawables too.

## Deliverables

- [x] A checked-in manifest, `icons/drawables.txt`: the pinned commit and, per file,
      `<style>/<stem> <category> <sha256>`.
- [x] `downloadRavenIcons` in the `raven.compose-icons` plugin, fetching each file into
      `build/ravenIcons/drawables`, checking its SHA-256, and feeding `generateRavenIcons`.
- [x] The 245 XML files removed from the repository; `LICENSE` and the README stay beside the
      manifest.
- [x] Tests: the manifest read and refused; a TestKit build downloading from a local server.
- [x] `THIRD_PARTY.md`, the spec, the module README, the gallery's comment and the yardstick
      scanner follow.

## As built

- **Why not a tarball.** `google/material-design-icons` is about 5 GB, so its archive at the pin is
  far too large for 245 small files. Each file is fetched on its own from
  `raw.githubusercontent.com/google/material-design-icons/<commit>/android/...`, 16 at a time, in
  about half a minute the first time. Nothing is extracted.
- **The manifest** replaces the README's table of categories. It was written from the vendored
  files, and the first download matched all 245 hashes, so the generated getters are unchanged.
- **The task** is cacheable, its output fixed by the manifest alone (the upstream URL is
  `@Internal`), so a clean build takes the drawables from the build cache without the network. A
  file already there with the right hash is kept, a dropped one removed, a failed request retried
  once (not after a 4xx), and every failure listed before the build fails, with a hint when Gradle
  runs offline. Without `ravenIcons { drawables }` the plugin bakes `ravenIcons.source` as before.
- **Tests**: `RavenIconsManifestTest` (5) and `RavenIconsDownloadPluginTest` (4: download and
  up-to-date, from the cache with the server stopped, an edited manifest, a bad hash and a 404).
- **The yardstick** scanner (outside the repository) reads names from the manifest and
  AutoMirrored from the downloaded drawables, stopping with a hint when they are missing;
  `rerun.sh` runs `downloadRavenIcons` first. Its output is unchanged.
