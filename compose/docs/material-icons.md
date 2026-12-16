# Material icons: the pins and regenerating the manifests

compose-raven bundles Compose's Material icons in two opt-in modules, baked at build time from
Android vector drawables that are not in the repository. Each module checks in a manifest,
`icons/drawables.txt`, which lists every drawable by its git blob id. The build fetches exactly
those files and bakes them. This page says what each module is pinned to and how to change the pin.

## What is pinned

| Module | Artifact (the getters) | Source of the drawables | Getters | Drawables |
|---|---|---|---|---|
| `compose-raven-material-icons-core` | `androidx.compose.material:material-icons-core:1.7.8` | androidx's `raw-icons` at `b58645e43a2826b782b07dbb925ddd1586701366` | 280 | 245 |
| `compose-raven-material-icons-extended` | `androidx.compose.material:material-icons-extended:1.7.8` | androidx's `raw-icons` at `b58645e43a2826b782b07dbb925ddd1586701366` | 11,105 | 10,415 |

- **The artifact** decides which icons a module has. The names come from its sources jar,
  one getter per `icons/[automirrored/]<style>/<Name>.kt` file. Each module's getters match
  upstream's 1.7.8 exactly.
- **The source** is the folder of drawables androidx generated those getters from:
  `compose/material/material/icons/generator/raw-icons/<style>/<name>.xml` in
  [`androidx/androidx`](https://github.com/androidx/androidx). androidx last changed that folder on
  2023-02-06 (`6878d69d55`, "Updates material-icons-extended") and removed it on 2024-05-31
  (`fda069fe21`, "Remove material-icons-* projects"). Every commit in between holds the same files.
  The pin, `b58645e4`, is "Compose 1.7.0-beta02" (2024-05-14), in that range.
- **Why androidx rather than Google's `material-design-icons`**: androidx's copy is what the
  artifacts were built from. Google's repository has since redrawn 45 extended icons (`construction`,
  `gavel`, `percent` and others) and dropped `leave_bags_at_home` and `motorcycle` from its
  Material Icons. Both modules use androidx's copy, so they match 1.7.8.
- **The pin lives in** each module's `build.gradle.kts`:

  ```kotlin
  ravenIcons {
      drawables = layout.projectDirectory.file("icons/drawables.txt")
      artifact = "androidx.compose.material:material-icons-extended:1.7.8"
      commit = "b58645e43a2826b782b07dbb925ddd1586701366"
  }
  ```

  `repository` (default `https://github.com/androidx/androidx`) and `folder` (default
  `compose/material/material/icons/generator/raw-icons`) can be set there too. The manifest records
  all four in its `artifact` and `source` lines.
- **The licence**: the drawables are Apache 2.0. Each module's `icons/LICENSE` is `raw-icons/LICENSE.txt`
  at the pin, and [`THIRD_PARTY.md`](../../THIRD_PARTY.md) has a row for each module.

## How the build uses the manifest

The `raven.compose-icons` plugin (in `build-logic`) gives each module three tasks:

| Task | When it runs | What it does |
|---|---|---|
| `downloadRavenIcons` | every build, before generating | Fetches the blobs the manifest lists from the `source` repository, in one `git fetch` by id with no commit, tree or checkout (core 0.5 s, extended about 3 s, about 2 MB), checks each against its id, and writes `build/ravenIcons/drawables/<style>/<stem>.xml`. Files already there with the right id are kept. Cacheable. |
| `generateRavenIcons` | every build | Bakes those drawables into one Kotlin getter each in `build/generated/ravenIcons/kotlin`. Cacheable. |
| `updateRavenIconsManifest` | **only by hand** | Rewrites `icons/drawables.txt` from the pin (below). |

The build needs `git` on the PATH, and the network once. After that the files stay in the build
folder, and a clean build takes them from the build cache. A first build with `--offline` fails
and says to run once online.

## Regenerating a manifest

Do this to move to another artifact version or commit, or to check that a manifest still matches
its pin.

