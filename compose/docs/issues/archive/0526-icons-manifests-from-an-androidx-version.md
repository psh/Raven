---
status: closed
---

# Icons: manifests from an androidx version

Write each icons module's manifest from what it should match, an artifact version such as
`androidx.compose.material:material-icons-extended:1.7.8`, rather than by hand. Follows
[Material Icons: the extended module](0517-material-icons-the-extended-module.md), whose manifest
missed two names and differed from 1.7.8 on 45 drawings because it was built from Google's
repository by name.

## Deliverables

- [x] `ravenIcons { artifact; repository; commit; folder }`, and `updateRavenIconsManifest`, run by
      hand, writing the manifest from them.
- [x] Both modules pinned to 1.7.8 and androidx's `raw-icons`, their manifests regenerated and
      `LICENSE` taken from there.
- [x] Tests for the reading, matching and writing, and a TestKit build with a local Maven
      repository and a local git source.
- [x] [Material icons: the pins and regenerating the manifests](../../material-icons.md), with the
      pins and the steps.

## As built

- **No commit in the artifact.** Neither the POM (its `scm` names only the repository) nor the
  Gradle module metadata of 1.7.8 says which commit it was built from. androidx checked in its
  generator's input, `compose/material/material/icons/generator/raw-icons/<style>/<name>.xml` (our
  layout already), last changed 2023-02-06 (`6878d69d55`) and removed 2024-05-31 (`fda069fe21`), so
  any commit between is the pin; `b58645e4` ("Compose 1.7.0-beta02") is used. A wrong commit shows
  as a getter with no file or a mirroring disagreement.
- **androidx against Google's repository.** Of the drawables both have, 10,600 are the same blob and
  45 differ: Google redrew them after androidx's copy (`construction`, `gavel`, `percent`…). androidx
  has `leave_bags_at_home` and `motorcycle`, which Google's Material Icons no longer do. Core's 245
  are the same in both, so its manifest's blobs didn't change.
- **The update**: the sources jar through a `ravenIconsSources` configuration (`<artifact>:sources@jar`);
  the folder listed by a `--filter=tree:0` fetch of the commit and `ls-tree` (1.5 s, 2.7 MB for
  androidx); the matched blobs fetched to check `autoMirrored` against the AutoMirrored getters.
  Both modules take 6 to 15 s. The download now fetches from the manifest's `source`, so
  `ravenIcons.upstream` is gone; the git code is shared (`IconsGit`).
- **AddChart and Addchart.** 1.7.8 has both (`add_chart`, `addchart`). The yardstick's extended
  list, made by unpacking the jar on a case-insensitive disk, had lost one, and the generator wrote
  both getters to one file there, losing `AddChart`. The generator now gives the later a file of its
  own, `Addchart_addchart.kt`; the list is read from the jar unpacked no more.
- **Result**: generated getters equal the jars' exactly, 280 and 11,105. Both modules' tests pass,
  the extended sample now with AddChart and Addchart, LeaveBagsAtHome, Motorcycle and three redrawn
  icons. The yardstick is unchanged (no corpus uses the new names).
