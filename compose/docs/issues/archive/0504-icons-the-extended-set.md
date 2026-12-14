---
status: closed
wayfinder: grilling
parent: 0449
blocked_by: [0502]
assignee: paul
---

# Icons: the extended set

From [Compose parity: Material Icons](../maps/0449-compose-parity-material-icons.md).

## Question

Should the extended set (`Visibility`, `VisibilityOff`, … ~2,000 names × 5 styles) also ship, through
the same generator, from the same pinned repository? Release size is no obstacle:
[Icons: what a baked icon costs in a native binary](0499-icons-what-a-baked-icon-costs-in-a-native-binary.md)
shows unused icons are stripped. The trade-offs are:

- **Build cost.** About 11 s to compile and a 37 MB klib per 10,000 icons.
- **Debug binaries.** About 117 bytes per linked icon, about 1.1 MB in all.
- **Repository size.** The vendored files.
- **Fit.** The extended drawings fit every decision in
  [Icons: the baked ImageVector](0500-icons-the-baked-imagevector.md). Upstream's `material-icons-extended` 1.7.8 sources (generated from the same drawables) hold 11,100 icons and 28,759 paths, checked 2026-12-13. All are black `materialPath` fills, with no groups, clips, strokes or explicit colours. 421 are AutoMirrored. Alphas are 0.3 on 1,758 paths, plus 0.2, 0.87 and 0.9 in four TwoTone icons. **72 paths use the even-odd fill rule**, which core never does. The
  generator handles that rule (see [Icons: the generator](0501-icons-the-generator.md)).

If it ships, is it a module of its own, as upstream's `material-icons-extended` is? Is it in scope
now, or past the destination?

## Resolution

Ruled out of scope 2026-12-13, with the user. Nothing about the extended set is left to decide: the
same generator, a sibling `compose-raven-material-icons-extended` module
([Icons: the module, styles and NOTICE](0502-icons-the-module-styles-and-notice.md)), and the
even-odd rule the map already requires. What remains is execution past this map's destination
(core), so it is now an ordinary build ticket,
[Material Icons: the extended module](../0517-material-icons-the-extended-module.md).

The numbers behind it (yardstick corpora, 2026-12-13):

- About 95 files use `Icons.<Style>.X`, in hammer-editor (58), tivi (21) and compose-multiplatform
  (16).
- 23 of them reach for a name outside core, covering 64 distinct names (`Visibility`, `Folder`,
  `MenuBook`, `Save`, `Fullscreen`…). This is an upper bound, since a few are the app's own
  extension properties, such as tivi's `ArrowBackForPlatform`.
- Uses split evenly: 124 core and 124 extended.
- The extended set is 2,082 names in each of 5 styles, 10,410 drawings. That is probably around 10 MB
  of vendored XML, against 49 MB for upstream's builder-code sources.
