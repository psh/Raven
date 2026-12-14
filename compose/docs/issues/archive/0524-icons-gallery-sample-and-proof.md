---
status: closed
blocked_by: [0523]
---

# Icons: gallery sample and proof

Show the core icons in place and prove them with the yardstick, as [Bundled Material icons](../../spec.md#bundled-material-icons-compose-parity) and
[Icons: proof](0519-icons-proof.md) design it. This comes after
[Icons: the core module](0523-icons-the-core-module.md), on [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Deliverables

- [x] `samples/icons`: a gallery whose top bar holds four controls over a lazy grid of every core icon.
  - [x] **Search**: a `TextField` with a leading `Icons.Filled.Search` and a trailing
        `Icons.Filled.Clear` shown only with text. It takes focus on start, and Escape clears it.
        Matching is a case-insensitive substring on the Kotlin name and the file stem, within the
        style, the AutoMirrored row included. No match shows "No icons match '…'".
  - [x] **Style**: Filled, Outlined, Rounded, Sharp, TwoTone.
  - [x] **Size**: 18, 24 (the default), 36, 48 and 96 dp, for the whole grid.
  - [x] **Right to left**: flips the AutoMirrored row.
  - [x] Icons tinted, following the content colour, and disabled in `IconButton`s, plus
        `Image(Icons.Filled.Star)` drawing black.
- [x] Eight preview tests: one per style, one right-to-left, one with the query `arrow`, and one at
      96 dp.
- [x] The scanner (`~/.cache/compose-yardstick/tool/scan.py`, outside the repository):
  - [x] It records `Icons.<Style>.<Name>` by name.
  - [x] It reads present names from the vendored folder. Upstream's extended names (a list beside
        the scanner, from the 1.7.8 extended jar) count as "extended module". Any other name isn't
        counted.
  - [x] `materialIcon`, `materialPath` and `Icons` count as present.
- [x] Rerun: every core row is present, and the only icon gap left is "extended module". Record
      "files with any gap" before and after here.
- [x] A "Bundled Material icons" section in
      [`compose-parity-sample-requirements.md`](../../compose-parity-sample-requirements.md):
  - [x] the evidence, by path only
  - [x] what the gallery shows
  - [x] the 64 extended names seen
- [x] Spec section 12: the bundled-icons and `ColorFilter.tint` rows checked against what was built.

## As built

- **`samples/icons`**:
  - Files: `Main.kt` (`IconGallery`, `IconStyle`, `IconEntry`, `iconSizes`) and `Catalog.kt`, the
    49 entries with a getter for each style. It was written once from the vendored folder, since
    the core set is fixed, and names the AutoMirrored getter for the 7 mirrored names.
  - Registered in `settings.gradle.kts`, with a `launch-icons` script.
  - Search, style, size and right to left work as designed. Style and size are `ComboBox`es and
    right to left a `Switch`.
  - compose-raven has no `IconButton`, since Material is on hold, so the icons in use are an `Icon`
    in an enabled and a disabled `Button`, a tinted star, a `Surface` whose `contentColor` an
    `Icon` follows, and `Image(Icons.Filled.Star)`.
  - The window is in two parts. At the top, an "Icons in use" panel (`Surface` in the panel colour
    with a border) with a title, a line saying what it is, and a caption under each example.
    Below a `HorizontalDivider`, "All icons" with a count of the names shown, then its controls,
    then its grid. This was changed after a first run, where the examples' row wasn't clearly
    apart from the gallery's controls.
- **Tests** (14, all passing):
  - the catalog against the getters' names and mirroring
  - search focus and matching by name and by stem
  - the no-match line, the clear icon and Escape
  - 96 dp on the first icon
  - right to left laying the grid out from the right
  - the disabled button
  - the **eight previews**, written to `samples/icons/build/previews/` and checked by eye: crisp
    at 96 dp, TwoTone's light layers, and right to left flipping only the AutoMirrored icons
- **The scanner** (`~/.cache/compose-yardstick/tool/scan.py`, outside the repository; the previous
  version is kept as `scan.py.before-icons`):
  - `Icons.[AutoMirrored.]<Style>.<Name>` is recorded by name, `Default` as `Filled`.
  - The present names are read from `compose-raven-material-icons-core/icons/`, with
    `autoMirrored` read from each drawable.
  - `extended-icons.txt` beside the script holds 11,100 names, from the 1.7.8 extended sources
    jar, which count as missing, "extended module".
  - Any other name is the app's own, a class that isn't counted.
  - `Icons`, `materialIcon` and `materialPath` count as present.
- **Rerun** (2026-12-13):
  - **Files with any gap: 42.2% before, 39.8% after** (41.9% to 39.5% leaving out H).
  - By corpus: cmp-examples 43.4% to 35.4%, tivi 46.6% to 44.8%, kotlinconf 22.5% unchanged,
    hammer 55.1% unchanged. hammer's icon files also reach extended names.
  - The icons row's reach went from 10.9% to 3.4%, all of it "extended module": 127 symbols and
    61 distinct names in 37 files.
  - Every core row is present: 65 symbols, plus the 3 helpers and the `Icons` import. One app's
    own name is left out: tivi's `ArrowBackForPlatform`.
- **Requirements doc**: a "Bundled Material icons" section after the ImageVector one, with the
  evidence by path, what the gallery shows, and the extended gap. Checking it against the corpora
  corrected one claim before it went in: only tivi leads a search field with `Search`, and no corpus
  puts a clear icon at a field's end.
- **The extended gap is 61 names**, not the 64 the proof ticket expected. The scanner leaves an
  app's own names out, which the earlier grep counted.
- **Spec**:
  - The section 12 rows were checked against what was built. The bundled-icons row says the core
    set only, and the `ColorFilter.tint` row has the single-colour exception; both match.
  - A `samples/icons` entry in section 10, and a paragraph and `launch-icons` in the README.
