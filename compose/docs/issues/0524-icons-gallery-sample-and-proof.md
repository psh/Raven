---
status: open
blocked_by: [0523]
---

# Icons: gallery sample and proof

Show the core icons in place and prove them with the yardstick, as [Bundled Material icons](../spec.md#bundled-material-icons-compose-parity) and
[Icons: proof](archive/0519-icons-proof.md) design it. This comes after
[Icons: the core module](archive/0523-icons-the-core-module.md), on [Compose parity: Material Icons](maps/0449-compose-parity-material-icons.md).

## Deliverables

- [ ] `samples/icons`: a gallery whose top bar holds four controls over a lazy grid of every core icon.
  - [ ] **Search**: a `TextField` with a leading `Icons.Filled.Search` and a trailing
        `Icons.Filled.Clear` shown only with text. It takes focus on start, and Escape clears it.
        Matching is a case-insensitive substring on the Kotlin name and the file stem, within the
        style, the AutoMirrored row included. No match shows "No icons match '…'".
  - [ ] **Style**: Filled, Outlined, Rounded, Sharp, TwoTone.
  - [ ] **Size**: 18, 24 (the default), 36, 48 and 96 dp, for the whole grid.
  - [ ] **Right to left**: flips the AutoMirrored row.
  - [ ] Icons tinted, following the content colour, and disabled in `IconButton`s, plus
        `Image(Icons.Filled.Star)` drawing black.
- [ ] Eight preview tests: one per style, one right-to-left, one with the query `arrow`, and one at
      96 dp.
- [ ] The scanner (`~/.cache/compose-yardstick/tool/scan.py`, outside the repository):
  - [ ] It records `Icons.<Style>.<Name>` by name.
  - [ ] It reads present names from the vendored folder. Upstream's extended names (a list beside
        the scanner, from the 1.7.8 extended jar) count as "extended module". Any other name isn't
        counted.
  - [ ] `materialIcon`, `materialPath` and `Icons` count as present.
- [ ] Rerun: every core row is present, and the only icon gap left is "extended module". Record
      "files with any gap" before and after here.
- [ ] A "Bundled Material icons" section in
      [`compose-parity-sample-requirements.md`](../compose-parity-sample-requirements.md):
  - [ ] the evidence, by path only
  - [ ] what the gallery shows
  - [ ] the 64 extended names seen
- [ ] Spec section 12: the bundled-icons and `ColorFilter.tint` rows checked against what was built.
