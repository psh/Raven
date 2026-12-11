---
status: closed
---

# Rounded clipping: clip(shape) and Surface

Make `Modifier.clip(shape)` and `Surface(shape)` cut their content to a rounded rectangle or a circle, as [Rounded clipping](../../spec.md#rounded-clipping-compose-parity) designs them. The yardstick finds `clip` in 12.6% of files and `CircleShape` in 4.4%. Built after [Raven: rounded clipping](0483-raven-rounded-clipping.md), and after [Drawing and colour: RoundedCornerShape's forms](0453-drawing-and-colour-roundedcornershape-forms.md), whose percentages it resolves. From [Compose parity: rounded clipping](0447-compose-parity-rounded-clipping.md), on [Compose parity](../maps/0431-compose-parity.md).

## Deliverables

- [x] `Modifier.clip(shape)` on any composable: clipping on its layer with `Rwidget_set_clip_radii` from the shape's corners (start and end mirrored under right-to-left, percentages and `CircleShape` resolved at the layer's size, again when it changes); on `Image` still its own corner radius as now.
- [x] `Surface(shape)` clipping its content to the shape. Every sample checked by eye for content now cut at a rounded `Surface`'s corners.
- [x] Tests (headless pixels): a card whose header colour follows its top corners, a circle-clipped box, a top-only rounded shape, right-to-left.
- [x] Spec section 12: the row on `clip(shape)` clipping to the bounds out; the "Modifiers that draw" bullet on `clip` rewritten as built.
- [x] Proved by the yardstick: these out of the gaps, and how the corpora use it (a clipped card, for one) written up in [Compose parity: requirements for an original sample](../../compose-parity-sample-requirements.md), for an original sample later.

## As built

- A `clip` with corners is a **decoration** (`ClipSpec`, a hidden clipping `Border` with `Rwidget_set_clip_radii`), not a setting on the layer it falls in. Raven cuts a clipping widget's descendants, not its own painting, and a `background` after the `clip` is a decoration's own fill, so the commonest chain, `clip(shape).background(color)`, needed the clip around it. `RectangleShape` stays a bounds clip on its layer. Where a node takes no decorations (a docked panel, a popup), the `clip` rounds its own widget's clip, cutting its children only: a section 12 row.
- `Surface` clips its content to its bounds with its shape's corners, set with its fill's corners in one `applyShapeCorners` (the host keeps one entry per widget).
- **Right-to-left**: Raven doesn't mirror corners, and nothing did before, so `background(shape)`, `border` and `Surface` had their start corners on the left under right-to-left too. `applyShapeCorners` now mirrors start and end by the widget's own direction, reading it each frame for a shape whose sides differ. A node's direction was set on its own widget only, so its decorations, outside it, kept the parent's; every layer now takes it.
- Tests: `RoundedClipTest`, 7 pixel tests on headless Vulkan (a card's header cut by its top corners, a circle, a top-only shape, a clip around a background, a Surface, and right-to-left for a clip and for a background). They skip where Raven can't start there. All 1,036 compose tests pass.
- Samples, checked: board, carousel, charts, components, effects and animations rendered before and after with temporary preview tests, deleted afterwards. All are byte-identical but effects, which differs only in its animated effects' phase, corners and labels unchanged. Glass (it never idles, its player animating), music, themes, git-history and overlay were read: their Surfaces' content is padded clear of the corners, shadows inside fit the padding, and menus are popups, outside Raven's tree. The one possible difference is music's collection title flying up into its header, which may be cut at the header's edge during that animation, as Compose's would be.
- Yardstick: `clip` present with no gap uses once its section 12 row came out; modifiers that draw 3.4% → 3.1% of files, drawing and colour 14.2% → 14.0%, files with any gap 59.3% → 59.1%.
