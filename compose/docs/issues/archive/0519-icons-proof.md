---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: []
assignee: paul
---

# Icons: proof

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

How do we show the core icons are really in place, once built?

- **Yardstick.** What must the scanner change to measure them truly?
  - Every `material.icons` name counts as a bundled icon today, so `materialIcon`/`materialPath`
    show as missing.
  - It should count core and extended names apart, so the gap left for
    [Material Icons: the extended module](../0517-material-icons-the-extended-module.md) shows.
  - An app's own `Icons.X.Y` extension properties (tivi's `ArrowBackForPlatform`) must not count
    as missing icons.
  - What number does the rerun have to reach?
- **Sample.** Which sample shows them? An existing one moved off its own icons, or a gallery of
  the 280 getters across the five styles, right-to-left and tints? Does it become a preview test?
- **Requirements.** What goes into
  [`compose-parity-sample-requirements.md`](../../compose-parity-sample-requirements.md)?

## Resolution

Resolved 2026-12-13 by grilling with the user.

- **Scanner** (`~/.cache/compose-yardstick/tool/scan.py`; no corpus code enters the repository):
  - `Icons.<Style>.<Name>` and `Icons.AutoMirrored.<Style>.<Name>` are recorded by name, not
    collapsed to their set.
  - The present names are read from
    `compose-raven-material-icons-core/icons/<style>/*.xml`, so no build is needed and the list
    follows what is vendored. Generated output in `build/` is not used.
  - A vendored name is **present**. A name on upstream's extended list (kept beside the scanner,
    taken from the 1.7.8 `material-icons-extended` jar) is **missing, "extended module"**. Any other
    name is the app's own extension property (tivi's `ArrowBackForPlatform`) and isn't counted.
  - `materialIcon`, `materialPath` and the `Icons` import count as present once the module exists.
- **Target.** Every core row is present, and the only icon gap left is classed "extended module".
  The build ticket records "files with any gap" before and after.
- **Sample: a new `samples/icons` gallery.** The top bar holds four controls:
  - **Search:** a `TextField` with a leading `Icons.Filled.Search` and a trailing
    `Icons.Filled.Clear` that shows only while there is text. It takes focus on start, and Escape
    clears it. Matching is a case-insensitive substring on both the Kotlin name and the snake_case
    file stem, within the selected style, and it filters the AutoMirrored row too. An empty field
    shows everything; no match shows "No icons match '…'".
  - **Style:** Filled, Outlined, Rounded, Sharp, TwoTone.
  - **Size:** 18, 24 (the default, every icon's `defaultWidth` and `Icon`'s default), 36, 48 and
    96 dp. It applies to the whole grid, and the cells scale with it.
  - **Right to left:** flips the AutoMirrored row.

  The grid is lazy, so the extended set's 10,410 drawings would stay cheap: only visible icons make
  textures, through the shared cache. The gallery also shows icons tinted, following the content
  colour, and disabled in `IconButton`s. It shows `Image(Icons.Filled.Star)` drawing black, which
  proves the single-colour texture path. No existing sample is converted.
- **Tests.** Eight preview tests: one per style, one right-to-left, one with the query `arrow` and
  one at 96 dp, which proves the icons are redrawn rather than scaled. There is also a unit test
  that shows one `Icons.Filled.Star` at 24 and 96 dp side by side: both sharp, one texture. Raven
  draws a shared SVG texture at the largest scale wanted that frame (`rvn_atomic_max` on
  `svg_wanted` in `src/render/draw.c`), so the cache key stays (vector, mirrored) with no size.
- **Requirements doc.** A "Bundled Material icons" section goes in
  [`compose-parity-sample-requirements.md`](../../compose-parity-sample-requirements.md) after the
  ImageVector one. It gives the evidence (about 95 files, core names most used, by path only), what
  the gallery must show as above, and the 64 extended names seen as the known gap. The ImageVector
  section's "icons an app writes itself" line stays.
