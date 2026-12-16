---
status: closed
blocked_by: [0523]
---


> **Revised (2026-12-15)** by [Icons: manifests from an androidx version](0526-icons-manifests-from-an-androidx-version.md):
> the drawables now come from androidx's `raw-icons`, and the manifests are written from a pinned
> artifact version and commit.
# Material Icons: the extended module

Build `compose-raven-material-icons-extended`, the sibling of `compose-raven-material-icons-core`,
after [Icons: the core module](0523-icons-the-core-module.md). It uses the same generator over the extended drawables at the same pin,
downloaded at build time from a manifest as [Icons: download the drawables at build time](0525-icons-download-the-drawables-at-build-time.md) does for core. The yardstick finds 23 of about 95 icon-using files reaching past core, for 64 names.
[Icons: the extended set](0504-icons-the-extended-set.md) ruled it out of
[Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md)'s destination and leaves
nothing to decide: list the files in a manifest, add the module, and add a THIRD_PARTY row.

## Deliverables

- [x] `compose-raven-material-icons-extended`, opt-in, `api`-depending on the core module, in
      `settings.gradle.kts`, its drawables listed in `icons/drawables.txt` beside upstream's
      `LICENSE` and a README.
- [x] The download measured, and moved from HTTP to git for both modules.
- [x] Tests: a sample drawn, every even-odd and unusual-alpha icon in it.
- [x] `THIRD_PARTY.md`, the spec, the sample requirements and the yardstick follow.

## As built

- **The manifest.** Upstream's names are the 11,100 getters of androidx's
  `material-icons-extended` 1.7.8 sources jar (the yardstick's `extended-icons.txt`). Each of the
  10,410 drawings was matched to its file in upstream's `android/` tree at the pin by name and
  style; 10,400 matched exactly one file, none matched two. `LeaveBagsAtHome` and `Motorcycle`
  (10 drawings) aren't in upstream's Material Icons at the pin, only as Material Symbols, and a
  commit search finds no trace of them; they are left out. The generated names equal upstream's
  list but for those 10, all 691 AutoMirrored getters included.
- **The download, measured.** Over HTTP, 1,000 files 16 at a time took 12.4 s, so about 2 minutes
  for 10,400, with no throttling seen. A sparse checkout was worse: fetching the trees without
  blobs is 141 MB and 41 s (the repository's trees cover its PNGs, SVGs and fonts), and git's
  non-cone matching of 10,400 patterns ran past ten minutes at full CPU before it was stopped;
  cone mode would bring each icon's PNGs. Fetching the blobs by id into an empty bare repository,
  with no commit or tree, took 1.1 s and 1.7 MB. So `downloadRavenIcons` does that, for core too:
  the manifest's third column is the git blob id, checked again by the task, and core takes 0.5 s
  (from about 30 s), the extended set 2.8 s. A blob upstream lacks is fetched alone to name it.
- **The module.** It applies `raven.compose-icons` with the defaults, so its getters are in core's
  packages on core's `Icons`, as upstream's; core and extended share no name. Every drawable
  bakes (64 even-odd paths in 45 drawables). Generating takes 2.8 s and compiling 11,090 getters
  about 50 s, 85 MB of klib, once: the build cache keeps both. It applies the Compose compiler for
  its tests' `setContent`.
- **Tests.** `ExtendedIconsTest` draws 66 getters (every even-odd drawable with its AutoMirrored
  twin, the four TwoTone icons with alphas of 0.2, 0.87 or 0.9, digit-led and AutoMirrored names,
  and names the corpora use), each baked text against its parsed `root`, pixel for pixel. Drawing
  all 11,090 was left out for time; the names were checked against upstream's list instead.
- **Yardstick.** The scanner reads both manifests; 186 uses move from missing to present, no icon
  gap remains, and files with any gap go from 39.8% to 39.5%.