1. **Choose the pin.** Set `artifact` and `commit` in the module's `build.gradle.kts`. Keep both
   modules on the same version, since extended's getters live on core's `Icons`.
   - The artifact's metadata records no source commit (its POM names only the repository), so the
     commit has to be chosen by hand. Look at the history of the drawables folder:

     ```sh
     git log --oneline -- compose/material/material/icons/generator/raw-icons   # in a clone of androidx
     ```

     or `gh api 'repos/androidx/androidx/commits?path=compose/material/material/icons/generator/raw-icons'`.
     Pick a commit after the folder's last change before the release. Step 2 fails if the commit
     lacks an icon the artifact has or disagrees with it on mirroring. It can't tell that an icon
     was redrawn after the release, so a commit from before the next change matters.
   - androidx removed `raw-icons` in May 2024, so no later androidx commit has it. A version built
     from other drawables needs a different `repository`, `folder` and `commit`. The folder must
     hold `<style>/<name>.xml`, with `<style>` one of `filled`, `outlined`, `rounded`, `sharp` and
     `twotone`.
2. **Run the update**, from `compose/`:

   ```sh
   ./gradlew :compose-raven-material-icons-core:updateRavenIconsManifest \
             :compose-raven-material-icons-extended:updateRavenIconsManifest
   ```

   For each module it:
   1. resolves the artifact's sources jar from Google's Maven repository and reads the getter names;
   2. lists the folder at the commit through git, fetching only the trees on the way (about 1.5 s);
   3. matches each getter to the file the generator would name the same (`add_chart.xml` is
      `AddChart`, `3d_rotation.xml` is `_3dRotation`);
   4. fetches the matched files and checks that exactly the `AutoMirrored` getters have
      `android:autoMirrored="true"`;
   5. writes the manifest, sorted, and reports how many files in the folder no getter wanted. For
      core that is every extended file, and for extended every core file.

   It fails without writing anything, listing every problem:
   - `<style>.<Name>: no file in the source folder`: the commit is from before that icon was
     added, or from the wrong folder.
   - `several files`: two stems give the same name. Nothing in 1.7.8 does this.
   - `autoMirrored is … in the file, but … mirrors`: the drawables and the artifact disagree, so
     the commit doesn't belong to that release.
3. **Build and test** both modules:

   ```sh
   ./gradlew :compose-raven-material-icons-core:macosArm64Test \
             :compose-raven-material-icons-extended:macosArm64Test
   ```

   The generator refuses any drawable it can't bake (strokes, groups, clips, gradients, a second
   colour), naming the file.
   - Core's tests check all 280 getters against `UpstreamGetters.kt`, taken from androidx's
     `material-icons-core/api/current.txt`. A new version that adds or removes core icons needs
     that list updated.
   - Extended's tests draw a sample (`ExtendedGetters.kt`), so a removed icon there fails to compile.
   - The `samples/icons` gallery builds its catalog from both manifests at build time, so it shows
     a regenerated set without changes. Its tests count the names (49 core, 2,083 extended), so a
     version that adds or removes icons needs those numbers updated.
4. **Check the names against the jar** if the version changed. The manifests are written from the
   jar, so a difference is a generator bug. Compare the generated `public val Icons.…` names with
   the jar's getter files.
   - Read the jar with `zipfile` or `unzip -l` rather than unpacking it: upstream has both
     `AddChart` and `Addchart`, which collide on a case-insensitive disk.
   - The generator writes the later one to `Addchart_addchart.kt` for the same reason.
5. **Update the records**:
   - the table above;
   - the two rows in `THIRD_PARTY.md`;
   - the counts in the spec's [Bundled Material icons](spec.md#bundled-material-icons-compose-parity) section;
   - the yardstick's `extended-icons.txt`, if it is kept in step.
6. **Commit** the manifests with the `build.gradle.kts` changes.

## The manifest's format

```text
# comments
artifact <group>:<name>:<version>                  # optional: the getters it was written for
source <repository> <commit> <folder>              # where the blobs are, and from where
<style>/<stem> <git blob id>                       # one line per drawable, sorted
```

A drawable's blob id is git's id for `<folder>/<style>/<stem>.xml` at the commit, as `git ls-tree`
shows it or `git hash-object` gives it for the file. The download fetches by blob id alone, so the
commit and folder are a record of where each blob came from. The update task reads them, but the
download doesn't need them.
