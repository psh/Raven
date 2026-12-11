---
status: on-hold
---

# Propose a SizeBox sized by its aspect ratio upstream

> **On hold (2026-12-11).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Layout: size layers](../archive/0457-layout-size-layers.md)
needed from Raven (spec section 11, change 49): `Rsize_box_set_aspect_sizing`, so a SizeBox with an
aspect ratio can size itself by it (a video or picture as wide as its column and as tall as the
ratio makes it), not only place its child at the ratio. It doesn't mention compose-raven. The
default keeps today's behaviour.

**Depends on:** [Layout: size layers](../archive/0457-layout-size-layers.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the header, `size_box.c`, the XML attribute,
      the inspector line, the C test, the reference's entries, and the bindings regenerated
      against upstream's headers.
