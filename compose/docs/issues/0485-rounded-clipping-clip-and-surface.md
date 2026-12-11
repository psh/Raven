---
status: open
---

# Rounded clipping: clip(shape) and Surface

Make `Modifier.clip(shape)` and `Surface(shape)` cut their content to a rounded rectangle or a circle, as [Rounded clipping](../spec.md#rounded-clipping-compose-parity) designs them. The yardstick finds `clip` in 12.6% of files and `CircleShape` in 4.4%. Built after [Raven: rounded clipping](archive/0483-raven-rounded-clipping.md), and after [Drawing and colour: RoundedCornerShape's forms](archive/0453-drawing-and-colour-roundedcornershape-forms.md), whose percentages it resolves. From [Compose parity: rounded clipping](archive/0447-compose-parity-rounded-clipping.md), on [Compose parity](maps/0431-compose-parity.md).

## Deliverables

- [ ] `Modifier.clip(shape)` on any composable: clipping on its layer with `Rwidget_set_clip_radii` from the shape's corners (start and end mirrored under right-to-left, percentages and `CircleShape` resolved at the layer's size, again when it changes); on `Image` still its own corner radius as now.
- [ ] `Surface(shape)` clipping its content to the shape. Every sample checked by eye for content now cut at a rounded `Surface`'s corners.
- [ ] Tests (headless pixels): a card whose header colour follows its top corners, a circle-clipped box, a top-only rounded shape, right-to-left.
- [ ] Spec section 12: the row on `clip(shape)` clipping to the bounds out; the "Modifiers that draw" bullet on `clip` rewritten as built.
- [ ] Proved by the yardstick: these out of the gaps, and how the corpora use it (a clipped card, for one) written up in [Compose parity: requirements for an original sample](../compose-parity-sample-requirements.md), for an original sample later.
