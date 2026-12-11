---
status: closed
---

# Modifiers that draw: decorations

Build [Modifiers that draw](../../spec.md#modifiers-that-draw-compose-parity): `Modifier.background`,
`border`, `shadow` and `drawBehind` drawn by **decorations**, hidden `Border`s (and a custom widget
for `drawBehind`) the node puts around a composable's own widget, with each element of the chain
acting on the layer it sits in; plus `scale` and `composed { }`. The yardstick's largest gap
(`background` in 22% of files, `border` in 8%). No Raven change. From
[Compose parity: modifiers that draw](0434-compose-parity-modifiers-that-draw.md), on
[Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.background(color, shape = RectangleShape)`, `border(width, color, shape)` and
      `border(BorderStroke, shape)`, `shadow(elevation, shape, clip, ambientColor, spotColor)` and
      `drawBehind { }` in Compose's packages, with Compose's defaults.
- [x] The fold splits the chain into layers: runs of drawing modifiers, one `Border` each, nested
      by the spec's rule (part taken, out of drawing order, padding between, shape differs);
      `drawBehind` a custom widget drawing before its child with `DrawScope`.
- [x] Each element on the layer it sits in: before the first drawing modifier on the outermost
      decoration (slot values, size, `alpha`, `material`, render transform), padding between
      decorations as `Border` padding, the rest on the own widget, which fills its innermost
      decoration unless sized.
- [x] Input (`clickable`, `combinedClickable`, pointer handlers, pointer icon, tooltip) on the
      outermost layer at or outside its place in the chain; test tag, semantics, focus and
      requesters on the own widget. Check that a test's click on the own widget reaches a
      `clickable` on its decoration, and make it so if it doesn't.
- [x] The node owns its decorations and re-parents its own widget when the first drawing modifier
      comes or goes; a test that a `TextField`'s text and focus survive a `background` toggled on
      and off.
- [x] Decorations have no accessible role, take no Modifier, and are never found by test finders,
      the MCP tree's agents included.
- [x] `shadow`: blur = elevation, y offset = elevation / 2, clipping to the bounds when above 0;
      its colours ignored.
- [x] `Modifier.scale(scale)` and `scale(scaleX, scaleY)` folded with `graphicsLayer`'s scale into
      one render transform.
- [x] `composed { }` expanded by `RavenWidget` before the fold, its body able to `remember` and
      read composition locals.
- [x] Spec section 12: the rows "`padding` is always outside the widget" and "`Surface` container
      for background, border, corners and shadow…" out, and `scale` out of the missing-modifiers
      row; rows in for `shadow`'s ignored colours (beside the elevation approximation) and for
      `drawWithContent` and `blur` being absent.
- [x] Proved by the yardstick: `run.sh` on `research/compose-parity-yardstick` rerun, the area's
      reach down to what section 12 keeps, and a few of the files it lists for the area lifted
      into a compose-raven sample, imports changed, built and run. *Replaced* (the user's call,
      2026-12-10): no corpus code comes into this repository; how the corpora use the area is
      written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md),
      for an original sample designed later.

## As built

Built on 2026-12-10; [spec section 6](../../spec.md#modifiers-that-draw-compose-parity) has the
*As built* note. A node's **outer widget** is its outermost decoration, used by the Applier,
custom `Layout` and every parent; three refinements of the spec's rules: the node-wide placement
goes to the outermost layer wherever it sits, identity and placement elements neither take a layer
nor break a run, and a node's input handlers all go to the layer of its first input element.
Decorations start transparent, refuse themselves on docked panels, node graph nodes, a window's
island and popups (with a warning), and give the focus back after a rebuild. Tests:
`DecorationsPlanTest` (ui, 7) and `DecorationsTest` (foundation, 12); every module's suite passes
(`TouchSettingsTest`'s flick once failed under a full parallel run and passed three times alone:
timing, not this change). The yardstick's rerun: modifiers that draw from 25.6% of files to 3.4%,
files with any gap from 66.6% to 64.2%.
