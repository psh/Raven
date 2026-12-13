---
status: on-hold
---

# Propose a widget's render rotation upstream

> **On hold (2026-12-13).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: a widget's render rotation](../0507-raven-a-widgets-render-rotation.md)
builds: `Rwidget_set_render_rotation`, so any application can draw a widget and its subtree turned
(a rotated label, a diamond marker, a spinning indicator), with each backend's shaders turning their
instances. It doesn't mention compose-raven. The default keeps today's drawing.

**Depends on:** [Raven: a widget's render rotation](../0507-raven-a-widgets-render-rotation.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying:
  - the header, `paint.c`, `draw.c` and the instance layout;
  - every backend's shaders (and Metal's generated header);
  - the XML attribute, the C tests, and the reference's entries;
  - the bindings regenerated against upstream's headers.
