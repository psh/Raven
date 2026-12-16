---
status: closed
---

# Icons: the gallery shows the extended set

`samples/icons` showed only the core icons. It now shows the extended ones too, with a control to
show core, extended or both. Follows [Material Icons: the extended module](0517-material-icons-the-extended-module.md)
and [Icons: manifests from an androidx version](0526-icons-manifests-from-an-androidx-version.md).

## Deliverables

- [x] The sample depends on `compose-raven-material-icons-extended`.
- [x] A checkbox each for Core and Extended, both on at first, filtering the grid and the count.
- [x] The catalog of 2,132 names, generated rather than written by hand.
- [x] Tests for the sets and an extended-only preview; the spec and README follow.

## As built

- **The catalog** is written at build time by `generateIconCatalog` in the sample's
  `build.gradle.kts`: names from each module's `icons/drawables.txt`, mirroring from its downloaded
  `filled/<stem>.xml` (every mirrored name mirrors in all five styles: 7 core, 138 extended), and
  the getter names as the icons generator gives them. It replaces the hand-written `Catalog.kt`,
  and is split into functions of 250 entries. `IconEntry` gains its `set`.
- **The controls**: two checkboxes, "Core (49)" and "Extended (2083)", between the search field and
  the style. The count reads "shown of the sets' names"; with neither set, the grid says
  "Choose Core or Extended to show their icons". The grid is sorted by name, ignoring case, so
  `AddChart` and `Addchart` sit together.
- **Tests**: 17, up from 15. Tests that relied on a core icon being in view (the lazy grid builds
  only what shows) now start with Core only or check the count. New: the sets filter the grid and
  the count, and `add_chart`/`addchart` find one and both.
- **Cost**: the release executable is 29.8 MB, linked in about two minutes: the catalog refers to
  every getter, so none is stripped, unlike an app's use.
