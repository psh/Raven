---
status: closed
wayfinder: grilling
parent: 0431
blocked_by: []
assignee: Paul Hawke
---

# Compose parity: modifiers that draw

## Question

How compose-raven offers Compose's modifiers that draw: `background`, `border`, `clip(shape)`, `shadow`, `blur`, `rotate`, `scale`, `drawBehind` and `drawWithContent`, and padding whose place in the chain matters. One Raven widget per composable: does a drawing modifier become a property of that widget (Raven's look and style properties), a wrapper widget compose-raven adds around it, or stay `Surface`'s, with what cost to accessibility, testing and layout. The answer shapes the layout, measuring and drawing areas; `Surface`'s place afterwards. The yardstick puts `background` (22% of files) and `border` (8%) first of every gap; `blur` is never reached. Whether `composed {}` fits the design comes with it (the `Modifier.Node` API is out of scope). From [Compose parity](../0431-compose-parity.md).

## Resolution

Resolved on 2026-12-10 by grilling, designed into
[spec section 6, Modifiers that draw](../../spec.md#modifiers-that-draw-compose-parity) and built
by [Modifiers that draw: decorations](../0448-modifiers-that-draw-decorations.md).

- **Decorations, not widget properties or `Surface`**: drawing modifiers draw in hidden widgets
  compose-raven puts around the composable's own widget, only while the chain needs them. Only
  Raven's `Border` draws a background, outline, corners and shadow, so growing them onto every
  widget would be a large Raven change and would lose the chain's order; a decoration keeps it,
  and is as invisible to tests and screen readers as a content node. **Decoration** is in
  `compose/GLOSSARY.md`.
- **One `Border` per run** of drawing modifiers, nesting when a part is taken, the drawing order
  would break, padding comes between, or the shape differs; `drawBehind` a custom widget whose
  paint callback runs before its child.
- **Each element acts on the layer it sits in**, in chain order: slot values, size, `alpha`,
  `material` and the render transform included. Input goes by its place in the chain (a clickable
  card takes clicks in its padding); test tag, semantics and focus stay on the own widget.
- **The node owns its decorations** and re-parents its widget when they come or go, so its state
  survives.
- **`shadow`** as `Surface`'s approximation, clipping to the bounds, its colours ignored.
  **`scale`** on the render transform with `graphicsLayer`. **`composed { }`** expanded before the
  fold. **`Surface`** unchanged.
- **Kept as differences**: `clip(shape)` clips to the bounds (Raven has no rounded clip), with the
  corners drawn by the background and border; section 12 has the row.
- **Opened**: [Compose parity: rotation](../0446-compose-parity-rotation.md) (Raven's render
  transform scales primitives axis-aligned, with no matrix, so rotation is a renderer change) and
  [Compose parity: rounded clipping](../0447-compose-parity-rounded-clipping.md).
- **Left in the fog**: `drawWithContent`, which needs a public hook to draw after a widget's
  children; its reach decides.
- **Out of scope**: `blur`, which no corpus reaches.
