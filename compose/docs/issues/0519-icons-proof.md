---
status: open
wayfinder: grilling
parent: 0449
blocked_by: []
assignee: null
---

# Icons: proof

From [Compose parity: Material Icons](0449-compose-parity-material-icons.md).

## Question

How do we show the core icons are really in place, once built?

- **Yardstick.** What must the scanner change to measure them truly?
  - Every `material.icons` name counts as a bundled icon today, so `materialIcon`/`materialPath`
    show as missing.
  - It should count core and extended names apart, so the gap left for
    [Material Icons: the extended module](0517-material-icons-the-extended-module.md) shows.
  - An app's own `Icons.X.Y` extension properties (tivi's `ArrowBackForPlatform`) must not count
    as missing icons.
  - What number does the rerun have to reach?
- **Sample.** Which sample shows them? An existing one moved off its own icons, or a gallery of
  the 280 getters across the five styles, right-to-left and tints? Does it become a preview test?
- **Requirements.** What goes into
  [`compose-parity-sample-requirements.md`](../compose-parity-sample-requirements.md)?
