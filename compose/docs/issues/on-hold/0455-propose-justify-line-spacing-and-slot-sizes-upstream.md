---
status: on-hold
---

# Propose justify, line spacing and slot sizes upstream

> **On hold (2026-12-10).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: justify, line spacing and slot sizes](../archive/0454-raven-justify-line-spacing-and-slot-sizes.md)
builds (spec section 11, change 41), so any application can centre or spread a box's children,
space a wrap box's lines, size a child as a fraction of its panel, and pad a scroll box's content. It doesn't mention
compose-raven.

**Depends on:** [Raven: justify, line spacing and slot sizes](../archive/0454-raven-justify-line-spacing-and-slot-sizes.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the headers, the changes in
      `src/widgets/box_panel.c`, `wrap_box.c`, `overlay.c` and `scroll_box.c`, the XML attributes, the C tests,
      the reference's entries, and the bindings regenerated against upstream's headers.
