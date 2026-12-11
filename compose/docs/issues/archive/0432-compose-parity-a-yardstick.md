---
status: closed
wayfinder: research
parent: 0431
blocked_by: []
assignee: Paul Hawke
---

# Compose parity: a yardstick

## Question

Which real Compose code to measure compose-raven against, so the gaps are counted rather than guessed: a body of ordinary Compose Multiplatform desktop code (Foundation and Material 3, under a permissive licence) that would compile against compose-raven with its imports changed. How to run it (a local research branch that compiles it and lists each unresolved symbol and wrong signature), and what it finds: the gaps ranked by how often the code reaches for them, sorted into this map's areas, with anything no area holds proposed as an area or ruled out. The ranking orders the areas' design. From [Compose parity](../maps/0431-compose-parity.md).

## Resolution

Resolved on 2026-12-09 by a research session, on the local branch `research/compose-parity-yardstick`
(commit `2aa28b9`, never pushed): `compose/docs/research/compose-parity-yardstick.md`, with
`scan.py`, `run.sh` and the run's `results/`.

- **The yardstick**: four permissively licensed Compose code bases, scanned as data (never built
  or run): JetBrains' `compose-multiplatform/examples` (Apache-2.0, `613cb515`), Tivi (Apache-2.0,
  `a0c62c2c`), the KotlinConf app (Apache-2.0, `2e543d69`) and Hammer (MIT, `4b84ad97`); 816
  desktop-reachable files, 107k lines.
- **The method**: `scan.py` reads the corpora and compose-raven's public API, and classifies each
  Compose symbol used as present, restricted (a parameter or argument compose-raven doesn't take)
  or missing. It ranks by **reach**: the mean over the corpora of the share of files using a gap,
  so the largest code base doesn't decide alone. `run.sh` refetches the pinned commits and runs it
  again; rerun it when an area closes. It sees names and parameters, not behaviour, so a
  difference that keeps the API (single-line `TextField`, main-axis `fillMax*`) stays invisible.
- **What it finds**: 66.6% of files reach at least one gap. By area: Material 3 28.1% (mostly
  `MaterialTheme.colorScheme` and `.typography`; no component over 4.2%), modifiers that draw
  25.6% (`background` 22.2%, `border` 7.7%), drawing and colour 20.6% (mostly icons and
  `ImageVector`), layout 14.6%, text 11.9% (`maxLines` and `TextOverflow` first), animation 8.3%,
  measuring 2.1% (`SubcomposeLayout` nowhere). Outside the areas: opt-in and preview annotations
  18.4%, interaction and semantics 13.3%, small fills 11.5%, scrolling and lazy lists 11.5%,
  window and platform 9.3%.
- **The order**: modifiers that draw, Material 3 (its theme first), drawing and colour (icons
  first), layout, scrolling and lazy lists, text, interaction and semantics, animation, then
  measuring slimmed down; the annotations, small fills and platform shims alongside, as they need
  no design.
- **Proof of an area**: rerun the scan (its reach drops to the differences the area keeps), and
  lift a few of the files the scan lists for the area into a compose-raven sample, imports changed,
  built and run.
- Its note that section 12's `Res` row was stale is already met: the row was corrected the same
  day, before the scan's base.
