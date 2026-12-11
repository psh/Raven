---
status: on-hold
---

# Propose rounded clipping upstream

> **On hold (2026-12-10).** Nothing is released beyond the local machine for now, and opening a
> pull request on Raven's `main` publishes it.

Propose to Raven's `main`, on its own, what [Raven: rounded clipping](../archive/0483-raven-rounded-clipping.md)
builds (spec section 11, change 46), so any application can cut a panel's content to its rounded
corners (a card's header image, a list in a rounded panel). It doesn't mention compose-raven. The
draw instance grows by four floats, which third-party backends must follow.

**Depends on:** [Raven: rounded clipping](../archive/0483-raven-rounded-clipping.md).

## Deliverables

- [ ] One pull request to Raven's `main`, carrying the headers, the renderer and the three
      backends' shaders, the XML attribute, the C tests, the reference's entries, and the bindings
      regenerated against upstream's headers.
